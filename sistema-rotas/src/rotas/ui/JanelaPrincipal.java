package rotas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import rotas.algoritmos.AStar;
import rotas.algoritmos.AlgoritmoCaminho;
import rotas.algoritmos.BellmanFord;
import rotas.algoritmos.Dijkstra;
import rotas.app.SistemaRotas;
import rotas.dados.CenariosValidacao;
import rotas.estruturas.Grafo;
import rotas.modelo.Cenario;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Veiculo;
import rotas.roteamento.ResultadoRoteamento;
import rotas.testes.ValidacaoExperimental;

/**
 * Janela principal: mapa no centro, cadastro à esquerda, resultados embaixo e controles no topo.
 * Responsável: Integrante 5 | Tarefa: T41
 */
public class JanelaPrincipal extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Operação sobre uma via (origem -> destino) que a fachada executa e que já reotimiza. */
    private interface OperacaoVia {
        ResultadoRoteamento aplicar(int origem, int destino);
    }

    private final SistemaRotas sistema;
    private final PainelMapa painelMapa;
    private final PainelCadastro painelCadastro;
    private final PainelResultados painelResultados;

    private final JComboBox<String> cmbCenario = new JComboBox<>(new String[]{
        "Tabela 5x5 (25 cruzamentos, 5 pontos, 1 veículo)", "Tabela 10x10 (100 cruzamentos, 15 pontos, 2 veículos)",
        "Tabela 15x15 (225 cruzamentos, 30 pontos, 3 veículos)"});
    private final JComboBox<String> cmbAlgoritmo = new JComboBox<>(new String[]{"Dijkstra", "A*", "Bellman-Ford"});
    private final JTextField txtOrigem = new JTextField(4);
    private final JTextField txtDestino = new JTextField(4);
    private final JSpinner spnFator = new JSpinner(new SpinnerNumberModel(3.0, 1.0, 20.0, 0.5));
    private final JCheckBox chkDoisSentidos = new JCheckBox("nos dois sentidos", true);
    private final JLabel lblStatus = new JLabel(" ");

    public JanelaPrincipal(SistemaRotas sistema) {
        super("Sistema de Otimização de Rotas Urbanas");
        this.sistema = sistema;

        // Cria os painéis. Mapa e resultados vêm antes porque o cadastro precisa deles.
        painelMapa = new PainelMapa(sistema);
        painelResultados = new PainelResultados(sistema);
        painelCadastro = new PainelCadastro(new AcoesCadastro(sistema, painelMapa, painelResultados));

        painelMapa.setBackground(Color.WHITE);
        painelResultados.setBackground(new Color(235, 235, 235));
        painelResultados.setPreferredSize(new Dimension(0, 210));

        // O painel de cadastro fica dentro de uma área com rolagem
        JScrollPane rolagemCadastro = new JScrollPane(painelCadastro);
        rolagemCadastro.setPreferredSize(new Dimension(340, 0));

        // Organização da janela
        setLayout(new BorderLayout());
        add(montarBarraSuperior(), BorderLayout.NORTH);
        add(painelMapa, BorderLayout.CENTER);
        add(rolagemCadastro, BorderLayout.WEST);
        add(painelResultados, BorderLayout.SOUTH);

        // Configurações da janela
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1250, 800);
        setLocationRelativeTo(null); // centraliza na tela

        carregarCenario(0);
    }

    // ------------------------------------------------------------------ barra superior

    private JPanel montarBarraSuperior() {
        JPanel linha1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        linha1.add(new JLabel("Cenário:"));
        linha1.add(cmbCenario);
        JButton btnCarregar = new JButton("Carregar");
        btnCarregar.addActionListener(e -> carregarCenario(cmbCenario.getSelectedIndex()));
        linha1.add(btnCarregar);
        linha1.add(new JLabel("   Caminho mínimo:"));
        linha1.add(cmbAlgoritmo);
        cmbAlgoritmo.addActionListener(e -> trocarAlgoritmo());
        JButton btnLimpar = new JButton("Limpar veículos e pontos");
        btnLimpar.addActionListener(e -> limparCadastro());
        linha1.add(btnLimpar);
        JButton btnValidacao = new JButton("Validação experimental");
        btnValidacao.addActionListener(e -> executarValidacao());
        linha1.add(btnValidacao);

        JPanel linha2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        linha2.add(new JLabel("Via (vértices):  origem"));
        linha2.add(txtOrigem);
        linha2.add(new JLabel("destino"));
        linha2.add(txtDestino);
        linha2.add(chkDoisSentidos);
        JButton btnBloquear = new JButton("Bloquear");
        btnBloquear.addActionListener(e -> alterarVia((o, d) -> sistema.bloquearVia(o, d)));
        JButton btnDesbloquear = new JButton("Desbloquear");
        btnDesbloquear.addActionListener(e -> alterarVia((o, d) -> sistema.desbloquearVia(o, d)));
        linha2.add(btnBloquear);
        linha2.add(btnDesbloquear);
        linha2.add(new JLabel("  Fator:"));
        linha2.add(spnFator);
        JButton btnFator = new JButton("Congestionar");
        btnFator.addActionListener(e ->
                alterarVia((o, d) -> sistema.alterarFatorVia(o, d, ((Number) spnFator.getValue()).doubleValue())));
        linha2.add(btnFator);

        JPanel linha3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        lblStatus.setBorder(BorderFactory.createEmptyBorder(0, 4, 4, 4));
        linha3.add(lblStatus);

        JPanel barra = new JPanel(new BorderLayout());
        JPanel duas = new JPanel(new BorderLayout());
        duas.add(linha1, BorderLayout.NORTH);
        duas.add(linha2, BorderLayout.CENTER);
        barra.add(duas, BorderLayout.NORTH);
        barra.add(linha3, BorderLayout.SOUTH);
        return barra;
    }

    // ------------------------------------------------------------------ ações

    private void carregarCenario(int indice) {
        Cenario cenario;
        switch (indice) {
            case 1: cenario = CenariosValidacao.medio(); break;
            case 2: cenario = CenariosValidacao.grande(); break;
            default: cenario = CenariosValidacao.pequeno(); break;
        }
        mostrarCenario(cenario);
    }

    private void mostrarCenario(Cenario cenario) {
        sistema.carregarCenario(cenario);
        trocarAlgoritmo();   // mantém o algoritmo escolhido no novo serviço de distâncias

        Grafo grafo = cenario.getGrafo();
        painelMapa.setCidade(grafo.getVertices(), grafo.getArestas());
        painelMapa.setRotas(new ArrayList<>());
        painelResultados.atualizar();

        painelCadastro.limpar();
        painelCadastro.setTotalVertices(grafo.totalVertices());
        for (Veiculo v : cenario.getVeiculos()) {
            painelCadastro.mostrarVeiculo(v.getId(), v.getCapacidade(), v.getVelocidade());
        }
        for (PontoAtendimento p : cenario.getPontos()) {
            painelCadastro.mostrarPonto(p.getId(), p.getVerticeId(), p.getDemanda(),
                    p.getJanelaInicio(), p.getJanelaFim(), p.getPrioridade());
        }
        status(String.format("Cenário \"%s\" carregado: %d vértices, %d ruas, %d veículos, %d pontos. "
                + "Clique em Otimizar e depois em Baseline para comparar.", cenario.getNome(), grafo.totalVertices(),
                grafo.totalArestas(), cenario.getVeiculos().size(), cenario.getPontos().size()));
    }

    /** Esvazia veículos e pontos (mantém a cidade) para o usuário montar o próprio teste. */
    private void limparCadastro() {
        painelCadastro.limparCadastro();
        painelMapa.setRotas(new ArrayList<>());
        painelResultados.atualizar();
        status("Cadastro vazio. Adicione os seus veículos e pontos (formulário à esquerda) e clique em Otimizar.");
    }

    private void trocarAlgoritmo() {
        AlgoritmoCaminho algoritmo;
        switch (cmbAlgoritmo.getSelectedIndex()) {
            case 1: algoritmo = new AStar(); break;
            case 2: algoritmo = new BellmanFord(); break;
            default: algoritmo = new Dijkstra(); break;
        }
        if (sistema.getCenario() != null) {
            sistema.setAlgoritmoCaminho(algoritmo);
            status("Algoritmo de caminho mínimo: " + algoritmo.getNome() + " (cache de distâncias recalculado sob demanda).");
        }
    }

    /** Aplica a operação na via informada (e na via contrária, se marcado), reotimiza e redesenha. */
    private void alterarVia(OperacaoVia operacao) {
        try {
            int origem = Integer.parseInt(txtOrigem.getText().trim());
            int destino = Integer.parseInt(txtDestino.getText().trim());
            boolean tinhaBaseline = sistema.getUltimoBaseline() != null;
            sistema.getDistancias().zerarEstatisticas();

            ResultadoRoteamento resultado = operacao.aplicar(origem, destino);
            if (chkDoisSentidos.isSelected() && sistema.getCenario().getGrafo().getAresta(destino, origem) != null) {
                resultado = operacao.aplicar(destino, origem);
            }
            if (tinhaBaseline) {
                sistema.gerarBaseline();   // compara as duas estratégias sobre a mesma malha atualizada
            }
            painelMapa.setRotas(resultado.getRotas());
            painelResultados.atualizar();
            status(String.format("Via %d <-> %d alterada. O sistema reotimizou; árvores de caminho recalculadas: %d "
                    + "de %d em cache.", origem, destino, sistema.getDistancias().getArvoresRecalculadas(),
                    sistema.getDistancias().getTamanhoCache()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            status("Não foi possível alterar a via: " + e.getMessage());
        }
    }

    private void executarValidacao() {
        JTextArea area = new JTextArea("Executando a validação experimental (versão rápida)...\n");
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JDialog dialogo = new JDialog(this, "Validação experimental", false);
        dialogo.add(new JScrollPane(area));
        dialogo.setSize(900, 650);
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                ValidacaoExperimental.executar(new PrintStream(bytes, true, StandardCharsets.UTF_8), true, null);
                return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
            }

            @Override
            protected void done() {
                try {
                    area.setText(get());
                    area.setCaretPosition(0);
                } catch (Exception e) {
                    area.setText("Erro na validação: " + e);
                }
            }
        }.execute();
    }

    private void status(String texto) {
        lblStatus.setText(texto);
    }

    public PainelMapa getPainelMapa() { return painelMapa; }
    public PainelCadastro getPainelCadastro() { return painelCadastro; }
    public PainelResultados getPainelResultados() { return painelResultados; }
}
