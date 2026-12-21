package rotas.algoritmos;

import java.util.Arrays;
import rotas.estruturas.Grafo;
import rotas.modelo.Aresta;

/**
 * Responsável: Integrante 2 | Tarefa: T25
 * Aceita custos negativos (cenário de "via com bonificação"). Detecta ciclo negativo e lança CicloNegativoException.
 *
 * Relaxa todas as arestas em até n-1 passadas (para ao primeiro passe sem mudança). Se ainda houver melhora
 * na n-ésima passada, existe ciclo negativo alcançável a partir da origem.
 * "nosExpandidos" conta quantos vértices alcançados tiveram suas arestas examinadas (somando todas as passadas).
 */
public class BellmanFord implements AlgoritmoCaminho {

    private static final double TOLERANCIA = 1e-9;

    @Override
    public String getNome() { return "Bellman-Ford"; }

    @Override
    public ResultadoCaminho calcular(Grafo grafo, int origem, int destino) {
        validar(grafo, destino);
        long inicio = System.nanoTime();
        ArvoreCaminhos arvore = buscar(grafo, origem);
        return new ResultadoCaminho(origem, destino, arvore.caminhoAte(destino), arvore.getDistancia(destino),
                arvore.getNosExpandidos(), System.nanoTime() - inicio);
    }

    @Override
    public ArvoreCaminhos calcularArvore(Grafo grafo, int origem) {
        return buscar(grafo, origem);
    }

    private ArvoreCaminhos buscar(Grafo grafo, int origem) {
        validar(grafo, origem);
        long inicio = System.nanoTime();
        int n = grafo.totalVertices();
        double[] dist = new double[n];
        int[] anterior = new int[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(anterior, -1);
        dist[origem] = 0.0;
        int nosExpandidos = 0;

        for (int passada = 0; passada < n; passada++) {
            boolean mudou = false;
            for (int u = 0; u < n; u++) {
                if (Double.isInfinite(dist[u])) {
                    continue;   // ainda não alcançado
                }
                nosExpandidos++;
                for (Aresta aresta : grafo.getVizinhos(u)) {
                    double custo = aresta.getCusto();
                    if (Double.isInfinite(custo)) {
                        continue;   // via bloqueada
                    }
                    int v = aresta.getDestino();
                    double nova = dist[u] + custo;
                    if (nova < dist[v] - TOLERANCIA) {
                        dist[v] = nova;
                        anterior[v] = u;
                        mudou = true;
                    }
                }
            }
            if (!mudou) {
                break;
            }
            if (passada == n - 1) {
                throw new CicloNegativoException("Ciclo de custo negativo alcançável a partir do vértice " + origem + ".");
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
