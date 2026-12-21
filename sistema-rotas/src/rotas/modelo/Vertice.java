package rotas.modelo;

/**
 * Cruzamento da malha urbana.
 * Responsável: Integrante 1 | Tarefa: T11
 *
 * CONTRATO: o id é o índice do vértice no Grafo (0, 1, 2, ...), atribuído pelo próprio Grafo.
 * Coordenadas em METROS num plano cartesiano (x para a direita, y para cima).
 */
public class Vertice {

    private final int id;
    private final double x;
    private final double y;

    public Vertice(int id, double x, double y) {
        if (id < 0) {
            throw new IllegalArgumentException("O id do vértice não pode ser negativo.");
        }
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("As coordenadas devem ser finitas.");
        }
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public int getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }

    /** Distância em linha reta (metros). Usada pela heurística do A*. */
    public double distanciaEuclidiana(Vertice outro) {
        double dx = x - outro.x;
        double dy = y - outro.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    @Override
    public boolean equals(Object objeto) {
        if (this == objeto) {
            return true;
        }
        return objeto instanceof Vertice && ((Vertice) objeto).id == id;
    }

    @Override
    public int hashCode() { return Integer.hashCode(id); }

    @Override
    public String toString() { return "V" + id; }
}
