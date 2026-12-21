package rotas.algoritmos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import rotas.estruturas.Grafo;
import rotas.estruturas.MinHeap;
import rotas.modelo.Aresta;
import rotas.modelo.Vertice;

/**
 * Responsável: Integrante 2 | Tarefa: T23
 * Heurística: distância euclidiana até o destino (Vertice.distanciaEuclidiana).
 * É admissível porque fator >= 1 e bonificacao = 0 fora do experimento do Bellman-Ford.
 *
 * Mesma estrutura do Dijkstra (MinHeap com inserção preguiçosa); a única diferença é que a prioridade
 * na fila é f = g + h, em que g é o custo já percorrido e h a distância em linha reta até o destino.
 */
public class AStar implements AlgoritmoCaminho {

    @Override
    public String getNome() { return "A*"; }

    @Override
    public ResultadoCaminho calcular(Grafo grafo, int origem, int destino) {
        if (grafo == null) {
            throw new IllegalArgumentException("O grafo não pode ser nulo.");
        }
        grafo.getVertice(origem);    // lançam IllegalArgumentException se não existirem
        Vertice alvo = grafo.getVertice(destino);

        long inicio = System.nanoTime();
        int n = grafo.totalVertices();
        double[] custo = new double[n];
        int[] anterior = new int[n];
        boolean[] fechado = new boolean[n];
        Arrays.fill(custo, Double.POSITIVE_INFINITY);
        Arrays.fill(anterior, -1);
        int nosExpandidos = 0;

        MinHeap<Integer> fila = new MinHeap<>();
        custo[origem] = 0.0;
        fila.inserir(origem, grafo.getVertice(origem).distanciaEuclidiana(alvo));

        while (!fila.estaVazia()) {
            int u = fila.extrairMin().getValor();
            if (fechado[u]) {
                continue;   // entrada antiga
            }
            fechado[u] = true;
            nosExpandidos++;
            if (u == destino) {
                break;
            }
            for (Aresta aresta : grafo.getVizinhos(u)) {
                if (aresta.getBonificacao() > 0) {
                    throw new IllegalArgumentException("A* não garante a heurística admissível com bonificação "
                            + "(use Bellman-Ford): " + aresta);
                }
                double c = aresta.getCusto();
                if (Double.isInfinite(c)) {
                    continue;   // via bloqueada
                }
                int v = aresta.getDestino();
                if (fechado[v]) {
                    continue;
                }
                double nova = custo[u] + c;
                if (nova < custo[v]) {
                    custo[v] = nova;
                    anterior[v] = u;
                    fila.inserir(v, nova + grafo.getVertice(v).distanciaEuclidiana(alvo));
                }
            }
        }

        List<Integer> caminho = new ArrayList<>();
        if (!Double.isInfinite(custo[destino])) {
            for (int v = destino; v != -1; v = anterior[v]) {
                caminho.add(v);
            }
            Collections.reverse(caminho);
        }
        return new ResultadoCaminho(origem, destino, caminho, custo[destino],
                nosExpandidos, System.nanoTime() - inicio);
    }

    /** A* precisa de um destino; para um-para-todos, delegar ao Dijkstra. */
    @Override
    public ArvoreCaminhos calcularArvore(Grafo grafo, int origem) {
        return new Dijkstra().calcularArvore(grafo, origem);
    }
}
