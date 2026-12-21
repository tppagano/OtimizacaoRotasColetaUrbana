package rotas.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.table.DefaultTableModel;
import rotas.app.SistemaRotas;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Rota;
import rotas.roteamento.Metricas;
import rotas.roteamento.ResultadoRoteamento;

/**
 * Tabela de métricas VRP x Convencional, pontos não atendidos e estatística de recálculo.
 * Responsável: Integrante 5 | Tarefa: T45b
 */
public class PainelResultados extends JPanel {

    /** Números de UMA estratégia, na ordem das linhas da tabela. */
    private static class Valores {
        double custoTotal;        // m
        double tempoTotal;        // min
        int veiculosUsados;
        double ocupacaoMedia;     // 0 a 1
        int janelasVioladas;
        int naoAtendidos;
        double tempoExecucaoMs;

        double[] comoLinhas() {
            return new double[]{custoTotal, tempoTotal, veiculosUsados, ocupacaoMedia * 100,
                janelasVioladas, naoAtendidos, tempoExecucaoMs};
        }
    }

    private static final String[] NOMES = {
        "Custo total (m)", "Tempo total (min)", "Veículos usados", "Ocupação média (%)",
        "Janelas violadas", "Pontos não atendidos", "Tempo de execução (ms)"
    };
    // linhas que são contagens inteiras (as outras têm uma casa decimal)
    private static final boolean[] INTEIRO = {false, false, true, false, true, true, false};

    private final SistemaRotas sistema;
    private final DefaultTableModel modelo;
    private final JTextArea areaNaoAtendidos = new JTextArea();
    private final JLabel rotuloRecalculo = new JLabel(" ");

    public PainelResultados(SistemaRotas sistema) {
        this.sistema = sistema;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        // tabela que o usuário não pode editar
        modelo = new DefaultTableModel(new Object[]{"Métrica", "VRP", "Convencional", "Variação"}, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }
        };
        JTable tabela = new JTable(modelo);
        tabela.setRowHeight(18);
        tabela.setFillsViewportHeight(true);
        tabela.getColumnModel().getColumn(0).setPreferredWidth(170);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(70);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(95);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(75);
        add(new JScrollPane(tabela), BorderLayout.CENTER);

        // coluna da direita: pontos não atendidos + estatística de recálculo
        JPanel lateral = new JPanel(new BorderLayout(4, 4));
        lateral.setOpaque(false);
        lateral.setPreferredSize(new Dimension(260, 0));
        areaNaoAtendidos.setEditable(false);
        lateral.add(new JLabel("Pontos não atendidos (VRP):"), BorderLayout.NORTH);
        lateral.add(new JScrollPane(areaNaoAtendidos), BorderLayout.CENTER);
        lateral.add(rotuloRecalculo, BorderLayout.SOUTH);
        add(lateral, BorderLayout.EAST);

        atualizar(null, null);   // começa mostrando "—"
    }

    /** Lê os últimos resultados guardados na fachada e redesenha a tabela. */
    public void atualizar() {
        atualizar(sistema.getUltimoResultado(), sistema.getUltimoBaseline());
    }

    /** Preenche a tabela. Aceita null (ainda não foi gerado) em qualquer um dos dois. */
    public void atualizar(ResultadoRoteamento vrp, ResultadoRoteamento baseline) {
        Valores v = calcular(vrp);
        Valores b = calcular(baseline);

        modelo.setRowCount(0);
        for (int i = 0; i < NOMES.length; i++) {
            Double x = (v == null) ? null : v.comoLinhas()[i];
            Double y = (b == null) ? null : b.comoLinhas()[i];
            modelo.addRow(new Object[]{NOMES[i], formatar(x, i), formatar(y, i), variacao(x, y)});
        }

        // lista de pontos não atendidos
        StringBuilder texto = new StringBuilder();
        if (vrp != null) {
            List<PontoAtendimento> lista = vrp.getNaoAtendidos();
            if (lista.isEmpty()) {
                texto.append("Nenhum: todos foram atendidos.");
            }
            for (PontoAtendimento p : lista) {
                texto.append(p.getNome()).append("  (vértice ").append(p.getVerticeId()).append(")\n");
            }
        }
        areaNaoAtendidos.setText(texto.toString());

        // estatística do cache de distâncias (diferencial do trabalho)
        if (sistema.getDistancias() != null) {
            rotuloRecalculo.setText(String.format("Árvores recalculadas: %d  (%.2f ms)",
                    sistema.getDistancias().getArvoresRecalculadas(),
                    sistema.getDistancias().getTempoRecalculoNs() / 1e6));
        }
    }

    // ---------------- cálculo e formatação ----------------

    /** Converte a Metricas oficial (Parte 3) nos valores exibidos na tabela. */
    private Valores calcular(ResultadoRoteamento r) {
        if (r == null) {
            return null;
        }
        Metricas m = sistema.getMetricas(r);
        Valores v = new Valores();
        v.custoTotal = m.getCustoTotal();
        v.tempoTotal = m.getTempoTotal();
        v.veiculosUsados = m.getVeiculosUsados();
        v.ocupacaoMedia = m.getOcupacaoMedia();
        v.janelasVioladas = m.getJanelasVioladas();
        v.naoAtendidos = m.getPontosNaoAtendidos();
        v.tempoExecucaoMs = m.getTempoExecucaoMs();
        return v;
    }

    private String formatar(Double valor, int linha) {
        if (valor == null) {
            return "—";
        }
        return INTEIRO[linha] ? String.valueOf(valor.intValue()) : String.format("%.1f", valor);
    }

    /** Variação do VRP em relação à convencional, em %. Negativo = o VRP gastou menos. */
    private String variacao(Double vrp, Double base) {
        if (vrp == null || base == null) {
            return "—";
        }
        if (base == 0) {
            return vrp == 0 ? "0,0%" : "—";
        }
                if (Math.abs(vrp - base) < 1e-9) {
            return "0,0%";
        }
        return String.format("%+.1f%%", (vrp - base) / base * 100);
    }
}
