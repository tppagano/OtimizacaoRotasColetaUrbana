package rotas.algoritmos;

import java.util.List;

/**
 * Resultado de um caminho origem->destino. Também guarda métricas para os experimentos (T27).
 * CONTRATO: se não houver caminho, encontrado = false, caminho vazio e custo = POSITIVE_INFINITY.
 */
public class ResultadoCaminho {

    private final int origem;
    private final int destino;
    private final List<Integer> caminho;
    private final double custo;
    private final int nosExpandidos;
    private final long tempoNs;

    public ResultadoCaminho(int origem, int destino, List<Integer> caminho,
                            double custo, int nosExpandidos, long tempoNs) {
        this.origem = origem;
        this.destino = destino;
        this.caminho = caminho;
        this.custo = custo;
        this.nosExpandidos = nosExpandidos;
        this.tempoNs = tempoNs;
    }

    public int getOrigem() { return origem; }
    public int getDestino() { return destino; }
    /** Vértices do caminho, de origem até destino (inclusive). */
    public List<Integer> getCaminho() { return caminho; }
    public double getCusto() { return custo; }
    public int getNosExpandidos() { return nosExpandidos; }
    public long getTempoNs() { return tempoNs; }
    public boolean isEncontrado() { return !caminho.isEmpty(); }
}
