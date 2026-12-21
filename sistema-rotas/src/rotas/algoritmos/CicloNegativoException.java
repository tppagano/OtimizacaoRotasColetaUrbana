package rotas.algoritmos;

/** Lançada pelo Bellman-Ford quando existe ciclo de custo negativo alcançável a partir da origem. */
public class CicloNegativoException extends RuntimeException {
    public CicloNegativoException(String mensagem) { super(mensagem); }
}
