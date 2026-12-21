package rotas.roteamento;

import java.util.ArrayList;
import java.util.List;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Rota;

/** Saída de qualquer estratégia: rotas geradas + pontos que não couberam em nenhum veículo. */
public class ResultadoRoteamento {

    private final String nomeEstrategia;
    private final List<Rota> rotas = new ArrayList<>();
    private final List<PontoAtendimento> naoAtendidos = new ArrayList<>();
    private long tempoExecucaoNs;

    public ResultadoRoteamento(String nomeEstrategia) { this.nomeEstrategia = nomeEstrategia; }

    public String getNomeEstrategia() { return nomeEstrategia; }
    public List<Rota> getRotas() { return rotas; }
    public List<PontoAtendimento> getNaoAtendidos() { return naoAtendidos; }
    public long getTempoExecucaoNs() { return tempoExecucaoNs; }
    public void setTempoExecucaoNs(long tempoExecucaoNs) { this.tempoExecucaoNs = tempoExecucaoNs; }
}
