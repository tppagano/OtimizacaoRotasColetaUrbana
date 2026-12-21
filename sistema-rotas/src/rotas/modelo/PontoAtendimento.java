package rotas.modelo;

/**
 * Ponto de coleta ou entrega, posicionado sobre um vértice do grafo.
 * Responsável: Integrante 3 | Tarefa: T31 (validações; campos já definidos no T00)
 *
 * CONTRATO:
 *   demanda: kg | janelaInicio/janelaFim/tempoServico: minutos desde o início do dia
 *   prioridade: 1 (baixa) a 3 (alta). MAIOR número = MAIS prioritário.
 *   Chegar ANTES de janelaInicio: o veículo espera. Chegar DEPOIS de janelaFim: ponto inviável para essa rota.
 */
public class PontoAtendimento {

    private final int id;
    private final String nome;
    private final int verticeId;
    private final TipoPonto tipo;
    private final double demanda;
    private final double janelaInicio;
    private final double janelaFim;
    private final int prioridade;
    private final double tempoServico;

    public PontoAtendimento(int id, String nome, int verticeId, TipoPonto tipo, double demanda,
                            double janelaInicio, double janelaFim, int prioridade, double tempoServico) {
        this.id = id;
        this.nome = nome;
        this.verticeId = verticeId;
        this.tipo = tipo;
        this.demanda = demanda;
        this.janelaInicio = janelaInicio;
        this.janelaFim = janelaFim;
        this.prioridade = prioridade;
        this.tempoServico = tempoServico;
    }

    public int getId() { return id; }
    public String getNome() { return nome; }
    public int getVerticeId() { return verticeId; }
    public TipoPonto getTipo() { return tipo; }
    public double getDemanda() { return demanda; }
    public double getJanelaInicio() { return janelaInicio; }
    public double getJanelaFim() { return janelaFim; }
    public int getPrioridade() { return prioridade; }
    public double getTempoServico() { return tempoServico; }

    @Override
    public String toString() { return nome + " @V" + verticeId; }
}
