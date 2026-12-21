package rotas.modelo;

/**
 * Veículo da frota.
 * Responsável: Integrante 3 | Tarefa: T31 (validações; campos já definidos no T00)
 *
 * CONTRATO DE UNIDADES:
 *   capacidade: kg | velocidade: metros por minuto | turno: minutos desde o início do dia (ex.: 8h = 480)
 *   verticeDeposito: vértice de onde o veículo sai e para onde volta.
 */
public class Veiculo {

    private final int id;
    private final String nome;
    private final double capacidade;
    private final int verticeDeposito;
    private final double velocidade;
    private final double inicioTurno;
    private final double fimTurno;

    public Veiculo(int id, String nome, double capacidade, int verticeDeposito,
                   double velocidade, double inicioTurno, double fimTurno) {
        this.id = id;
        this.nome = nome;
        this.capacidade = capacidade;
        this.verticeDeposito = verticeDeposito;
        this.velocidade = velocidade;
        this.inicioTurno = inicioTurno;
        this.fimTurno = fimTurno;
    }

    public int getId() { return id; }
    public String getNome() { return nome; }
    public double getCapacidade() { return capacidade; }
    public int getVerticeDeposito() { return verticeDeposito; }
    public double getVelocidade() { return velocidade; }
    public double getInicioTurno() { return inicioTurno; }
    public double getFimTurno() { return fimTurno; }

    /** Tempo (min) para percorrer um custo (m) nessa velocidade. */
    public double tempoParaPercorrer(double custo) { return custo / velocidade; }

    @Override
    public String toString() { return nome + " (cap " + capacidade + " kg)"; }
}
