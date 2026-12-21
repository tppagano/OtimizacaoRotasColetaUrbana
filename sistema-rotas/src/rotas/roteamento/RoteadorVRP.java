package rotas.roteamento;

import java.util.ArrayList;
import java.util.List;
import rotas.modelo.Cenario;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Veiculo;

/**
 * Heurística do vizinho mais próximo com restrições.
 * Responsável: Integrante 3 | Tarefas: T34 (capacidade), T35 (janelas de tempo e prioridade)
 *
 * Para cada veículo, em ordem: parte do depósito e, enquanto der, vai para o "melhor vizinho" entre os
 * pontos ainda não atendidos que sejam VIÁVEIS:
 *   T34  carga acumulada + demanda <= capacidade;
 *   T35  chegada <= janelaFim do ponto (chegando cedo, espera até janelaInicio);
 *        e, depois de atender, ainda dá para voltar ao depósito até o fim do turno.
 * "Melhor vizinho" = menor valor de (custo até o ponto / prioridade): quanto MAIOR a prioridade (1 a 3),
 * mais "perto" o ponto parece ficar, então pontos prioritários são puxados para o começo da rota
 * sem abandonar a ideia de vizinho mais próximo. Empate: menor id.
 * O que sobrar no fim vai para naoAtendidos.
 * O tempo de execução medido não inclui o preparo do cache de distâncias.
 */
public class RoteadorVRP implements EstrategiaRoteamento {

    private static final double TOLERANCIA = 1e-9;

    @Override
    public String getNome() { return "VRP - Vizinho mais próximo com restrições"; }

    @Override
    public ResultadoRoteamento gerarRotas(Cenario cenario, ServicoDistancias distancias) {
        ConstrutorRota.prepararCache(cenario, distancias);
        long inicio = System.nanoTime();

        ResultadoRoteamento resultado = new ResultadoRoteamento(getNome());
        List<PontoAtendimento> pendentes = new ArrayList<>(cenario.getPontos());

        for (Veiculo veiculo : cenario.getVeiculos()) {
            List<PontoAtendimento> sequencia = new ArrayList<>();
            int deposito = veiculo.getVerticeDeposito();
            int atual = deposito;
            double tempo = veiculo.getInicioTurno();
            double carga = 0;

            while (true) {
                PontoAtendimento melhor = null;
                double melhorNota = Double.POSITIVE_INFINITY;
                double melhorSaida = 0;

                for (PontoAtendimento p : pendentes) {
                    if (carga + p.getDemanda() > veiculo.getCapacidade() + TOLERANCIA) {
                        continue;   // T34: estoura a capacidade
                    }
                    double ida = distancias.custo(atual, p.getVerticeId());
                    if (Double.isInfinite(ida)) {
                        continue;
                    }
                    double chegada = tempo + veiculo.tempoParaPercorrer(ida);
                    if (chegada > p.getJanelaFim() + TOLERANCIA) {
                        continue;   // T35: chegaria depois do fim da janela
                    }
                    double saida = Math.max(chegada, p.getJanelaInicio()) + p.getTempoServico();
                    double volta = distancias.custo(p.getVerticeId(), deposito);
                    if (Double.isInfinite(volta)
                            || saida + veiculo.tempoParaPercorrer(volta) > veiculo.getFimTurno() + TOLERANCIA) {
                        continue;   // não daria para voltar ao depósito dentro do turno
                    }
                    double nota = ida / Math.max(1, p.getPrioridade());
                    if (nota < melhorNota || (nota == melhorNota && melhor != null && p.getId() < melhor.getId())) {
                        melhor = p;
                        melhorNota = nota;
                        melhorSaida = saida;
                    }
                }
                if (melhor == null) {
                    break;   // nada mais cabe neste veículo
                }
                sequencia.add(melhor);
                pendentes.remove(melhor);
                carga += melhor.getDemanda();
                tempo = melhorSaida;
                atual = melhor.getVerticeId();
            }
            if (!sequencia.isEmpty()) {
                resultado.getRotas().add(ConstrutorRota.montar(veiculo, sequencia, distancias));
            }
        }
        resultado.getNaoAtendidos().addAll(pendentes);
        resultado.setTempoExecucaoNs(System.nanoTime() - inicio);
        return resultado;
    }
}
