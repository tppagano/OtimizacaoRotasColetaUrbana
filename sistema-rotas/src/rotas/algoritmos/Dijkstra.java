package rotas.algoritmos;

import java.util.Arrays;
import java.util.List;
import rotas.estruturas.Grafo;
import rotas.estruturas.MinHeap;
import rotas.modelo.Aresta;

/**
 * Menor caminho com Dijkstra usando a MinHeap do projeto.
 * Responsável: Integrante 2 | Tarefas: T22 (implementação), T24 (MinHeap própria)
 *
 * Pré-condição: nenhuma aresta com custo negativo (nesse caso, usar Bellman-Ford).
 * Ruas bloqueadas (custo infinito) são ignoradas.
 */
public class Dijkstra implements AlgoritmoCaminho {

    private static final int TODOS = -1;

    @Override
    public String getNome() { return "Dijkstra"; }

    /** Para assim que o destino sai da fila. */
    @Override
    public ResultadoCaminho calcular(Grafo grafo, int origem, int destino) {
        validar(grafo, destino);
        long inicio = System.nanoTime();
        ArvoreCaminhos arvore = buscar(grafo, origem, destino);
        List<Integer> caminho = arvore.caminhoAte(destino);
        return new ResultadoCaminho(origem, destino, caminho, arvore.getDistancia(destino),
                arvore.getNosExpandidos(), System.nanoTime() - inicio);
    }

    /** Menores caminhos da origem para todos os vértices alcançáveis. */
    @Override
    public ArvoreCaminhos calcularArvore(Grafo grafo, int origem) {
        return buscar(grafo, origem, TODOS);
    }

    private ArvoreCaminhos buscar(Grafo grafo, int origem, int destino) {
        validar(grafo, origem);
        long inicio = System.nanoTime();
        int n = grafo.totalVertices();
        double[] dist = new double[n];
        int[] anterior = new int[n];
        boolean[] fechado = new boolean[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(anterior, -1);
        int nosExpandidos = 0;

        MinHeap<Integer> fila = new MinHeap<>();
        dist[origem] = 0.0;
        fila.inserir(origem, 0.0);

        while (!fila.estaVazia()) {
            int u = fila.extrairMin().getValor();
            if (fechado[u]) {
                continue;   // entrada antiga: u já foi fechado com custo menor
            }
            fechado[u] = true;
            nosExpandidos++;
            if (u == destino) {
                break;
            }
            for (Aresta aresta : grafo.getVizinhos(u)) {
                double custo = aresta.getCusto();
                if (custo < 0) {
                    throw new IllegalArgumentException("Dijkstra não aceita custo negativo: " + aresta);
                }
                if (Double.isInfinite(custo)) {
                    continue;   // via bloqueada
                }
                int v = aresta.getDestino();
                double nova = dist[u] + custo;
                if (nova < dist[v]) {
                    dist[v] = nova;
                    anterior[v] = u;
                    fila.inserir(v, nova);
                }
            }
        }
        return new ArvoreCaminhos(origem, dist, anterior, nosExpandidos, System.nanoTime() - inicio);
    }

    private void validar(Grafo grafo, int vertice) {
        if (grafo == null) {
            throw new IllegalArgumentException("O grafo não pode ser nulo.");
        }
        grafo.getVertice(vertice);   // lança IllegalArgumentException se não existir
    }
}
