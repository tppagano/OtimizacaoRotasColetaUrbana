package rotas.roteamento;

import java.util.ArrayList;
import java.util.List;
import rotas.modelo.Cenario;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Veiculo;

/**
 * Baseline "rota predefinida": visita os pontos na ORDEM DE CADASTRO, trocando de veículo
 * quando a capacidade estoura. Não otimiza nada — serve de comparação.
 * Responsável: Integrante 2 | Tarefa: T26
 *
 * Não considera janelas de tempo nem prioridade ao montar a rota (por isso Metricas pode contar janelas
 * violadas). Pontos que não cabem em nenhum veículo, ou que ficaram sem caminho, vão para naoAtendidos.
 * O tempo de execução medido não inclui o preparo do cache de distâncias (igual no RoteadorVRP).
 */
public class EstrategiaConvencional implements EstrategiaRoteamento {

    @Override
    public String getNome() { return "Convencional (ordem de cadastro)"; }

    @Override
    public ResultadoRoteamento gerarRotas(Cenario cenario, ServicoDistancias distancias) {
        ConstrutorRota.prepararCache(cenario, distancias);
        long inicio = System.nanoTime();

        ResultadoRoteamento resultado = new ResultadoRoteamento(getNome());
        List<Veiculo> veiculos = cenario.getVeiculos();
        List<List<PontoAtendimento>> sequencias = new ArrayList<>();
        int[] ultimo = new int[veiculos.size()];   // último vértice visitado por cada veículo
        double maiorCapacidade = 0;
        for (int i = 0; i < veiculos.size(); i++) {
            sequencias.add(new ArrayList<>());
            ultimo[i] = veiculos.get(i).getVerticeDeposito();
            maiorCapacidade = Math.max(maiorCapacidade, veiculos.get(i).getCapacidade());
        }

        int vi = 0;
        double carga = 0;
        for (PontoAtendimento p : cenario.getPontos()) {
            if (p.getDemanda() > maiorCapacidade) {
                resultado.getNaoAtendidos().add(p);   // não cabe em nenhum veículo
                continue;
            }
            // capacidade estourou: troca para o próximo veículo
            while (vi < veiculos.size() && carga + p.getDemanda() > veiculos.get(vi).getCapacidade() + 1e-9) {
                vi++;
                carga = 0;
            }
            if (vi == veiculos.size()) {
                resultado.getNaoAtendidos().add(p);   // acabaram os veículos
                continue;
            }
            int deposito = veiculos.get(vi).getVerticeDeposito();
            int alvo = p.getVerticeId();
            boolean alcancavel = !Double.isInfinite(distancias.custo(ultimo[vi], alvo))
                    && !Double.isInfinite(distancias.custo(alvo, deposito));
            if (!alcancavel) {
                resultado.getNaoAtendidos().add(p);
                continue;
            }
            sequencias.get(vi).add(p);
            ultimo[vi] = alvo;
            carga += p.getDemanda();
        }

        for (int i = 0; i < veiculos.size(); i++) {
            if (!sequencias.get(i).isEmpty()) {
                resultado.getRotas().add(ConstrutorRota.montar(veiculos.get(i), sequencias.get(i), distancias));
            }
        }
        resultado.setTempoExecucaoNs(System.nanoTime() - inicio);
        return resultado;
    }
}
