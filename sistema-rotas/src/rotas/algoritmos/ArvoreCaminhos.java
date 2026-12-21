package rotas.algoritmos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Árvore de caminhos mínimos a partir de UMA origem (resultado do Dijkstra "um-para-todos").
 * É isso que o ServicoDistancias guarda em cache e invalida seletivamente (T15).
 *
 * CONTRATO: dist[v] = POSITIVE_INFINITY se v é inalcançável; anterior[v] = -1 para a origem e inalcançáveis.
 */
public class ArvoreCaminhos {

    private final int origem;
    private final double[] dist;
    private final int[] anterior;
    private final int nosExpandidos;
    private final long tempoNs;

    public ArvoreCaminhos(int origem, double[] dist, int[] anterior, int nosExpandidos, long tempoNs) {
        this.origem = origem;
        this.dist = dist;
        this.anterior = anterior;
        this.nosExpandidos = nosExpandidos;
        this.tempoNs = tempoNs;
    }

    public int getOrigem() { return origem; }
    public double getDistancia(int destino) { return dist[destino]; }
    public int getAnterior(int vertice) { return anterior[vertice]; }
    public int getNosExpandidos() { return nosExpandidos; }
    public long getTempoNs() { return tempoNs; }

    /** Reconstrói o caminho origem->destino seguindo anterior[]. Lista vazia se inalcançável. O(L). */
    public List<Integer> caminhoAte(int destino) {
        List<Integer> caminho = new ArrayList<>();
        if (destino < 0 || destino >= dist.length || Double.isInfinite(dist[destino])) {
            return caminho;
        }
        for (int v = destino; v != -1; v = anterior[v]) {
            caminho.add(v);
        }
        Collections.reverse(caminho);
        return caminho;
    }
}
