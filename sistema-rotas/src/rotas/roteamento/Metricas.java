package rotas.roteamento;

import rotas.modelo.Cenario;
import rotas.modelo.Rota;

/**
 * Indicadores para comparar estratégias.
 * Responsável: Integrante 2 | Tarefa: T26
 */
public class Metricas {

    private double custoTotal;          // soma dos custos das rotas (m)
    private double tempoTotal;          // soma dos tempos das rotas (min)
    private int veiculosUsados;         // rotas não vazias
    private double ocupacaoMedia;       // média de carga/capacidade dos veículos usados (0 a 1)
    private int janelasVioladas;        // chegadas após janelaFim (deve ser 0 no VRP)
    private int pontosNaoAtendidos;
    private double tempoExecucaoMs;

    /** Calcula todos os campos a partir de um resultado. */
    public static Metricas calcular(ResultadoRoteamento resultado, Cenario cenario) {
        Metricas m = new Metricas();
        double somaOcupacao = 0;
        for (Rota rota : resultado.getRotas()) {
            if (rota.estaVazia()) {
                continue;   // veículo que não saiu do depósito não conta
            }
            m.veiculosUsados++;
            m.custoTotal += rota.getCustoTotal();
            m.tempoTotal += rota.getTempoTotal();
            somaOcupacao += rota.getCargaTotal() / rota.getVeiculo().getCapacidade();
            for (int i = 0; i < rota.getParadas().size(); i++) {
                if (rota.getHorariosChegada().get(i) > rota.getParadas().get(i).getJanelaFim() + 1e-9) {
                    m.janelasVioladas++;
                }
            }
        }
        if (m.veiculosUsados > 0) {
            m.ocupacaoMedia = somaOcupacao / m.veiculosUsados;
        }
        m.pontosNaoAtendidos = resultado.getNaoAtendidos().size();
        m.tempoExecucaoMs = resultado.getTempoExecucaoNs() / 1e6;
        return m;
    }

    public double getCustoTotal() { return custoTotal; }
    public double getTempoTotal() { return tempoTotal; }
    public int getVeiculosUsados() { return veiculosUsados; }
    public double getOcupacaoMedia() { return ocupacaoMedia; }
    public int getJanelasVioladas() { return janelasVioladas; }
    public int getPontosNaoAtendidos() { return pontosNaoAtendidos; }
    public double getTempoExecucaoMs() { return tempoExecucaoMs; }
}
