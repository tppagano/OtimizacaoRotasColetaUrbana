package rotas.estruturas;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.function.Consumer;
import rotas.modelo.Aresta;
import rotas.modelo.Vertice;

/**
 * Grafo direcionado e ponderado com LISTA DE ADJACÊNCIA + índice de arestas (HashMap) para acesso O(1).
 * Responsável: Integrante 1 | Tarefas: T11 (base), T14 (operações dinâmicas)
 *
 * Os vértices ficam numa lista: o id de cada vértice é a sua posição (0, 1, 2...), então a ordem é sempre estável.
 */
public class Grafo {

    private final ArrayList<Vertice> vertices = new ArrayList<>();
    private final ArrayList<ArrayList<Aresta>> adjacencia = new ArrayList<>();
    private final HashMap<Long, Aresta> indiceArestas = new HashMap<>();
    private final ArrayList<OuvinteGrafo> ouvintes = new ArrayList<>();
    private int totalArestas = 0;

    // ---------- Construção (T11) ----------

    /** Cria vértice com id = próximo índice livre. Retorna o id criado. */
    public int adicionarVertice(double x, double y) {
        int id = vertices.size();
        vertices.add(new Vertice(id, x, y));   // valida coordenadas
        adjacencia.add(new ArrayList<>());
        return id;
    }

    /** Aresta direcionada origem->destino. Se já existir, lança IllegalArgumentException. */
    public Aresta adicionarAresta(int origem, int destino, double distancia) {
        validarVertice(origem);
        validarVertice(destino);
        if (indiceArestas.containsKey(chave(origem, destino))) {
            throw new IllegalArgumentException("Essa aresta já existe.");
        }
        Aresta aresta = new Aresta(origem, destino, distancia);   // valida a distância
        adjacencia.get(origem).add(aresta);
        indiceArestas.put(chave(origem, destino), aresta);
        totalArestas++;
        return aresta;
    }

    /** Atalho: cria origem->destino e destino->origem com a mesma distância. */
    public void adicionarRuaMaoDupla(int a, int b, double distancia) {
        validarVertice(a);
        validarVertice(b);
        if (a == b) {
            throw new IllegalArgumentException("Os vértices devem ser diferentes.");
        }
        if (indiceArestas.containsKey(chave(a, b)) || indiceArestas.containsKey(chave(b, a))) {
            throw new IllegalArgumentException("Uma das arestas já existe.");
        }
        new Aresta(a, b, distancia);   // só para validar a distância antes de criar qualquer uma das duas
        adicionarAresta(a, b, distancia);
        adicionarAresta(b, a, distancia);
    }

    // ---------- Consulta (T11) ----------

    /** Arestas que SAEM do vértice (inclusive as bloqueadas; quem filtra é o algoritmo). */
    public List<Aresta> getVizinhos(int verticeId) {
        validarVertice(verticeId);
        return Collections.unmodifiableList(adjacencia.get(verticeId));
    }

    public Vertice getVertice(int id) {
        validarVertice(id);
        return vertices.get(id);
    }

    /** Retorna a aresta origem->destino ou null se não existir. O(1) pelo índice. */
    public Aresta getAresta(int origem, int destino) {
        validarVertice(origem);
        validarVertice(destino);
        return indiceArestas.get(chave(origem, destino));
    }

    /** Vértices em ordem de id. */
    public List<Vertice> getVertices() {
        return Collections.unmodifiableList(vertices);
    }

    /** Todas as arestas (para a UI desenhar), em ordem de vértice de origem. */
    public List<Aresta> getArestas() {
        List<Aresta> todas = new ArrayList<>(totalArestas);
        for (ArrayList<Aresta> lista : adjacencia) {
            todas.addAll(lista);
        }
        return Collections.unmodifiableList(todas);
    }

    public int totalVertices() { return vertices.size(); }

    public int totalArestas() { return totalArestas; }

    // ---------- Operações dinâmicas (T14) — TODAS avisam os ouvintes ----------

    /** fator >= 1, senão IllegalArgumentException. */
    public void alterarFator(int origem, int destino, double fator) {
        alterar(origem, destino, aresta -> aresta.setFator(fator));
    }

    /** Usado SÓ no experimento do Bellman-Ford. bonificacao >= 0. */
    public void alterarBonificacao(int origem, int destino, double bonificacao) {
        alterar(origem, destino, aresta -> aresta.setBonificacao(bonificacao));
    }

    public void bloquear(int origem, int destino) {
        alterar(origem, destino, aresta -> aresta.setBloqueada(true));
    }

    public void desbloquear(int origem, int destino) {
        alterar(origem, destino, aresta -> aresta.setBloqueada(false));
    }

    public void adicionarOuvinte(OuvinteGrafo ouvinte) {
        if (ouvinte == null) {
            throw new IllegalArgumentException("O ouvinte não pode ser nulo.");
        }
        if (!ouvintes.contains(ouvinte)) {
            ouvintes.add(ouvinte);
        }
    }

    // ---------- Internos ----------

    /** Aplica a mudança e avisa os ouvintes com o custo antes e depois. */
    private void alterar(int origem, int destino, Consumer<Aresta> mudanca) {
        Aresta aresta = getAresta(origem, destino);
        if (aresta == null) {
            throw new IllegalArgumentException("A aresta não existe.");
        }
        double custoAntigo = aresta.getCusto();
        mudanca.accept(aresta);
        double custoNovo = aresta.getCusto();
        for (OuvinteGrafo ouvinte : ouvintes) {
            ouvinte.arestaAlterada(aresta, custoAntigo, custoNovo);
        }
    }

    private void validarVertice(int id) {
        if (id < 0 || id >= vertices.size()) {
            throw new IllegalArgumentException("Vértice não existe no grafo: " + id);
        }
    }

    private static long chave(int origem, int destino) {
        return ((long) origem << 32) | (destino & 0xFFFFFFFFL);
    }
}
