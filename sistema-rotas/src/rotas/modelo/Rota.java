package rotas.modelo;

import java.util.ArrayList;
import java.util.List;

/**
 * Rota de UM veículo: depósito -> paradas -> depósito.
 * Preenchida por: RoteadorVRP / EstrategiaConvencional (Integrantes 3 e 2). Lida por: UI e Metricas.
 *
 * CONTRATO:
 *   paradas e horariosChegada têm o MESMO tamanho (horariosChegada[i] = chegada na parada i, em minutos).
 *   caminhoVertices = sequência COMPLETA de vértices percorridos (inclui depósito no início e no fim). A UI desenha isso.
 */
public class Rota {

    private final Veiculo veiculo;
    private final List<PontoAtendimento> paradas = new ArrayList<>();
    private final List<Double> horariosChegada = new ArrayList<>();
    private final List<Integer> caminhoVertices = new ArrayList<>();
    private double custoTotal;
    private double tempoTotal;
    private double cargaTotal;

    public Rota(Veiculo veiculo) { this.veiculo = veiculo; }

    public void adicionarParada(PontoAtendimento ponto, double horarioChegada) {
        paradas.add(ponto);
        horariosChegada.add(horarioChegada);
        cargaTotal += ponto.getDemanda();
    }

    public Veiculo getVeiculo() { return veiculo; }
    public List<PontoAtendimento> getParadas() { return paradas; }
    public List<Double> getHorariosChegada() { return horariosChegada; }
    public List<Integer> getCaminhoVertices() { return caminhoVertices; }
    public double getCustoTotal() { return custoTotal; }
    public double getTempoTotal() { return tempoTotal; }
    public double getCargaTotal() { return cargaTotal; }
    public boolean estaVazia() { return paradas.isEmpty(); }

    public void setCustoTotal(double custoTotal) { this.custoTotal = custoTotal; }
    public void setTempoTotal(double tempoTotal) { this.tempoTotal = tempoTotal; }
}
