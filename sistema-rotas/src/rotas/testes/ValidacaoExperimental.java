package rotas.testes;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import rotas.algoritmos.AStar;
import rotas.algoritmos.ArvoreCaminhos;
import rotas.algoritmos.BellmanFord;
import rotas.algoritmos.CicloNegativoException;
import rotas.algoritmos.Dijkstra;
import rotas.algoritmos.ResultadoCaminho;
import rotas.dados.BairroTabela;
import rotas.dados.CenariosValidacao;
import rotas.estruturas.Grafo;
import rotas.modelo.Aresta;
import rotas.modelo.Cenario;
import rotas.modelo.Rota;
import rotas.roteamento.EstrategiaConvencional;
import rotas.roteamento.EstrategiaRoteamento;
import rotas.roteamento.Metricas;
import rotas.roteamento.ResultadoRoteamento;
import rotas.roteamento.RoteadorVRP;
import rotas.roteamento.ServicoDistancias;

/**
 * Validação experimental do trabalho (mapa real do bairro Tabela, com seeds fixas):
 *   A) algoritmos de caminho mínimo: Dijkstra x A* x Bellman-Ford (inclusive com custos negativos);
 *   B) VRP x estratégia convencional nos três recortes do bairro Tabela, várias seeds;
 *   C) grafo dinâmico: invalidação seletiva x recalcular tudo a cada alteração de via.
 * Rodar: Run File (Shift+F6) ou  java -cp build/classes rotas.testes.ValidacaoExperimental [--rapido]
 * Gera também validacao_resultados.csv (parte B) na pasta atual.
 */
public class ValidacaoExperimental {

    public static void main(String[] args) {
        boolean rapido = args.length > 0 && args[0].equals("--rapido");
        executar(System.out, rapido, "docs/validacao_resultados.csv");
    }

    public static void executar(PrintStream out, boolean rapido, String caminhoCsv) {
        out.println("==============================================================");
        out.println(" VALIDAÇÃO EXPERIMENTAL (bairro Tabela, mapa OpenStreetMap, seeds fixas)");
        out.println("==============================================================");
        algoritmos(out, rapido);
        vrp(out, rapido, caminhoCsv);
        dinamico(out, rapido);
    }

    // ===================================================================== A
    private static void algoritmos(PrintStream out, boolean rapido) {
        out.println();
        out.println("--- A) Algoritmos de caminho mínimo ---");
        Grafo grande = CenariosValidacao.grande().getGrafo();
        Random random = new Random(5);
        int pares = rapido ? 60 : 300;
        long nosD = 0, nosA = 0, tD = 0, tA = 0;
        int divergencias = 0;
        Dijkstra dijkstra = new Dijkstra();
        AStar aStar = new AStar();
        for (int i = 0; i < pares; i++) {
            int o = random.nextInt(grande.totalVertices());
            int d = random.nextInt(grande.totalVertices());
            ResultadoCaminho rd = dijkstra.calcular(grande, o, d);
            ResultadoCaminho ra = aStar.calcular(grande, o, d);
            nosD += rd.getNosExpandidos();
            nosA += ra.getNosExpandidos();
            tD += rd.getTempoNs();
            tA += ra.getTempoNs();
            if (Math.abs(rd.getCusto() - ra.getCusto()) > 1e-6) {
                divergencias++;
            }
        }
        out.printf(Locale.ROOT, "Bairro Tabela 15x15 (%d cruzamentos, %d arestas), %d pares origem-destino aleatórios:%n",
                grande.totalVertices(), grande.totalArestas(), pares);
        out.printf(Locale.ROOT, "  %-10s %16s %18s%n", "Algoritmo", "nós expandidos", "tempo médio (ms)");
        out.printf(Locale.ROOT, "  %-10s %16d %18.3f%n", "Dijkstra", nosD / pares, tD / 1e6 / pares);
        out.printf(Locale.ROOT, "  %-10s %16d %18.3f%n", "A*", nosA / pares, tA / 1e6 / pares);
        out.printf(Locale.ROOT, "  Divergências de custo Dijkstra x A*: %d de %d. A* expande %.1f%% dos nós do Dijkstra.%n",
                divergencias, pares, 100.0 * nosA / nosD);

        // Bellman-Ford x Dijkstra (árvores completas, cidade média)
        Grafo medio = CenariosValidacao.medio().getGrafo();
        int origens = rapido ? 3 : 10;
        long tDij = 0, tBf = 0;
        int dif = 0;
        BellmanFord bf = new BellmanFord();
        for (int i = 0; i < origens; i++) {
            int o = random.nextInt(medio.totalVertices());
            ArvoreCaminhos ad = dijkstra.calcularArvore(medio, o);
            ArvoreCaminhos ab = bf.calcularArvore(medio, o);
            tDij += ad.getTempoNs();
            tBf += ab.getTempoNs();
            for (int v = 0; v < medio.totalVertices(); v++) {
                if (Math.abs(ad.getDistancia(v) - ab.getDistancia(v)) > 1e-6) {
                    dif++;
                }
            }
        }
        out.printf(Locale.ROOT, "Bairro Tabela 10x10, árvore completa (%d origens): Dijkstra %.2f ms, Bellman-Ford %.2f ms por origem; "
                + "distâncias divergentes: %d.%n", origens, tDij / 1e6 / origens, tBf / 1e6 / origens, dif);

        // custos negativos (vias com bonificação)
        int aplicadas = 0;
        List<Aresta> todas = new ArrayList<>(medio.getArestas());
        while (aplicadas < 20) {
            Aresta a = todas.get(random.nextInt(todas.size()));
            if (a.getBonificacao() > 0 || (medio.getAresta(a.getDestino(), a.getOrigem()) != null
                    && medio.getAresta(a.getDestino(), a.getOrigem()).getBonificacao() > 0)) {
                continue;
            }
            medio.alterarBonificacao(a.getOrigem(), a.getDestino(), a.getDistancia() * a.getFator() + 20);   // custo = -20
            try {
                bf.calcularArvore(medio, 0);
                aplicadas++;
            } catch (CicloNegativoException ciclo) {
                medio.alterarBonificacao(a.getOrigem(), a.getDestino(), 0);   // desfaz: criaria ciclo negativo
            }
        }
        int dijkstraRecusou = 0, bfOtimo = 0, tentativas = rapido ? 10 : 30;
        for (int i = 0; i < tentativas; i++) {
            int o = random.nextInt(medio.totalVertices());
            try {
                dijkstra.calcularArvore(medio, o);
            } catch (IllegalArgumentException custoNegativo) {
                dijkstraRecusou++;
            }
            ArvoreCaminhos ab = bf.calcularArvore(medio, o);
            boolean otimo = true;
            for (Aresta a : medio.getArestas()) {
                double du = ab.getDistancia(a.getOrigem());
                if (!Double.isInfinite(du) && !Double.isInfinite(a.getCusto())
                        && du + a.getCusto() < ab.getDistancia(a.getDestino()) - 1e-6) {
                    otimo = false;
                }
            }
            if (otimo) {
                bfOtimo++;
            }
        }
        out.printf(Locale.ROOT, "Com %d vias de custo negativo: Dijkstra recusou %d de %d origens (custo negativo); "
                + "Bellman-Ford resolveu todas e satisfez a condição de otimalidade em %d de %d.%n",
                aplicadas, dijkstraRecusou, tentativas, bfOtimo, tentativas);
    }

    // ===================================================================== B
    private static void vrp(PrintStream out, boolean rapido, String caminhoCsv) {
        out.println();
        out.println("--- B) VRP (vizinho mais próximo com restrições) x Convencional (ordem de cadastro) ---");
        out.println("Mesmo recorte do bairro, mesmos pontos e veículos; cada estratégia usa um ServicoDistancias novo.");
        int[][] tamanhos = {{5, 1, 5}, {10, 2, 15}, {15, 3, 30}};   // lado, veículos, pontos (cenários atuais do bairro Tabela)
        String[] nomes = {"pequeno", "médio", "grande"};
        int seeds = rapido ? 2 : 5;
        StringBuilder csv = new StringBuilder(
                "cenario,seed,estrategia,custo_total_m,tempo_total_min,veiculos_usados,ocupacao_media,"
                + "janelas_violadas,nao_atendidos,tempo_execucao_ms\n");

        for (int t = 0; t < tamanhos.length; t++) {
            int lado = tamanhos[t][0], nv = tamanhos[t][1], np = tamanhos[t][2];
            double[][] soma = new double[2][7];
            for (int s = 1; s <= seeds; s++) {
                Cenario cenario = BairroTabela.cenario("Tabela " + lado + "x" + lado, lado, nv, np, s);
                Grafo grafo = cenario.getGrafo();
                EstrategiaRoteamento[] estrategias = {new EstrategiaConvencional(), new RoteadorVRP()};
                for (int e = 0; e < 2; e++) {
                    ServicoDistancias servico = new ServicoDistancias(grafo, new Dijkstra());
                    ResultadoRoteamento r = estrategias[e].gerarRotas(cenario, servico);
                    Metricas m = Metricas.calcular(r, cenario);
                    double[] v = {m.getCustoTotal(), m.getTempoTotal(), m.getVeiculosUsados(), m.getOcupacaoMedia() * 100,
                        m.getJanelasVioladas(), m.getPontosNaoAtendidos(), m.getTempoExecucaoMs()};
                    for (int k = 0; k < 7; k++) {
                        soma[e][k] += v[k];
                    }
                    csv.append(String.format(Locale.ROOT, "%s,%d,%s,%.1f,%.1f,%d,%.3f,%d,%d,%.3f%n", nomes[t], s,
                            estrategias[e].getNome(), v[0], v[1], (int) v[2], m.getOcupacaoMedia(), (int) v[4],
                            (int) v[5], v[6]));
                }
            }
            out.printf(Locale.ROOT, "%n%s: mapa %dx%d, %d veículos, %d pontos (média de %d seeds)%n",
                    nomes[t], lado, lado, nv, np, seeds);
            String[] rotulos = {"Custo total (m)", "Tempo total (min)", "Veículos usados", "Ocupação média (%)",
                "Janelas violadas", "Não atendidos", "Tempo de execução (ms)"};
            out.printf(Locale.ROOT, "  %-24s %14s %14s %10s%n", "Métrica", "Convencional", "VRP", "Variação");
            for (int k = 0; k < 7; k++) {
                double c = soma[0][k] / seeds, v = soma[1][k] / seeds;
                String variacao = c == 0 ? "—" : String.format(Locale.ROOT, "%+.1f%%", (v - c) / c * 100);
                out.printf(Locale.ROOT, "  %-24s %14.1f %14.1f %10s%n", rotulos[k], c, v, variacao);
            }
        }
        out.println();
        out.println("Leitura: compare custo, tempo, ocupação e atendimento nos recortes reais do bairro Tabela.");
        out.println("O VRP prioriza pontos viáveis considerando capacidade, janelas de atendimento e retorno ao depósito;");
        out.println("por isso, pode deixar pontos sem atendimento quando não há veículo/horário viável.");
        if (caminhoCsv != null) {
            try {
                Files.write(Paths.get(caminhoCsv), csv.toString().getBytes(StandardCharsets.UTF_8));
                out.println("Dados da parte B salvos em " + Paths.get(caminhoCsv).toAbsolutePath());
            } catch (IOException e) {
                out.println("(não foi possível salvar " + caminhoCsv + ": " + e.getMessage() + ")");
            }
        }
    }

    // ===================================================================== C
    private static void dinamico(PrintStream out, boolean rapido) {
        out.println();
        out.println("--- C) Grafo dinâmico: invalidação seletiva x recalcular tudo a cada alteração de via ---");
        int eventos = rapido ? 12 : 30;
        Cenario cenarioA = CenariosValidacao.medio();   // seletivo (ouvinte do grafo)
        Cenario cenarioB = CenariosValidacao.medio();   // recalcula tudo (mesma cidade, mesma seed)
        Grafo ga = cenarioA.getGrafo(), gb = cenarioB.getGrafo();
        ServicoDistancias sa = new ServicoDistancias(ga, new Dijkstra());
        ServicoDistancias sb = new ServicoDistancias(gb, new Dijkstra());
        RoteadorVRP vrp = new RoteadorVRP();
        ResultadoRoteamento ra = vrp.gerarRotas(cenarioA, sa);
        vrp.gerarRotas(cenarioB, sb);
        int cacheInicial = sa.getTamanhoCache();
        sa.zerarEstatisticas();
        sb.zerarEstatisticas();

        Random random = new Random(77);
        List<Aresta> bloqueadas = new ArrayList<>();
        int iguais = 0;
        for (int ev = 0; ev < eventos; ev++) {
            Aresta alvo = escolherAresta(ga, ra, random);
            int o = alvo.getOrigem(), d = alvo.getDestino();
            double sorteio = random.nextDouble();
            Aresta emB = gb.getAresta(o, d);
            if (!bloqueadas.isEmpty() && sorteio < 0.3) {
                Aresta liberar = bloqueadas.remove(random.nextInt(bloqueadas.size()));
                ga.desbloquear(liberar.getOrigem(), liberar.getDestino());                          // A: ouvinte seletivo
                gb.getAresta(liberar.getOrigem(), liberar.getDestino()).setBloqueada(false);        // B: sem ouvinte
            } else if (sorteio < 0.65) {
                double fator = 1.5 + 2.5 * random.nextDouble();
                ga.alterarFator(o, d, fator);
                emB.setFator(fator);
            } else if (!alvo.isBloqueada()) {
                ga.bloquear(o, d);
                emB.setBloqueada(true);
                bloqueadas.add(alvo);
            }
            sb.recalcularTudo();   // B: refaz TODAS as árvores do cache a cada alteração

            ra = vrp.gerarRotas(cenarioA, sa);
            ResultadoRoteamento rb = vrp.gerarRotas(cenarioB, sb);
            double ca = Metricas.calcular(ra, cenarioA).getCustoTotal();
            double cb = Metricas.calcular(rb, cenarioB).getCustoTotal();
            if (Math.abs(ca - cb) < 1e-6) {
                iguais++;
            }
        }
        out.printf(Locale.ROOT, "Bairro Tabela (10x10), %d eventos (congestionar, bloquear, liberar); cache inicial: %d árvores.%n",
                eventos, cacheInicial);
        out.printf(Locale.ROOT, "  %-30s %12s %14s%n", "", "Seletivo", "Recalcular tudo");
        out.printf(Locale.ROOT, "  %-30s %12d %14d%n", "Árvores recalculadas (total)", sa.getArvoresRecalculadas(),
                sb.getArvoresRecalculadas());
        out.printf(Locale.ROOT, "  %-30s %12.1f %14.1f%n", "Tempo de recálculo (ms)", sa.getTempoRecalculoNs() / 1e6,
                sb.getTempoRecalculoNs() / 1e6);
        out.printf(Locale.ROOT, "  Redução de árvores recalculadas: %.1f%% | de tempo: %.1f%%%n",
                100.0 * (1 - (double) sa.getArvoresRecalculadas() / sb.getArvoresRecalculadas()),
                100.0 * (1 - (double) sa.getTempoRecalculoNs() / sb.getTempoRecalculoNs()));
        out.printf(Locale.ROOT, "  Rotas com o mesmo custo nas duas abordagens: %d de %d eventos.%n", iguais, eventos);
    }

    /** 60% das vezes, uma rua usada pelas rotas atuais (alteração que de fato importa); senão, qualquer rua. */
    private static Aresta escolherAresta(Grafo grafo, ResultadoRoteamento rotas, Random random) {
        if (random.nextDouble() < 0.6 && !rotas.getRotas().isEmpty()) {
            Rota rota = rotas.getRotas().get(random.nextInt(rotas.getRotas().size()));
            List<Integer> caminho = rota.getCaminhoVertices();
            if (caminho.size() >= 2) {
                int k = random.nextInt(caminho.size() - 1);
                Aresta a = grafo.getAresta(caminho.get(k), caminho.get(k + 1));
                if (a != null) {
                    return a;
                }
            }
        }
        List<Aresta> todas = grafo.getArestas();
        return todas.get(random.nextInt(todas.size()));
    }
}
