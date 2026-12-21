package rotas.roteamento;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import rotas.modelo.Cenario;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Rota;
import rotas.modelo.Veiculo;

/**
 * Auxiliar COMUM ao RoteadorVRP e à EstrategiaConvencional: dado um veículo e a ORDEM de visita,
 * monta a Rota completa (paradas, horários, caminho de vértices, custo e tempo).
 * Usar o mesmo construtor nas duas estratégias garante que a comparação use as mesmas regras de tempo.
 *
 * Regras (unidades do contrato: custo em m, tempo em min, velocidade em m/min):
 *  - o veículo sai do depósito no início do turno; tempo de viagem = custo / velocidade;
 *  - chegando antes de janelaInicio, espera; o atendimento dura tempoServico;
 *  - a saída do depósito é adiada até o instante em que o veículo chegaria sem precisar esperar no
 *    1º ponto (isso não muda nenhum horário posterior); tempoTotal = retorno - saída.
 */
public final class ConstrutorRota {

    private ConstrutorRota() {}

    /** Calcula (e deixa em cache) as árvores de caminhos de todos os depósitos e pontos do cenário. */
    public static void prepararCache(Cenario cenario, ServicoDistancias distancias) {
        Set<Integer> vertices = new LinkedHashSet<>();
        for (Veiculo v : cenario.getVeiculos()) {
            vertices.add(v.getVerticeDeposito());
        }
        for (PontoAtendimento p : cenario.getPontos()) {
            vertices.add(p.getVerticeId());
        }
        distancias.prepararCache(new ArrayList<>(vertices));
    }

    /** @throws IllegalStateException se algum trecho não tiver caminho (ponto inalcançável). */
    public static Rota montar(Veiculo veiculo, List<PontoAtendimento> sequencia, ServicoDistancias distancias) {
        Rota rota = new Rota(veiculo);
        if (sequencia.isEmpty()) {
            return rota;
        }
        int deposito = veiculo.getVerticeDeposito();
        List<Integer> caminho = rota.getCaminhoVertices();
        caminho.add(deposito);

        int atual = deposito;
        double tempo = veiculo.getInicioTurno();
        double custoTotal = 0;
        double[] chegadas = new double[sequencia.size()];

        for (int i = 0; i < sequencia.size(); i++) {
            PontoAtendimento p = sequencia.get(i);
            double custo = distancias.custo(atual, p.getVerticeId());
            exigirCaminho(custo, atual, p.getVerticeId());
            custoTotal += custo;
            tempo += veiculo.tempoParaPercorrer(custo);
            chegadas[i] = tempo;
            tempo = Math.max(tempo, p.getJanelaInicio()) + p.getTempoServico();
            anexar(caminho, distancias.caminho(atual, p.getVerticeId()));
            atual = p.getVerticeId();
        }
        double volta = distancias.custo(atual, deposito);
        exigirCaminho(volta, atual, deposito);
        custoTotal += volta;
        tempo += veiculo.tempoParaPercorrer(volta);
        anexar(caminho, distancias.caminho(atual, deposito));

        double espera = Math.max(0, sequencia.get(0).getJanelaInicio() - chegadas[0]);
        for (int i = 0; i < sequencia.size(); i++) {
            rota.adicionarParada(sequencia.get(i), i == 0 ? chegadas[0] + espera : chegadas[i]);
        }
        rota.setCustoTotal(custoTotal);
        rota.setTempoTotal(tempo - (veiculo.getInicioTurno() + espera));
        return rota;
    }

    private static void exigirCaminho(double custo, int de, int para) {
        if (Double.isInfinite(custo)) {
            throw new IllegalStateException("Não há caminho do vértice " + de + " ao vértice " + para + ".");
        }
    }

    /** Acrescenta o trecho sem repetir o vértice de junção. */
    private static void anexar(List<Integer> destino, List<Integer> trecho) {
        for (int k = 1; k < trecho.size(); k++) {
            destino.add(trecho.get(k));
        }
    }
}
