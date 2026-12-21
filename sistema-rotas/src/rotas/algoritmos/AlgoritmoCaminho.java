package rotas.algoritmos;

import rotas.estruturas.Grafo;

/**
 * Contrato comum a Dijkstra, A* e Bellman-Ford. O resto do sistema só conhece ESTA interface.
 * Regra: arestas bloqueadas (isBloqueada) são ignoradas; o peso usado é aresta.getCusto().
 */
public interface AlgoritmoCaminho {

    String getNome();

    /** Caminho mínimo de origem até destino. */
    ResultadoCaminho calcular(Grafo grafo, int origem, int destino);

    /** Caminhos mínimos de origem para TODOS os vértices. */
    ArvoreCaminhos calcularArvore(Grafo grafo, int origem);
}
