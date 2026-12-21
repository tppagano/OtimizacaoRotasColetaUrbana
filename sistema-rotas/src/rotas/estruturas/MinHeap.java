package rotas.estruturas;

import java.util.ArrayList;

/**
 * Fila de prioridade (mínimo no topo) implementada como heap binária em array.
 * Responsável: Integrante 1 | Tarefa: T13
 *
 * CONTRATO: estratégia de "inserção preguiçosa" — não existe decrease-key.
 * O Dijkstra insere o mesmo vértice várias vezes e ignora a entrada extraída se
 * ele já foi fechado com custo menor.
 *
 * Complexidade: inserir O(log n), extrairMin O(log n), verMin O(1).
 */
public class MinHeap<T> {

    /** Par (valor, prioridade) guardado na heap. */
    public static class Entrada<T> {
        private final T valor;
        private final double prioridade;

        public Entrada(T valor, double prioridade) {
            this.valor = valor;
            this.prioridade = prioridade;
        }

        public T getValor() { return valor; }
        public double getPrioridade() { return prioridade; }

        @Override
        public String toString() { return valor + " (prioridade: " + prioridade + ")"; }
    }

    private final ArrayList<Entrada<T>> dados = new ArrayList<>();

    public void inserir(T valor, double prioridade) {
        if (valor == null) {
            throw new IllegalArgumentException("O valor não pode ser nulo.");
        }
        if (!Double.isFinite(prioridade)) {
            throw new IllegalArgumentException("A prioridade deve ser um número finito.");
        }
        dados.add(new Entrada<>(valor, prioridade));
        subir(dados.size() - 1);
    }

    /** Remove e retorna a menor prioridade. Heap vazia: lança IllegalStateException. */
    public Entrada<T> extrairMin() {
        if (estaVazia()) {
            throw new IllegalStateException("Heap vazia.");
        }
        Entrada<T> minimo = dados.get(0);
        Entrada<T> ultimo = dados.remove(dados.size() - 1);
        if (!dados.isEmpty()) {
            dados.set(0, ultimo);
            descer(0);
        }
        return minimo;
    }

    /** Retorna a menor sem remover. Heap vazia: lança IllegalStateException. */
    public Entrada<T> verMin() {
        if (estaVazia()) {
            throw new IllegalStateException("Heap vazia.");
        }
        return dados.get(0);
    }

    public boolean estaVazia() { return dados.isEmpty(); }

    public int tamanho() { return dados.size(); }

    private void subir(int indice) {
        while (indice > 0) {
            int pai = (indice - 1) / 2;
            if (dados.get(indice).getPrioridade() < dados.get(pai).getPrioridade()) {
                trocar(indice, pai);
                indice = pai;
            } else {
                break;
            }
        }
    }

    private void descer(int indice) {
        int tamanho = dados.size();
        while (true) {
            int esquerdo = 2 * indice + 1;
            int direito = 2 * indice + 2;
            int menor = indice;
            if (esquerdo < tamanho && dados.get(esquerdo).getPrioridade() < dados.get(menor).getPrioridade()) {
                menor = esquerdo;
            }
            if (direito < tamanho && dados.get(direito).getPrioridade() < dados.get(menor).getPrioridade()) {
                menor = direito;
            }
            if (menor == indice) {
                break;
            }
            trocar(indice, menor);
            indice = menor;
        }
    }

    private void trocar(int i, int j) {
        Entrada<T> temporario = dados.get(i);
        dados.set(i, dados.get(j));
        dados.set(j, temporario);
    }
}
