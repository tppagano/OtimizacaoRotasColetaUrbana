package rotas.roteamento;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import rotas.algoritmos.AlgoritmoCaminho;
import rotas.algoritmos.ArvoreCaminhos;
import rotas.estruturas.Grafo;
import rotas.estruturas.OuvinteGrafo;
import rotas.modelo.Aresta;

/**
 * Fornece custo e caminho entre vértices de interesse (depósitos e pontos), com CACHE de árvores.
 * Responsáveis: Integrante 3 (T33 - matriz/cache) + Integrante 1 (T15 - invalidação seletiva em arestaAlterada)
 * (versão unificada a partir do código do Hugo)
 *
 * Fluxo: prepararCache roda uma árvore por vértice de interesse. custo()/caminho() leem do cache.
 * Quando o grafo muda, arestaAlterada() decide QUAIS árvores recalcular.
 *
 * ATENÇÃO: se ruas ou vértices forem ADICIONADOS depois de o cache existir, chamar recalcularTudo().
 */
public class ServicoDistancias implements OuvinteGrafo {

    private final Grafo grafo;
    private AlgoritmoCaminho algoritmo;
    private final HashMap<Integer, ArvoreCaminhos> cache = new HashMap<>();
    private int arvoresRecalculadas = 0;
    private long tempoRecalculoNs = 0;

    /** O construtor se registra como ouvinte do grafo. */
    public ServicoDistancias(Grafo grafo, AlgoritmoCaminho algoritmo) {
        this.grafo = grafo;
        this.algoritmo = algoritmo;
        grafo.adicionarOuvinte(this);
    }

    /** Calcula e guarda uma árvore para cada vértice da lista (depósitos + pontos). T33 */
    public void prepararCache(List<Integer> verticesInteresse) {
        for (int vertice : verticesInteresse) {
            arvore(vertice);
        }
    }

    /** Custo mínimo de a até b (infinito se não há caminho). Se 'a' não estiver no cache, calcula e guarda. T33 */
    public double custo(int verticeA, int verticeB) {
        return arvore(verticeA).getDistancia(verticeB);
    }

    /** Caminho completo de a até b (lista de vértices; vazia se não há caminho). T33 */
    public List<Integer> caminho(int verticeA, int verticeB) {
        return arvore(verticeA).caminhoAte(verticeB);
    }

    private ArvoreCaminhos arvore(int origem) {
        ArvoreCaminhos a = cache.get(origem);
        if (a == null) {
            a = algoritmo.calcularArvore(grafo, origem);
            cache.put(origem, a);
        }
        return a;
    }

    /**
     * Invalidação SELETIVA (T15): só recalcula as árvores que a mudança da aresta (u -> v) pode ter afetado.
     *  - Custo AUMENTOU (ou bloqueou): só importa se a árvore usa essa rua, isto é, anterior[v] == u.
     *  - Custo DIMINUIU (ou desbloqueou): só importa se agora melhora o custo até v, isto é, dist[u] + novo < dist[v].
     */
    @Override
    public void arestaAlterada(Aresta aresta, double custoAntigo, double custoNovo) {
        if (custoNovo == custoAntigo) {
            return;
        }
        int u = aresta.getOrigem();
        int v = aresta.getDestino();
        List<Integer> afetadas = new ArrayList<>();
        for (ArvoreCaminhos a : cache.values()) {
            boolean afetada;
            if (custoNovo > custoAntigo) {
                afetada = a.getAnterior(v) == u;
            } else {
                afetada = a.getDistancia(u) + custoNovo < a.getDistancia(v);
            }
            if (afetada) {
                afetadas.add(a.getOrigem());
            }
        }
        recalcular(afetadas);
    }

    /** Recalcula TODAS as árvores guardadas (base de comparação com o seletivo). T15 */
    public void recalcularTudo() {
        recalcular(new ArrayList<>(cache.keySet()));
    }

    private void recalcular(List<Integer> origens) {
        long inicio = System.nanoTime();
        for (int origem : origens) {
            cache.put(origem, algoritmo.calcularArvore(grafo, origem));
            arvoresRecalculadas++;
        }
        tempoRecalculoNs += System.nanoTime() - inicio;
    }

    public void setAlgoritmo(AlgoritmoCaminho algoritmo) {
        this.algoritmo = algoritmo;
        cache.clear();
    }

    public Grafo getGrafo() { return grafo; }
    public AlgoritmoCaminho getAlgoritmo() { return algoritmo; }
    public int getArvoresRecalculadas() { return arvoresRecalculadas; }
    public long getTempoRecalculoNs() { return tempoRecalculoNs; }
    public int getTamanhoCache() { return cache.size(); }

    public void zerarEstatisticas() {
        arvoresRecalculadas = 0;
        tempoRecalculoNs = 0;
    }
}
