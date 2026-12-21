package rotas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * T43 - PainelCadastro: formulário de veículo e de ponto (com janela de horário e prioridade),
 * validação de campo vazio/inválido, tabelas de listagem e botões Otimizar e Baseline.
 *
 * A tela NÃO conhece Grafo, Dijkstra nem VRP: tudo passa pela interface {@link Acoes}, que a
 * fachada SistemaRotas (Parte 5) implementa ou adapta. Prioridade: 3 = mais alta.
 */
public class PainelCadastro extends JPanel {

    private static final long serialVersionUID = 1L;

    /** O que o painel pede à fachada. Qualquer IllegalArgumentException lançada vira mensagem na tela. */
    public interface Acoes {
        void cadastrarVeiculo(double capacidade, double velocidade);
        void cadastrarPonto(int vertice, double demanda, double janelaInicio, double janelaFim, int prioridade);
        void otimizar();
        void gerarBaseline();
        void removerVeiculo(int id);
        void removerPonto(int id);
        void limparVeiculos();
        void limparPontos();
    }

    private static final Color COR_ERRO = new Color(0xB00020);
    private static final Color COR_OK = new Color(0x1B6E2E);

    private Acoes acoes;
    private int totalVertices = -1;
    private int proximoIdVeiculo = 1;
    private int proximoIdPonto = 1;
    private JTable tblVeiculos;
    private JTable tblPontos;

    private final JTextField txtCapacidade = new JTextField(6);
    private final JTextField txtVelocidade = new JTextField(6);
    private final JTextField txtVertice = new JTextField(6);
    private final JTextField txtDemanda = new JTextField(6);
    private final JTextField txtJanelaInicio = new JTextField(6);
    private final JTextField txtJanelaFim = new JTextField(6);
    private final JComboBox<String> cmbPrioridade =
            new JComboBox<>(new String[]{"1 - baixa", "2 - média", "3 - alta"});

    private final DefaultTableModel modeloVeiculos = modelo("ID", "Capacidade", "Velocidade");
    private final DefaultTableModel modeloPontos = modelo("ID", "Vértice", "Demanda", "Janela", "Prior.");
    private final JLabel lblMensagem = new JLabel(" ");

    public PainelCadastro(Acoes acoes) {
        this.acoes = acoes;
        montar();
    }

    public void setAcoes(Acoes acoes) { this.acoes = acoes; }

    /** Informe quantos vértices a cidade tem para validar o campo Vértice (use -1 para não validar). */
    public void setTotalVertices(int total) { this.totalVertices = total; }

    /** Mostra na tabela um veículo que já existe no cenário (ex.: cenário carregado), sem chamar as Acoes. */
    public void mostrarVeiculo(int id, double capacidade, double velocidade) {
        modeloVeiculos.addRow(new Object[]{id, formatar(capacidade), formatar(velocidade)});
        proximoIdVeiculo = Math.max(proximoIdVeiculo, id + 1);
    }

    /** Mostra na tabela um ponto que já existe no cenário (ex.: cenário carregado), sem chamar as Acoes. */
    public void mostrarPonto(int id, int vertice, double demanda, double janelaInicio, double janelaFim, int prioridade) {
        modeloPontos.addRow(new Object[]{id, vertice, formatar(demanda),
                formatar(janelaInicio) + " – " + formatar(janelaFim), prioridade});
        proximoIdPonto = Math.max(proximoIdPonto, id + 1);
    }

    /** Esvazia as tabelas (ao carregar outro cenário). */
    public void limpar() {
        modeloVeiculos.setRowCount(0);
        modeloPontos.setRowCount(0);
        proximoIdVeiculo = 1;
        proximoIdPonto = 1;
        mensagem(" ", COR_OK);
    }

    // ------------------------------------------------------------------ ações

    private void adicionarVeiculo() {
        try {
            ValidadorCadastro.DadosVeiculo d =
                    ValidadorCadastro.validarVeiculo(txtCapacidade.getText(), txtVelocidade.getText());
            exigirAcoes().cadastrarVeiculo(d.capacidade, d.velocidade);
            modeloVeiculos.addRow(new Object[]{proximoIdVeiculo++, formatar(d.capacidade), formatar(d.velocidade)});
            txtCapacidade.setText("");
            txtVelocidade.setText("");
            mensagem("Veículo cadastrado.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    private void adicionarPonto() {
        try {
            ValidadorCadastro.DadosPonto d = ValidadorCadastro.validarPonto(txtVertice.getText(),
                    txtDemanda.getText(), txtJanelaInicio.getText(), txtJanelaFim.getText(),
                    String.valueOf(cmbPrioridade.getSelectedIndex() + 1), totalVertices);
            exigirAcoes().cadastrarPonto(d.vertice, d.demanda, d.janelaInicio, d.janelaFim, d.prioridade);
            modeloPontos.addRow(new Object[]{proximoIdPonto++, d.vertice, formatar(d.demanda),
                    formatar(d.janelaInicio) + " – " + formatar(d.janelaFim), d.prioridade});
            txtVertice.setText("");
            txtDemanda.setText("");
            txtJanelaInicio.setText("");
            txtJanelaFim.setText("");
            cmbPrioridade.setSelectedIndex(0);
            mensagem("Ponto cadastrado.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    private void removerVeiculoSelecionado() {
        try {
            int linha = tblVeiculos.getSelectedRow();
            if (linha < 0) {
                throw new IllegalStateException("Selecione um veículo na tabela para remover.");
            }
            exigirAcoes().removerVeiculo((Integer) modeloVeiculos.getValueAt(linha, 0));
            modeloVeiculos.removeRow(linha);
            recalcularProximosIds();
            mensagem("Veículo removido.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    private void removerPontoSelecionado() {
        try {
            int linha = tblPontos.getSelectedRow();
            if (linha < 0) {
                throw new IllegalStateException("Selecione um ponto na tabela para remover.");
            }
            exigirAcoes().removerPonto((Integer) modeloPontos.getValueAt(linha, 0));
            modeloPontos.removeRow(linha);
            recalcularProximosIds();
            mensagem("Ponto removido.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    private void limparVeiculos() {
        try {
            exigirAcoes().limparVeiculos();
            modeloVeiculos.setRowCount(0);
            recalcularProximosIds();
            mensagem("Todos os veículos foram removidos.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    private void limparPontos() {
        try {
            exigirAcoes().limparPontos();
            modeloPontos.setRowCount(0);
            recalcularProximosIds();
            mensagem("Todos os pontos foram removidos.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    /** Remove TODOS os veículos e pontos do cenário (a cidade continua). Usado pelo botão da barra superior. */
    public void limparCadastro() {
        try {
            exigirAcoes().limparVeiculos();
            exigirAcoes().limparPontos();
            modeloVeiculos.setRowCount(0);
            modeloPontos.setRowCount(0);
            recalcularProximosIds();
            mensagem("Veículos e pontos removidos. Cadastre os seus.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    /** Mantém os ids da tabela iguais aos do cenário: próximo id = maior id que sobrou + 1. */
    private void recalcularProximosIds() {
        proximoIdVeiculo = maiorId(modeloVeiculos) + 1;
        proximoIdPonto = maiorId(modeloPontos) + 1;
    }

    private static int maiorId(DefaultTableModel modelo) {
        int maior = 0;
        for (int i = 0; i < modelo.getRowCount(); i++) {
            maior = Math.max(maior, (Integer) modelo.getValueAt(i, 0));
        }
        return maior;
    }

    private void otimizar() {
        try {
            exigirAcoes().otimizar();
            mensagem("Rotas otimizadas geradas.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    private void baseline() {
        try {
            exigirAcoes().gerarBaseline();
            mensagem("Rotas da estratégia convencional geradas.", COR_OK);
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensagem(e.getMessage(), COR_ERRO);
        }
    }

    private Acoes exigirAcoes() {
        if (acoes == null) throw new IllegalStateException("Painel ainda não está ligado ao SistemaRotas.");
        return acoes;
    }

    // ------------------------------------------------------------------ montagem da tela

    private void montar() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JPanel formVeiculo = secao("Veículo");
        linha(formVeiculo, 0, "Capacidade", txtCapacidade);
        linha(formVeiculo, 1, "Velocidade", txtVelocidade);
        JButton btnVeiculo = new JButton("Adicionar veículo");
        btnVeiculo.addActionListener(e -> adicionarVeiculo());
        botao(formVeiculo, 2, btnVeiculo);
        JButton btnRemoverVeiculo = new JButton("Remover selecionado");
        btnRemoverVeiculo.addActionListener(e -> removerVeiculoSelecionado());
        JButton btnLimparVeiculos = new JButton("Limpar todos");
        btnLimparVeiculos.addActionListener(e -> limparVeiculos());
        botoes(formVeiculo, 3, btnRemoverVeiculo, btnLimparVeiculos);
        txtVelocidade.addActionListener(e -> adicionarVeiculo());
        add(formVeiculo);
        JScrollPane spVeiculos = tabela(modeloVeiculos, 80);
        tblVeiculos = (JTable) spVeiculos.getViewport().getView();
        add(spVeiculos);
        add(Box.createVerticalStrut(8));

        JPanel formPonto = secao("Ponto de atendimento");
        linha(formPonto, 0, "Vértice", txtVertice);
        linha(formPonto, 1, "Demanda", txtDemanda);
        linha(formPonto, 2, "Janela início", txtJanelaInicio);
        linha(formPonto, 3, "Janela fim", txtJanelaFim);
        linha(formPonto, 4, "Prioridade", cmbPrioridade);
        JButton btnPonto = new JButton("Adicionar ponto");
        btnPonto.addActionListener(e -> adicionarPonto());
        botao(formPonto, 5, btnPonto);
        JButton btnRemoverPonto = new JButton("Remover selecionado");
        btnRemoverPonto.addActionListener(e -> removerPontoSelecionado());
        JButton btnLimparPontos = new JButton("Limpar todos");
        btnLimparPontos.addActionListener(e -> limparPontos());
        botoes(formPonto, 6, btnRemoverPonto, btnLimparPontos);
        add(formPonto);
        JScrollPane spPontos = tabela(modeloPontos, 110);
        tblPontos = (JTable) spPontos.getViewport().getView();
        add(spPontos);
        add(Box.createVerticalStrut(6));

        lblMensagem.setAlignmentX(LEFT_ALIGNMENT);
        add(lblMensagem);
        add(Box.createVerticalStrut(6));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        botoes.setAlignmentX(LEFT_ALIGNMENT);
        JButton btnOtimizar = new JButton("Otimizar");
        btnOtimizar.addActionListener(e -> otimizar());
        JButton btnBaseline = new JButton("Baseline");
        btnBaseline.addActionListener(e -> baseline());
        botoes.add(btnOtimizar);
        botoes.add(btnBaseline);
        add(botoes);
    }

    private static JPanel secao(String titulo) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder(titulo));
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    private static void linha(JPanel p, int y, String rotulo, JComponent campo) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.insets = new Insets(2, 4, 2, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        p.add(new JLabel(rotulo), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        p.add(campo, c);
    }

    private static void botao(JPanel p, int y, JButton b) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(4, 4, 4, 4);
        p.add(b, c);
    }

    /** Dois botões lado a lado ocupando a linha inteira do formulário. */
    private static void botoes(JPanel p, int y, JButton a, JButton b) {
        JPanel linha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        linha.setOpaque(false);
        linha.add(a);
        linha.add(b);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = y;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(0, 4, 4, 4);
        p.add(linha, c);
    }

    private static JScrollPane tabela(DefaultTableModel modelo, int altura) {
        JTable t = new JTable(modelo);
        t.setFillsViewportHeight(true);
        t.getColumnModel().getColumn(0).setPreferredWidth(30);   // coluna ID mais estreita
        JScrollPane sp = new JScrollPane(t);
        sp.setPreferredSize(new Dimension(300, altura));
        sp.setAlignmentX(LEFT_ALIGNMENT);
        return sp;
    }

    private static DefaultTableModel modelo(String... colunas) {
        return new DefaultTableModel(colunas, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int linha, int coluna) { return false; }
        };
    }

    private void mensagem(String texto, Color cor) {
        lblMensagem.setForeground(cor);
        lblMensagem.setText(texto);
    }

    private static String formatar(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
