package rotas.modelo;

/**
 * Rua (trecho) DIRECIONADA de origem para destino. Rua de mão dupla = duas arestas.
 * Responsável: Integrante 1 | Tarefa: T11
 *
 * CONTRATO DE CUSTO:
 *   custo = distancia * fator - bonificacao        (+infinito se a via estiver bloqueada)
 *   - distancia: metros, sempre > 0
 *   - fator: condição da via, SEMPRE >= 1 (1 = livre, 2 = congestionada...). Garante a admissibilidade do A*.
 *   - bonificacao: padrão 0, nunca negativa. Só fica > 0 no experimento do Bellman-Ford (pode gerar custo negativo).
 *   - bloqueada: getCusto() devolve Double.POSITIVE_INFINITY e os algoritmos pulam a aresta.
 *
 * Setters: SÓ o Grafo deve chamar (para avisar os ouvintes). Ninguém mais altera aresta diretamente.
 */
public class Aresta {

    private final int origem;
    private final int destino;
    private final double distancia;
    private double fator = 1.0;
    private double bonificacao = 0.0;
    private boolean bloqueada = false;

    public Aresta(int origem, int destino, double distancia) {
        if (!Double.isFinite(distancia) || distancia <= 0) {
            throw new IllegalArgumentException("A distância deve ser finita e maior que zero.");
        }
        this.origem = origem;
        this.destino = destino;
        this.distancia = distancia;
    }

    public int getOrigem() { return origem; }
    public int getDestino() { return destino; }
    public double getDistancia() { return distancia; }
    public double getFator() { return fator; }
    public double getBonificacao() { return bonificacao; }
    public boolean isBloqueada() { return bloqueada; }

    /** Custo usado por TODOS os algoritmos de caminho. Infinito se a via está bloqueada. */
    public double getCusto() {
        if (bloqueada) {
            return Double.POSITIVE_INFINITY;
        }
        return distancia * fator - bonificacao;
    }

    public void setFator(double fator) {
        if (!Double.isFinite(fator) || fator < 1) {
            throw new IllegalArgumentException("O fator deve ser finito e maior ou igual a 1.");
        }
        this.fator = fator;
    }

    public void setBonificacao(double bonificacao) {
        if (!Double.isFinite(bonificacao) || bonificacao < 0) {
            throw new IllegalArgumentException("A bonificação deve ser finita e maior ou igual a 0.");
        }
        this.bonificacao = bonificacao;
    }

    public void setBloqueada(boolean bloqueada) { this.bloqueada = bloqueada; }

    @Override
    public String toString() {
        return origem + "->" + destino + " (custo=" + getCusto() + (bloqueada ? ", BLOQUEADA" : "") + ")";
    }
}
