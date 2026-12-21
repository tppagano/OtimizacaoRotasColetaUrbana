package rotas.testes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import rotas.algoritmos.Dijkstra;
import rotas.dados.CenariosValidacao;
import rotas.modelo.Cenario;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Rota;
import rotas.roteamento.EstrategiaConvencional;
import rotas.roteamento.Metricas;
import rotas.roteamento.ResultadoRoteamento;
import rotas.roteamento.RoteadorVRP;
import rotas.roteamento.ServicoDistancias;

/**
 * Prova de que a otimização NÃO é aleatória. Para cada cenário do bairro Tabela:
 *  1) determinismo: rodar o VRP duas vezes dá exatamente a mesma rota (um sorteio daria rotas diferentes);
 *  2) comparação com SORTEIO: o VRP é comparado com 1000 ordens de visita aleatórias dos mesmos pontos
 *     (mesmos veículos, mesmas ruas), contando custo médio, janelas violadas e pontos não atendidos.
 * Rodar: ./run.sh --prova   (ou Run File neste arquivo)
 */
public class ProvaNaoAleatorio {

    private static final int SORTEIOS = 1000;

    public static void main(String[] args) {
        Cenario[] cenarios = {CenariosValidacao.pequeno(), CenariosValidacao.medio(), CenariosValidacao.grande()};
        for (Cenario c : cenarios) {
            provar(c);
        }
    }

    private static void provar(Cenario c) {
        System.out.println("=== " + c.getNome() + ": " + c.getPontos().size() + " pontos, "
                + c.getVeiculos().size() + " veículo(s) ===");
        ServicoDistancias servico = new ServicoDistancias(c.getGrafo(), new Dijkstra());
        ResultadoRoteamento vrp = new RoteadorVRP().gerarRotas(c, servico);
        ResultadoRoteamento vrp2 = new RoteadorVRP().gerarRotas(c, servico);
        System.out.println("1) Mesma rota ao rodar duas vezes? " + (assinatura(vrp).equals(assinatura(vrp2)) ? "SIM (determinístico)" : "NÃO"));

        Metricas mv = Metricas.calcular(vrp, c);
        int atendidosVrp = c.getPontos().size() - mv.getPontosNaoAtendidos();
        System.out.printf(Locale.ROOT, "2) VRP: custo %.0f m | atendidos %d de %d | janelas violadas %d | custo por ponto atendido %.0f m%n",
                mv.getCustoTotal(), atendidosVrp, c.getPontos().size(), mv.getJanelasVioladas(),
                mv.getCustoTotal() / Math.max(1, atendidosVrp));

        // 1000 ordens aleatórias: embaralha os pontos e visita nessa ordem (mesma regra de capacidade do baseline)
        Random random = new Random(12345);
        List<PontoAtendimento> original = new ArrayList<>(c.getPontos());
        double somaCusto = 0, somaPorPonto = 0, somaJanelas = 0, somaNaoAtendidos = 0;
        double melhorPorPonto = Double.MAX_VALUE;
        int vrpMelhor = 0;
        double porPontoVrp = mv.getCustoTotal() / Math.max(1, atendidosVrp);
        for (int i = 0; i < SORTEIOS; i++) {
            Collections.shuffle(c.getPontos(), random);
            Metricas m = Metricas.calcular(new EstrategiaConvencional().gerarRotas(c, servico), c);
            int atendidos = original.size() - m.getPontosNaoAtendidos();
            double porPonto = m.getCustoTotal() / Math.max(1, atendidos);
            somaCusto += m.getCustoTotal();
            somaPorPonto += porPonto;
            somaJanelas += m.getJanelasVioladas();
            somaNaoAtendidos += m.getPontosNaoAtendidos();
            melhorPorPonto = Math.min(melhorPorPonto, porPonto);
            if (porPontoVrp < porPonto) {
                vrpMelhor++;
            }
        }
        c.getPontos().clear();
        c.getPontos().addAll(original);   // devolve o cenário como estava
        System.out.printf(Locale.ROOT, "3) %d ordens ALEATÓRIAS: custo médio %.0f m | janelas violadas (média) %.1f | "
                + "não atendidos (média) %.1f%n", SORTEIOS, somaCusto / SORTEIOS, somaJanelas / SORTEIOS, somaNaoAtendidos / SORTEIOS);
        System.out.printf(Locale.ROOT, "   custo por ponto atendido: aleatório médio %.0f m, melhor sorteio %.0f m, VRP %.0f m%n",
                somaPorPonto / SORTEIOS, melhorPorPonto, porPontoVrp);
        System.out.printf(Locale.ROOT, "   O VRP foi melhor que %d de %d sorteios (%.1f%%) no custo por ponto atendido.%n%n",
                vrpMelhor, SORTEIOS, 100.0 * vrpMelhor / SORTEIOS);
    }

    private static String assinatura(ResultadoRoteamento r) {
        StringBuilder sb = new StringBuilder();
        for (Rota rota : r.getRotas()) {
            sb.append(rota.getVeiculo().getId()).append(':');
            for (PontoAtendimento p : rota.getParadas()) {
                sb.append(p.getId()).append(',');
            }
            sb.append(';');
        }
        return sb.toString();
    }
}
