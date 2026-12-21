package rotas.testes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import rotas.algoritmos.AStar;
import rotas.algoritmos.ArvoreCaminhos;
import rotas.algoritmos.BellmanFord;
import rotas.algoritmos.CicloNegativoException;
import rotas.algoritmos.Dijkstra;
import rotas.algoritmos.ResultadoCaminho;
import rotas.app.SistemaRotas;
import rotas.dados.CenariosValidacao;
import rotas.dados.GeradorCidadeSintetica;
import rotas.estruturas.Grafo;
import rotas.modelo.Aresta;
import rotas.modelo.Cenario;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Rota;
import rotas.modelo.TipoPonto;
import rotas.modelo.Veiculo;
import rotas.roteamento.EstrategiaConvencional;
import rotas.roteamento.EstrategiaRoteamento;
import rotas.roteamento.Metricas;
import rotas.roteamento.ResultadoRoteamento;
import rotas.roteamento.RoteadorVRP;
import rotas.roteamento.ServicoDistancias;

/**
 * Testes das Partes 2 (A*, Bellman-Ford), 3 (Convencional, Metricas), 4 (cenários, VRP) e 5 (fachada).
 * Rodar: botão direito no arquivo -> Run File (Shift+F6). Cada linha mostra [OK] ou [FALHOU].
 */
public class TesteParte3a5 {

    static int ok = 0, falhou = 0;

    public static void main(String[] args) {
        System.out.println("===== PARTE 2: A* =====");
        executar("A* = Dijkstra em 200 pares (cidade com ruas alteradas/bloqueadas) e expande menos nós", TesteParte3a5::aStarIgualDijkstra);
        executar("A*: sem caminho => custo infinito e lista vazia; origem=destino => [origem], custo 0", TesteParte3a5::aStarCasosLimite);
        executar("A* recusa bonificação (heurística deixaria de ser admissível)", TesteParte3a5::aStarRecusaBonificacao);
        System.out.println("===== PARTE 2: Bellman-Ford =====");
        executar("Bellman-Ford = Dijkstra sem bonificação (árvore completa)", TesteParte3a5::bellmanIgualDijkstra);
        executar("Bellman-Ford = Floyd-Warshall com custos NEGATIVOS", TesteParte3a5::bellmanContraFloyd);
        executar("Bellman-Ford lança CicloNegativoException quando há ciclo negativo", TesteParte3a5::bellmanCicloNegativo);
        executar("ServicoDistancias com Bellman-Ford acompanha alterações de bonificação", TesteParte3a5::servicoComBellman);
        System.out.println("===== PARTE 3: Metricas e Convencional =====");
        executar("Metricas calcula custo, tempo, veículos, ocupação, janelas e não atendidos", TesteParte3a5::metricasValores);
        executar("Convencional: ordem de cadastro, capacidade respeitada, cada ponto uma vez", TesteParte3a5::convencionalInvariantes);
        System.out.println("===== PARTE 4: Cenários e VRP =====");
        executar("gerarCenario: reprodutível por seed e com dados válidos", TesteParte3a5::cenarioValido);
        executar("CenariosValidacao: pequeno, médio e grande com os tamanhos combinados", TesteParte3a5::cenariosFixos);
        executar("VRP: capacidade, janelas e turno respeitados; cada ponto uma vez; caminho válido", TesteParte3a5::vrpInvariantes);
        executar("VRP: 0 janelas violadas e custo menor que o convencional (médio e grande)", TesteParte3a5::vrpMelhorQueConvencional);
        executar("VRP: ponto fora da capacidade de qualquer veículo vai para não atendidos", TesteParte3a5::vrpNaoAtendidos);
        executar("VRP: prioridade maior é puxada para antes (mesma distância)", TesteParte3a5::vrpPrioridade);
        System.out.println("===== PARTE 5: Fachada SistemaRotas =====");
        executar("fachada: otimizar e baseline devolvem rotas; métricas calculam", TesteParte3a5::fachadaBasica);
        executar("fachada: bloquear via usada faz a rota desviar; desbloquear volta a permitir", TesteParte3a5::fachadaBloqueio);
        executar("fachada: remover/limpar veículos e pontos descarta resultados e permite recomeçar do zero", TesteParte3a5::fachadaRemoverELimpar);
        executar("fachada: sem cenário carregado lança IllegalStateException", TesteParte3a5::fachadaSemCenario);

        System.out.println();
        System.out.println("TOTAL: " + ok + " ok, " + falhou + " falharam");
    }

    // ================= PARTE 2: A* =================

    private static void aStarIgualDijkstra() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(15, 15, 100, 7);
        Random r = new Random(1);
        alterarAleatoriamente(g, r, 60);
        Dijkstra dij = new Dijkstra();
        AStar as = new AStar();
        long nosD = 0, nosA = 0;
        for (int i = 0; i < 200; i++) {
            int o = r.nextInt(g.totalVertices()), d = r.nextInt(g.totalVertices());
            ResultadoCaminho rd = dij.calcular(g, o, d), ra = as.calcular(g, o, d);
            verificar(igual(rd.getCusto(), ra.getCusto()), "custos diferentes " + o + "->" + d);
            verificar(rd.isEncontrado() == ra.isEncontrado(), "encontrado diferente");
            if (ra.isEncontrado()) {
                verificar(igual(somaCaminho(g, ra.getCaminho()), ra.getCusto()), "soma do caminho do A* não bate");
            }
            nosD += rd.getNosExpandidos();
            nosA += ra.getNosExpandidos();
        }
        verificar(nosA < nosD, "A* devia expandir menos nós que o Dijkstra (" + nosA + " x " + nosD + ")");
    }

    private static void aStarCasosLimite() {
        Grafo g = new Grafo();
        for (int i = 0; i < 4; i++) {
            g.adicionarVertice(i * 100, 0);
        }
        g.adicionarRuaMaoDupla(0, 1, 100);
        g.adicionarRuaMaoDupla(2, 3, 100);   // 2 e 3 ficam isolados de 0 e 1
        ResultadoCaminho sem = new AStar().calcular(g, 0, 3);
        verificar(!sem.isEncontrado() && sem.getCaminho().isEmpty(), "sem caminho: lista devia ser vazia");
        verificar(Double.isInfinite(sem.getCusto()), "sem caminho: custo devia ser infinito");
        ResultadoCaminho mesmo = new AStar().calcular(g, 1, 1);
        verificar(mesmo.getCaminho().equals(List.of(1)) && mesmo.getCusto() == 0, "origem=destino");
        esperaExcecao("vértice inexistente", () -> new AStar().calcular(g, 0, 99));
    }

    private static void aStarRecusaBonificacao() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(4, 4, 100, 1);
        Aresta a = g.getArestas().get(0);
        g.alterarBonificacao(a.getOrigem(), a.getDestino(), 10);
        esperaExcecao("A* com bonificação", () -> {
            for (int d = 1; d < g.totalVertices(); d++) {
                new AStar().calcular(g, a.getOrigem(), d);
            }
        });
    }

    // ================= PARTE 2: Bellman-Ford =================

    private static void bellmanIgualDijkstra() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(12, 12, 100, 3);
        alterarAleatoriamente(g, new Random(2), 50);
        Dijkstra dij = new Dijkstra();
        BellmanFord bf = new BellmanFord();
        for (int o = 0; o < g.totalVertices(); o += 7) {
            ArvoreCaminhos ad = dij.calcularArvore(g, o), ab = bf.calcularArvore(g, o);
            for (int v = 0; v < g.totalVertices(); v++) {
                verificar(igual(ad.getDistancia(v), ab.getDistancia(v)), "distância diferente " + o + "->" + v);
            }
            ResultadoCaminho rc = bf.calcular(g, o, (o + 13) % g.totalVertices());
            if (rc.isEncontrado()) {
                verificar(igual(somaCaminho(g, rc.getCaminho()), rc.getCusto()), "soma do caminho do BF não bate");
            }
        }
    }

    private static void bellmanContraFloyd() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(5, 5, 100, 4);
        // 3 ruas bem separadas ficam com custo NEGATIVO (-20): distância*fator - bonificação
        int[][] ruas = {{0, 1}, {12, 13}, {23, 24}};
        for (int[] rua : ruas) {
            Aresta a = g.getAresta(rua[0], rua[1]);
            if (a == null) {
                a = g.getAresta(rua[1], rua[0]);
            }
            g.alterarBonificacao(a.getOrigem(), a.getDestino(), a.getDistancia() * a.getFator() + 20);
            verificar(a.getCusto() < 0, "a rua devia ter custo negativo");
        }
        int n = g.totalVertices();
        double[][] f = floyd(g);
        for (int i = 0; i < n; i++) {
            verificar(f[i][i] >= -1e-9, "o cenário de teste não pode ter ciclo negativo");
        }
        BellmanFord bf = new BellmanFord();
        for (int o = 0; o < n; o++) {
            ArvoreCaminhos arvore = bf.calcularArvore(g, o);
            for (int d = 0; d < n; d++) {
                verificar(igual(arvore.getDistancia(d), f[o][d]), "BF != Floyd em " + o + "->" + d);
            }
        }
        esperaExcecao("Dijkstra com custo negativo", () -> new Dijkstra().calcularArvore(g, 0));
    }

    private static void bellmanCicloNegativo() {
        Grafo g = new Grafo();
        for (int i = 0; i < 3; i++) {
            g.adicionarVertice(i * 100, 0);
        }
        g.adicionarRuaMaoDupla(0, 1, 100);
        g.adicionarRuaMaoDupla(1, 2, 100);
        g.alterarBonificacao(0, 1, 150);   // 0->1 custa -50
        g.alterarBonificacao(1, 0, 150);   // 1->0 custa -50: ciclo 0->1->0 vale -100
        boolean lancou = false;
        try {
            new BellmanFord().calcularArvore(g, 0);
        } catch (CicloNegativoException esperada) {
            lancou = true;
        }
        verificar(lancou, "devia lançar CicloNegativoException");
    }

    private static void servicoComBellman() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(5, 5, 100, 6);
        ServicoDistancias servico = new ServicoDistancias(g, new BellmanFord());
        List<Integer> todos = new ArrayList<>();
        for (int v = 0; v < g.totalVertices(); v++) {
            todos.add(v);
        }
        servico.prepararCache(todos);
        Aresta a = g.getArestas().get(5);
        g.alterarBonificacao(a.getOrigem(), a.getDestino(), a.getDistancia() * a.getFator() + 10);   // custo -10
        g.bloquear(g.getArestas().get(20).getOrigem(), g.getArestas().get(20).getDestino());
        double[][] f = floyd(g);
        for (int i = 0; i < g.totalVertices(); i++) {
            verificar(f[i][i] >= -1e-9, "ciclo negativo no cenário de teste");
            for (int j = 0; j < g.totalVertices(); j++) {
                verificar(igual(servico.custo(i, j), f[i][j]), "serviço != Floyd em " + i + "->" + j);
            }
        }
    }

    // ================= PARTE 3 =================

    private static void metricasValores() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(3, 3, 100, 1);
        Cenario c = new Cenario("t", 1, g);
        Veiculo v1 = new Veiculo(1, "A", 100, 0, 100, 0, 1000);
        Veiculo v2 = new Veiculo(2, "B", 200, 0, 100, 0, 1000);
        Veiculo v3 = new Veiculo(3, "C", 200, 0, 100, 0, 1000);   // não usado
        PontoAtendimento p1 = new PontoAtendimento(1, "p1", 1, TipoPonto.ENTREGA, 50, 0, 100, 1, 0);
        PontoAtendimento p2 = new PontoAtendimento(2, "p2", 2, TipoPonto.ENTREGA, 100, 0, 100, 1, 0);
        PontoAtendimento p3 = new PontoAtendimento(3, "p3", 3, TipoPonto.ENTREGA, 10, 0, 100, 1, 0);
        ResultadoRoteamento r = new ResultadoRoteamento("manual");
        Rota r1 = new Rota(v1);
        r1.adicionarParada(p1, 50);            // dentro da janela
        r1.setCustoTotal(1000);
        r1.setTempoTotal(30);
        Rota r2 = new Rota(v2);
        r2.adicionarParada(p2, 150);           // chegou depois de janelaFim=100: violada
        r2.setCustoTotal(2000);
        r2.setTempoTotal(50);
        r.getRotas().add(r1);
        r.getRotas().add(r2);
        r.getRotas().add(new Rota(v3));        // rota vazia: ignorada
        r.getNaoAtendidos().add(p3);
        r.setTempoExecucaoNs(2_000_000);
        c.getVeiculos().add(v1);
        Metricas m = Metricas.calcular(r, c);
        verificar(igual(m.getCustoTotal(), 3000), "custoTotal");
        verificar(igual(m.getTempoTotal(), 80), "tempoTotal");
        verificar(m.getVeiculosUsados() == 2, "veiculosUsados");
        verificar(igual(m.getOcupacaoMedia(), (50.0 / 100 + 100.0 / 200) / 2), "ocupacaoMedia");
        verificar(m.getJanelasVioladas() == 1, "janelasVioladas");
        verificar(m.getPontosNaoAtendidos() == 1, "pontosNaoAtendidos");
        verificar(igual(m.getTempoExecucaoMs(), 2.0), "tempoExecucaoMs");
    }

    private static void convencionalInvariantes() {
        Cenario c = CenariosValidacao.medio();
        ServicoDistancias s = new ServicoDistancias(c.getGrafo(), new Dijkstra());
        ResultadoRoteamento r = new EstrategiaConvencional().gerarRotas(c, s);
        conferirResultado(c, r, false);
        // a ordem de visita dentro de cada rota segue a ordem de cadastro, e os veículos são usados em sequência
        int ultimoId = 0, ultimoVeiculo = 0;
        for (Rota rota : r.getRotas()) {
            verificar(rota.getVeiculo().getId() > ultimoVeiculo, "veículos fora de ordem");
            ultimoVeiculo = rota.getVeiculo().getId();
            for (PontoAtendimento p : rota.getParadas()) {
                verificar(p.getId() > ultimoId, "pontos fora da ordem de cadastro");
                ultimoId = p.getId();
            }
        }
    }

    // ================= PARTE 4 =================

    private static void cenarioValido() {
        Cenario a = GeradorCidadeSintetica.gerarCenario("x", GeradorCidadeSintetica.gerarGrafo(10, 10, 100, 5), 3, 20, 9);
        Cenario b = GeradorCidadeSintetica.gerarCenario("x", GeradorCidadeSintetica.gerarGrafo(10, 10, 100, 5), 3, 20, 9);
        verificar(a.getPontos().size() == 20 && a.getVeiculos().size() == 3, "quantidades");
        Set<Integer> vertices = new HashSet<>();
        double demanda = 0, capacidade = 0;
        for (int i = 0; i < 20; i++) {
            PontoAtendimento p = a.getPontos().get(i), q = b.getPontos().get(i);
            verificar(p.getVerticeId() == q.getVerticeId() && p.getDemanda() == q.getDemanda()
                    && p.getJanelaInicio() == q.getJanelaInicio() && p.getPrioridade() == q.getPrioridade(),
                    "mesma seed deve dar o mesmo cenário");
            verificar(p.getVerticeId() > 0 && p.getVerticeId() < 100, "ponto fora da cidade ou no depósito");
            verificar(vertices.add(p.getVerticeId()), "dois pontos no mesmo vértice");
            verificar(p.getDemanda() > 0 && p.getTempoServico() >= 0, "demanda/serviço inválidos");
            verificar(p.getJanelaInicio() < p.getJanelaFim(), "janela invertida");
            verificar(p.getPrioridade() >= 1 && p.getPrioridade() <= 3, "prioridade fora de 1..3");
            demanda += p.getDemanda();
        }
        for (Veiculo v : a.getVeiculos()) {
            verificar(v.getVerticeDeposito() == 0 && v.getCapacidade() > 0 && v.getVelocidade() > 0
                    && v.getInicioTurno() < v.getFimTurno(), "veículo inválido");
            capacidade += v.getCapacidade();
        }
        verificar(capacidade >= demanda, "capacidade total menor que a demanda total");
        esperaExcecao("mais pontos que vértices", () -> GeradorCidadeSintetica.gerarCenario("x",
                GeradorCidadeSintetica.gerarGrafo(3, 3, 100, 1), 1, 9, 1));
        esperaExcecao("veículos <= 0", () -> GeradorCidadeSintetica.gerarCenario("x",
                GeradorCidadeSintetica.gerarGrafo(3, 3, 100, 1), 0, 3, 1));
    }

    private static void cenariosFixos() {
        verificar(CenariosValidacao.pequeno().getGrafo().totalVertices() == 25
                && CenariosValidacao.pequeno().getPontos().size() == 5
                && CenariosValidacao.pequeno().getVeiculos().size() == 1, "pequeno");
        verificar(CenariosValidacao.medio().getGrafo().totalVertices() == 100
                && CenariosValidacao.medio().getPontos().size() == 15
                && CenariosValidacao.medio().getVeiculos().size() == 2, "médio");
        verificar(CenariosValidacao.grande().getGrafo().totalVertices() == 225
                && CenariosValidacao.grande().getPontos().size() == 30
                && CenariosValidacao.grande().getVeiculos().size() == 3, "grande");
        verificar(CenariosValidacao.medio().getPontos().get(7).getVerticeId()
                == CenariosValidacao.medio().getPontos().get(7).getVerticeId(), "determinismo");
    }

    private static void vrpInvariantes() {
        for (Cenario c : new Cenario[]{CenariosValidacao.pequeno(), CenariosValidacao.medio(), CenariosValidacao.grande()}) {
            ServicoDistancias s = new ServicoDistancias(c.getGrafo(), new Dijkstra());
            conferirResultado(c, new RoteadorVRP().gerarRotas(c, s), true);
        }
    }

    private static void vrpMelhorQueConvencional() {
        for (Cenario c : new Cenario[]{CenariosValidacao.medio(), CenariosValidacao.grande()}) {
            ServicoDistancias s1 = new ServicoDistancias(c.getGrafo(), new Dijkstra());
            ServicoDistancias s2 = new ServicoDistancias(c.getGrafo(), new Dijkstra());
            Metricas mv = Metricas.calcular(new RoteadorVRP().gerarRotas(c, s1), c);
            Metricas mc = Metricas.calcular(new EstrategiaConvencional().gerarRotas(c, s2), c);
            verificar(mv.getJanelasVioladas() == 0, "VRP violou janela em " + c.getNome());
            verificar(mv.getCustoTotal() < mc.getCustoTotal(),
                    "VRP devia custar menos em " + c.getNome() + " (" + mv.getCustoTotal() + " x " + mc.getCustoTotal() + ")");
        }
    }

    private static void vrpNaoAtendidos() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(4, 4, 100, 1);
        Cenario c = new Cenario("t", 1, g);
        c.getVeiculos().add(new Veiculo(1, "V", 100, 0, 500, 480, 1080));
        c.getPontos().add(new PontoAtendimento(1, "cabe", 5, TipoPonto.ENTREGA, 60, 480, 1080, 1, 5));
        c.getPontos().add(new PontoAtendimento(2, "grande demais", 10, TipoPonto.ENTREGA, 500, 480, 1080, 1, 5));
        c.getPontos().add(new PontoAtendimento(3, "janela passada", 15, TipoPonto.ENTREGA, 10, 100, 200, 1, 5));
        for (EstrategiaRoteamento e : new EstrategiaRoteamento[]{new RoteadorVRP(), new EstrategiaConvencional()}) {
            ResultadoRoteamento r = e.gerarRotas(c, new ServicoDistancias(g, new Dijkstra()));
            verificar(r.getNaoAtendidos().contains(c.getPontos().get(1)), e.getNome() + ": ponto de 500 kg devia ficar de fora");
        }
        ResultadoRoteamento r = new RoteadorVRP().gerarRotas(c, new ServicoDistancias(g, new Dijkstra()));
        verificar(r.getNaoAtendidos().contains(c.getPontos().get(2)), "VRP: janela já encerrada devia ficar de fora");
        verificar(r.getRotas().size() == 1 && r.getRotas().get(0).getParadas().size() == 1, "VRP devia atender só o ponto que cabe");
    }

    private static void vrpPrioridade() {
        // linha reta: depósito 0 e dois pontos A (vértice 2, perto, prioridade 1) e B (vértice 3, mais longe, prioridade 3)
        Grafo g = new Grafo();
        for (int i = 0; i < 4; i++) {
            g.adicionarVertice(i * 100, 0);
        }
        g.adicionarRuaMaoDupla(0, 1, 100);
        g.adicionarRuaMaoDupla(1, 2, 100);
        g.adicionarRuaMaoDupla(2, 3, 100);
        Cenario c = new Cenario("t", 1, g);
        c.getVeiculos().add(new Veiculo(1, "V", 1000, 0, 100, 0, 1440));
        PontoAtendimento perto = new PontoAtendimento(1, "perto", 2, TipoPonto.ENTREGA, 10, 0, 1440, 1, 1);
        PontoAtendimento longe = new PontoAtendimento(2, "longe-prioritario", 3, TipoPonto.ENTREGA, 10, 0, 1440, 3, 1);
        c.getPontos().add(perto);
        c.getPontos().add(longe);
        ResultadoRoteamento r = new RoteadorVRP().gerarRotas(c, new ServicoDistancias(g, new Dijkstra()));
        verificar(r.getRotas().get(0).getParadas().get(0) == longe,
                "300/3=100 < 200/1: o ponto prioritário (3) devia ser visitado primeiro");
    }

    // ================= PARTE 5 =================

    private static void fachadaBasica() {
        SistemaRotas sistema = new SistemaRotas();
        sistema.carregarCenario(CenariosValidacao.pequeno());
        ResultadoRoteamento vrp = sistema.otimizar();
        ResultadoRoteamento base = sistema.gerarBaseline();
        verificar(!vrp.getRotas().isEmpty() && !base.getRotas().isEmpty(), "sem rotas");
        verificar(sistema.getUltimoResultado() == vrp && sistema.getUltimoBaseline() == base, "fachada não guardou os resultados");
        Metricas m = sistema.getMetricas(vrp);
        verificar(m.getCustoTotal() > 0 && m.getVeiculosUsados() > 0, "métricas vazias");
        // cadastro pela fachada entra no cenário e na otimização
        int antes = sistema.getCenario().getPontos().size();
        sistema.cadastrarPonto(new PontoAtendimento(99, "novo", sistema.getCenario().getGrafo().totalVertices() - 1, TipoPonto.COLETA, 5, 480, 1080, 2, 3));
        verificar(sistema.getCenario().getPontos().size() == antes + 1, "cadastrarPonto");
        verificar(todosOsPontos(sistema.otimizar()) == antes + 1 - sistema.getUltimoResultado().getNaoAtendidos().size(),
                "o ponto novo devia entrar na otimização");
    }

    private static void fachadaBloqueio() {
        SistemaRotas sistema = new SistemaRotas();
        sistema.carregarCenario(CenariosValidacao.medio());
        ResultadoRoteamento antes = sistema.otimizar();
        List<Integer> caminho = antes.getRotas().get(0).getCaminhoVertices();
        int o = caminho.get(2), d = caminho.get(3);   // uma rua realmente usada pela 1ª rota
        ResultadoRoteamento depois = sistema.bloquearVia(o, d);
        for (Rota rota : depois.getRotas()) {
            List<Integer> cam = rota.getCaminhoVertices();
            for (int i = 0; i + 1 < cam.size(); i++) {
                verificar(!(cam.get(i) == o && cam.get(i + 1) == d), "rota ainda passa pela via bloqueada");
            }
        }
        conferirResultado(sistema.getCenario(), depois, true);
        ResultadoRoteamento volta = sistema.desbloquearVia(o, d);
        conferirResultado(sistema.getCenario(), volta, true);
        ResultadoRoteamento lento = sistema.alterarFatorVia(o, d, 5);
        verificar(sistema.getCenario().getGrafo().getAresta(o, d).getFator() == 5, "fator não aplicado");
        conferirResultado(sistema.getCenario(), lento, true);
        verificar(sistema.getDistancias().getArvoresRecalculadas() > 0, "o serviço devia ter recalculado alguma árvore");
    }

    private static void fachadaRemoverELimpar() {
        SistemaRotas sistema = new SistemaRotas();
        sistema.carregarCenario(CenariosValidacao.medio());
        sistema.otimizar();
        sistema.gerarBaseline();
        int pontos = sistema.getCenario().getPontos().size();
        sistema.removerPonto(1);
        verificar(sistema.getCenario().getPontos().size() == pontos - 1, "removerPonto");
        verificar(sistema.getUltimoResultado() == null && sistema.getUltimoBaseline() == null,
                "resultados antigos devem ser descartados");
        sistema.removerVeiculo(2);
        verificar(sistema.getCenario().getVeiculos().size() == 1, "removerVeiculo");
        sistema.limparPontos();
        sistema.limparVeiculos();
        verificar(sistema.getCenario().getPontos().isEmpty() && sistema.getCenario().getVeiculos().isEmpty(), "limpar");
        // recomeça do zero: 1 veículo e 3 pontos escolhidos pelo usuário
        sistema.cadastrarVeiculo(new Veiculo(1, "Meu veículo", 100, 0, 500, 0, 1440));
        sistema.cadastrarPonto(new PontoAtendimento(1, "A", 12, TipoPonto.ENTREGA, 20, 0, 1440, 1, 0));
        sistema.cadastrarPonto(new PontoAtendimento(2, "B", 45, TipoPonto.ENTREGA, 30, 0, 1440, 2, 0));
        sistema.cadastrarPonto(new PontoAtendimento(3, "C", 78, TipoPonto.COLETA, 10, 0, 1440, 3, 0));
        ResultadoRoteamento r = sistema.otimizar();
        verificar(r.getRotas().size() == 1 && r.getRotas().get(0).getParadas().size() == 3, "devia atender os 3 pontos");
        conferirResultado(sistema.getCenario(), r, true);
        ResultadoRoteamento b = sistema.gerarBaseline();
        conferirResultado(sistema.getCenario(), b, false);
    }

    private static void fachadaSemCenario() {
        esperaExcecao("otimizar sem cenário", () -> new SistemaRotas().otimizar());
    }

    // ================= verificações compartilhadas =================

    /** Confere as regras que TODA saída de estratégia deve cumprir. */
    private static void conferirResultado(Cenario c, ResultadoRoteamento r, boolean respeitaJanelasETurno) {
        Grafo g = c.getGrafo();
        Set<Integer> vistos = new HashSet<>();
        for (Rota rota : r.getRotas()) {
            Veiculo v = rota.getVeiculo();
            verificar(!rota.estaVazia(), "rota vazia no resultado");
            verificar(rota.getParadas().size() == rota.getHorariosChegada().size(), "paradas x horários");
            verificar(rota.getCargaTotal() <= v.getCapacidade() + 1e-9, "capacidade estourada: " + v.getNome());
            List<Integer> cam = rota.getCaminhoVertices();
            verificar(cam.get(0) == v.getVerticeDeposito() && cam.get(cam.size() - 1) == v.getVerticeDeposito(),
                    "caminho deve começar e terminar no depósito");
            double soma = 0;
            for (int i = 0; i + 1 < cam.size(); i++) {
                Aresta a = g.getAresta(cam.get(i), cam.get(i + 1));
                verificar(a != null && !a.isBloqueada(), "caminho usa rua inexistente/bloqueada");
                soma += a.getCusto();
            }
            verificar(igual(soma, rota.getCustoTotal()), "custoTotal da rota != soma das ruas do caminho");
            double ultimo = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < rota.getParadas().size(); i++) {
                PontoAtendimento p = rota.getParadas().get(i);
                verificar(vistos.add(p.getId()), "ponto repetido: " + p);
                verificar(cam.contains(p.getVerticeId()), "caminho não passa pelo ponto " + p);
                double h = rota.getHorariosChegada().get(i);
                verificar(h >= ultimo, "horários fora de ordem");
                ultimo = h;
                if (respeitaJanelasETurno) {
                    verificar(h <= p.getJanelaFim() + 1e-6, "janela violada em " + p);
                }
            }
            if (respeitaJanelasETurno) {
                int n = rota.getParadas().size();
                PontoAtendimento fim = rota.getParadas().get(n - 1);
                double saida = Math.max(rota.getHorariosChegada().get(n - 1), fim.getJanelaInicio()) + fim.getTempoServico();
                double volta = v.tempoParaPercorrer(g.totalVertices() > 0 ? custoUltimoTrecho(g, cam, fim) : 0);
                verificar(saida + volta <= v.getFimTurno() + 1e-6, "voltou ao depósito depois do fim do turno");
            }
        }
        for (PontoAtendimento p : r.getNaoAtendidos()) {
            verificar(vistos.add(p.getId()), "ponto atendido e também não atendido: " + p);
        }
        verificar(vistos.size() == c.getPontos().size(), "algum ponto sumiu: " + vistos.size() + " de " + c.getPontos().size());
    }

    /** Custo da volta ao depósito: soma das ruas depois da última aparição do vértice do último ponto. */
    private static double custoUltimoTrecho(Grafo g, List<Integer> cam, PontoAtendimento ultimoPonto) {
        int idx = cam.lastIndexOf(ultimoPonto.getVerticeId());
        double soma = 0;
        for (int i = idx; i + 1 < cam.size(); i++) {
            soma += g.getAresta(cam.get(i), cam.get(i + 1)).getCusto();
        }
        return soma;
    }

    private static int todosOsPontos(ResultadoRoteamento r) {
        int n = 0;
        for (Rota rota : r.getRotas()) {
            n += rota.getParadas().size();
        }
        return n;
    }

    private static void alterarAleatoriamente(Grafo g, Random r, int quantidade) {
        List<Aresta> todas = new ArrayList<>(g.getArestas());
        for (int i = 0; i < quantidade; i++) {
            Aresta a = todas.get(r.nextInt(todas.size()));
            double sorteio = r.nextDouble();
            if (sorteio < 0.6) {
                g.alterarFator(a.getOrigem(), a.getDestino(), 1 + 3 * r.nextDouble());
            } else if (sorteio < 0.9) {
                g.bloquear(a.getOrigem(), a.getDestino());
            } else {
                g.desbloquear(a.getOrigem(), a.getDestino());
            }
        }
    }

    private static double somaCaminho(Grafo g, List<Integer> caminho) {
        double soma = 0;
        for (int i = 0; i + 1 < caminho.size(); i++) {
            soma += g.getAresta(caminho.get(i), caminho.get(i + 1)).getCusto();
        }
        return soma;
    }

    private static double[][] floyd(Grafo g) {
        int n = g.totalVertices();
        double[][] d = new double[n][n];
        for (double[] linha : d) {
            java.util.Arrays.fill(linha, Double.POSITIVE_INFINITY);
        }
        for (int i = 0; i < n; i++) {
            d[i][i] = 0;
        }
        for (Aresta a : g.getArestas()) {
            d[a.getOrigem()][a.getDestino()] = Math.min(d[a.getOrigem()][a.getDestino()], a.getCusto());
        }
        for (int k = 0; k < n; k++) {
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    if (d[i][k] + d[k][j] < d[i][j]) {
                        d[i][j] = d[i][k] + d[k][j];
                    }
                }
            }
        }
        return d;
    }

    // ================= utilitários (mesmo estilo do TesteParte1e2) =================

    private static void executar(String nome, Runnable teste) {
        try {
            teste.run();
            System.out.println("[OK]       " + nome);
            ok++;
        } catch (UnsupportedOperationException e) {
            System.out.println("[PENDENTE] " + nome + "  (falta: " + e.getMessage() + ")");
        } catch (Throwable e) {
            System.out.println("[FALHOU]   " + nome + "  -> " + e);
            falhou++;
        }
    }

    private static void verificar(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new IllegalStateException(mensagem);
        }
    }

    private static void esperaExcecao(String situacao, Runnable acao) {
        try {
            acao.run();
        } catch (IllegalArgumentException | IllegalStateException esperada) {
            return;
        }
        throw new IllegalStateException("devia lançar exceção: " + situacao);
    }

    private static boolean igual(double a, double b) {
        if (Double.isInfinite(a) || Double.isInfinite(b)) {
            return a == b;
        }
        return Math.abs(a - b) < 1e-6;
    }
}
