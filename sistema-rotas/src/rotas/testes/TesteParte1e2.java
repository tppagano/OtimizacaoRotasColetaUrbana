package rotas.testes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import rotas.algoritmos.ArvoreCaminhos;
import rotas.algoritmos.Dijkstra;
import rotas.algoritmos.ResultadoCaminho;
import rotas.dados.GeradorCidadeSintetica;
import rotas.estruturas.Grafo;
import rotas.estruturas.MinHeap;
import rotas.estruturas.OuvinteGrafo;
import rotas.modelo.Aresta;
import rotas.roteamento.ServicoDistancias;

/**
 * Testes das Partes 1 e 2 (Grafo, MinHeap, gerador de cidade, Dijkstra, ServicoDistancias).
 * Rodar: botão direito no arquivo -> Run File (Shift+F6). Cada linha mostra [OK] ou [FALHOU].
 */
public class TesteParte1e2 {

    static int ok = 0, falhou = 0;

    public static void main(String[] args) {
        System.out.println("===== PARTE 1: Grafo =====");
        executar("vértices recebem ids 0,1,2 em ordem", TesteParte1e2::idsEmOrdem);
        executar("getVizinhos devolve as arestas de SAÍDA (com custo)", TesteParte1e2::vizinhosSaida);
        executar("rua de mão dupla cria duas arestas; mão única cria uma", TesteParte1e2::maoDupla);
        executar("aresta repetida e vértice inexistente lançam exceção", TesteParte1e2::excecoes);
        executar("fator<1, bonificação<0 e distância<=0 são recusados", TesteParte1e2::validacoes);
        executar("custo = distância x fator - bonificação; bloqueada = infinito", TesteParte1e2::formulaCusto);
        executar("ouvinte é avisado com custo antigo e novo (inclusive infinito)", TesteParte1e2::ouvinte);
        System.out.println("===== PARTE 1: MinHeap =====");
        executar("1000 números aleatórios saem em ordem crescente", TesteParte1e2::heapOrdem);
        executar("heap vazia lança exceção; prioridade NaN/infinita é recusada", TesteParte1e2::heapErros);
        System.out.println("===== PARTE 1: Gerador de cidade =====");
        executar("mesma seed gera a mesma cidade", TesteParte1e2::geradorReproduzivel);
        executar("todo vértice alcança todos os outros (várias seeds e tamanhos)", TesteParte1e2::geradorAlcance);
        executar("argumentos inválidos lançam exceção", TesteParte1e2::geradorInvalido);
        System.out.println("===== PARTE 2: Dijkstra =====");
        executar("Dijkstra = Floyd-Warshall em todos os pares (cidade com ruas alteradas/bloqueadas)", TesteParte1e2::dijkstraContraFloyd);
        executar("caminho devolvido é válido e a soma dos custos bate com o custo", TesteParte1e2::caminhoValido);
        executar("sem caminho: custo infinito e lista vazia; origem=destino: [origem], custo 0", TesteParte1e2::semCaminho);
        executar("custo negativo faz o Dijkstra lançar exceção", TesteParte1e2::dijkstraNegativo);
        System.out.println("===== PARTE 2: ServicoDistancias (cache + invalidação seletiva) =====");
        executar("custo/caminho do serviço batem com o Dijkstra direto", TesteParte1e2::servicoBate);
        executar("300 alterações aleatórias: seletivo = cálculo do zero", TesteParte1e2::seletivoIgualCompleto);
        executar("bloquear uma rua da árvore recalcula; rua fora da árvore NÃO recalcula", TesteParte1e2::seletivoPoupa);
        executar("recalcularTudo recalcula todas as árvores do cache", TesteParte1e2::recalcularTudo);

        System.out.println();
        System.out.println("TOTAL: " + ok + " ok, " + falhou + " falharam");
    }

    // ================= PARTE 1: Grafo =================

    private static void idsEmOrdem() {
        Grafo g = new Grafo();
        verificar(g.adicionarVertice(0, 0) == 0, "primeiro id deve ser 0");
        verificar(g.adicionarVertice(10, 0) == 1, "segundo id deve ser 1");
        verificar(g.adicionarVertice(20, 5) == 2, "terceiro id deve ser 2");
        verificar(g.totalVertices() == 3, "totalVertices");
        for (int i = 0; i < 3; i++) {
            verificar(g.getVertices().get(i).getId() == i, "getVertices fora de ordem na posição " + i);
            verificar(g.getVertice(i).getId() == i, "getVertice(" + i + ")");
        }
    }

    private static void vizinhosSaida() {
        Grafo g = grafoPequeno();   // 0->1 (10), 1->2 (10), 2->1 (10), 2->3 (5)
        verificar(g.getVizinhos(0).size() == 1 && g.getVizinhos(0).get(0).getDestino() == 1, "vizinhos de 0");
        verificar(g.getVizinhos(2).size() == 2, "vértice 2 tem 2 ruas de saída");
        verificar(g.getVizinhos(3).isEmpty(), "vértice 3 não tem saída");
        verificar(igual(g.getVizinhos(2).get(1).getCusto(), 5), "custo da rua 2->3 deve ser 5");
        verificar(g.totalArestas() == 4, "totalArestas deve ser 4, veio " + g.totalArestas());
    }

    private static void maoDupla() {
        Grafo g = new Grafo();
        g.adicionarVertice(0, 0);
        g.adicionarVertice(1, 0);
        g.adicionarVertice(2, 0);
        g.adicionarRuaMaoDupla(0, 1, 7);
        g.adicionarAresta(1, 2, 3);
        verificar(g.getAresta(0, 1) != null && g.getAresta(1, 0) != null, "mão dupla deve criar ida e volta");
        verificar(g.getAresta(1, 2) != null && g.getAresta(2, 1) == null, "mão única só tem ida");
        verificar(g.totalArestas() == 3, "totalArestas deve ser 3");
        verificar(g.getArestas().size() == 3, "getArestas deve ter 3");
    }

    private static void excecoes() {
        Grafo g = grafoPequeno();
        esperaExcecao("aresta repetida", () -> g.adicionarAresta(0, 1, 5));
        esperaExcecao("mão dupla sobre aresta existente", () -> g.adicionarRuaMaoDupla(1, 2, 5));
        esperaExcecao("mão dupla com vértices iguais", () -> g.adicionarRuaMaoDupla(1, 1, 5));
        esperaExcecao("vértice inexistente na aresta", () -> g.adicionarAresta(0, 9, 5));
        esperaExcecao("getVizinhos de vértice inexistente", () -> g.getVizinhos(9));
        esperaExcecao("alterar aresta que não existe", () -> g.alterarFator(0, 3, 2));
        esperaExcecao("ouvinte nulo", () -> g.adicionarOuvinte(null));
        verificar(g.getAresta(0, 3) == null, "getAresta de par sem rua deve ser null");
    }

    private static void validacoes() {
        Grafo g = grafoPequeno();
        esperaExcecao("fator 0.5", () -> g.alterarFator(0, 1, 0.5));
        esperaExcecao("fator NaN", () -> g.alterarFator(0, 1, Double.NaN));
        esperaExcecao("bonificação negativa", () -> g.alterarBonificacao(0, 1, -1));
        esperaExcecao("distância zero", () -> g.adicionarAresta(3, 0, 0));
        esperaExcecao("distância negativa", () -> g.adicionarAresta(3, 0, -4));
        esperaExcecao("distância infinita", () -> g.adicionarAresta(3, 0, Double.POSITIVE_INFINITY));
        verificar(g.getAresta(3, 0) == null, "aresta inválida não pode ter sido criada");
        verificar(igual(g.getAresta(0, 1).getFator(), 1.0), "um fator inválido não pode alterar a aresta");
    }

    private static void formulaCusto() {
        Grafo g = grafoPequeno();
        Aresta a = g.getAresta(0, 1);   // distância 10
        g.alterarFator(0, 1, 2);
        verificar(igual(a.getCusto(), 20), "10 x 2 = 20, veio " + a.getCusto());
        g.alterarBonificacao(0, 1, 5);
        verificar(igual(a.getCusto(), 15), "10 x 2 - 5 = 15, veio " + a.getCusto());
        g.alterarBonificacao(0, 1, 25);
        verificar(igual(a.getCusto(), -5), "10 x 2 - 25 = -5, veio " + a.getCusto());
        g.bloquear(0, 1);
        verificar(Double.isInfinite(a.getCusto()) && a.isBloqueada(), "bloqueada deve custar infinito");
        g.desbloquear(0, 1);
        verificar(igual(a.getCusto(), -5), "ao desbloquear volta ao custo anterior");
    }

    private static void ouvinte() {
        Grafo g = grafoPequeno();
        List<double[]> avisos = new ArrayList<>();
        g.adicionarOuvinte((aresta, antigo, novo) -> avisos.add(new double[]{antigo, novo}));
        g.alterarFator(0, 1, 3);   // 10 -> 30
        g.bloquear(0, 1);          // 30 -> infinito
        g.desbloquear(0, 1);       // infinito -> 30
        verificar(avisos.size() == 3, "esperava 3 avisos, vieram " + avisos.size());
        verificar(igual(avisos.get(0)[0], 10) && igual(avisos.get(0)[1], 30), "aviso 1 deveria ser 10 -> 30");
        verificar(igual(avisos.get(1)[0], 30) && Double.isInfinite(avisos.get(1)[1]), "aviso 2 deveria ser 30 -> infinito");
        verificar(Double.isInfinite(avisos.get(2)[0]) && igual(avisos.get(2)[1], 30), "aviso 3 deveria ser infinito -> 30");
        OuvinteGrafo repetido = (aresta, antigo, novo) -> avisos.add(new double[]{});
        g.adicionarOuvinte(repetido);
        g.adicionarOuvinte(repetido);
        g.alterarFator(1, 2, 2);
        verificar(avisos.size() == 5, "ouvinte repetido não pode ser avisado duas vezes (esperava 5 avisos, vieram " + avisos.size() + ")");
    }

    // ================= PARTE 1: MinHeap =================

    private static void heapOrdem() {
        MinHeap<Integer> h = new MinHeap<>();
        Random r = new Random(1);
        for (int i = 0; i < 1000; i++) {
            h.inserir(i, r.nextDouble() * 1000 - 500);   // inclusive negativas
        }
        verificar(h.tamanho() == 1000, "tamanho 1000");
        double anterior = -Double.MAX_VALUE;
        for (int i = 0; i < 1000; i++) {
            double menor = h.verMin().getPrioridade();
            MinHeap.Entrada<Integer> e = h.extrairMin();
            verificar(e.getPrioridade() == menor, "verMin deve bater com extrairMin");
            verificar(e.getPrioridade() >= anterior, "fora de ordem na posição " + i);
            anterior = e.getPrioridade();
        }
        verificar(h.estaVazia(), "deve esvaziar");
    }

    private static void heapErros() {
        MinHeap<String> h = new MinHeap<>();
        esperaExcecao("extrairMin vazia", h::extrairMin);
        esperaExcecao("verMin vazia", h::verMin);
        esperaExcecao("prioridade NaN", () -> h.inserir("a", Double.NaN));
        esperaExcecao("prioridade infinita", () -> h.inserir("a", Double.POSITIVE_INFINITY));
        esperaExcecao("valor nulo", () -> h.inserir(null, 1));
        h.inserir("x", 2);
        h.inserir("y", 1);
        verificar(h.extrairMin().getValor().equals("y"), "deve sair o de menor prioridade");
    }

    // ================= PARTE 1: Gerador =================

    private static void geradorReproduzivel() {
        Grafo a = GeradorCidadeSintetica.gerarGrafo(8, 9, 100, 42);
        Grafo b = GeradorCidadeSintetica.gerarGrafo(8, 9, 100, 42);
        Grafo c = GeradorCidadeSintetica.gerarGrafo(8, 9, 100, 43);
        verificar(a.totalVertices() == 72, "8x9 = 72 vértices");
        verificar(mesmoGrafo(a, b), "mesma seed deve gerar a mesma cidade");
        verificar(!mesmoGrafo(a, c), "seeds diferentes deveriam gerar cidades diferentes");
        verificar(igual(a.getVertice(10).getX(), 100.0) && igual(a.getVertice(10).getY(), 100.0), "vértice 10 (linha 1, coluna 1) deve estar em (100,100)");
        for (Aresta e : a.getArestas()) {
            verificar(e.getFator() >= 1 && e.getFator() <= 2, "fator fora de 1..2: " + e.getFator());
        }
    }

    private static void geradorAlcance() {
        int[][] tamanhos = {{1, 1}, {1, 7}, {6, 1}, {2, 2}, {3, 5}, {10, 10}, {25, 25}};
        int verificados = 0;
        for (int[] t : tamanhos) {
            for (long seed = 0; seed < 40; seed++) {
                Grafo g = GeradorCidadeSintetica.gerarGrafo(t[0], t[1], 50, seed);
                int n = g.totalVertices();
                // todo vértice precisa alcançar todos: testa a partir de todos os vértices nas cidades pequenas, só de alguns nas grandes
                int passo = n > 120 ? 37 : 1;
                for (int origem = 0; origem < n; origem += passo) {
                    ArvoreCaminhos arv = new Dijkstra().calcularArvore(g, origem);
                    for (int d = 0; d < n; d++) {
                        verificar(!Double.isInfinite(arv.getDistancia(d)),
                                "cidade " + t[0] + "x" + t[1] + " seed " + seed + ": " + origem + " não alcança " + d);
                    }
                    verificados++;
                }
            }
        }
        System.out.println("    (" + verificados + " origens verificadas)");
    }

    private static void geradorInvalido() {
        esperaExcecao("linhas 0", () -> GeradorCidadeSintetica.gerarGrafo(0, 5, 10, 1));
        esperaExcecao("colunas negativas", () -> GeradorCidadeSintetica.gerarGrafo(5, -1, 10, 1));
        esperaExcecao("espaçamento 0", () -> GeradorCidadeSintetica.gerarGrafo(5, 5, 0, 1));
        esperaExcecao("espaçamento NaN", () -> GeradorCidadeSintetica.gerarGrafo(5, 5, Double.NaN, 1));
    }

    // ================= PARTE 2: Dijkstra =================

    private static void dijkstraContraFloyd() {
        for (long seed = 1; seed <= 25; seed++) {
            Grafo g = GeradorCidadeSintetica.gerarGrafo(7, 8, 100, seed);
            alterarAleatoriamente(g, new Random(seed), 40);
            int n = g.totalVertices();
            double[][] fw = floyd(g);
            Dijkstra dij = new Dijkstra();
            for (int o = 0; o < n; o++) {
                ArvoreCaminhos arv = dij.calcularArvore(g, o);
                for (int d = 0; d < n; d++) {
                    verificar(igual(arv.getDistancia(d), fw[o][d]),
                            "seed " + seed + " par " + o + "->" + d + ": Dijkstra=" + arv.getDistancia(d) + " Floyd=" + fw[o][d]);
                }
            }
            // versão "um para um" (para ao achar o destino) deve dar o mesmo custo
            Random r = new Random(seed);
            for (int k = 0; k < 30; k++) {
                int o = r.nextInt(n), d = r.nextInt(n);
                verificar(igual(dij.calcular(g, o, d).getCusto(), fw[o][d]), "calcular(" + o + "," + d + ") difere do Floyd");
            }
        }
    }

    private static void caminhoValido() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(9, 9, 100, 5);
        alterarAleatoriamente(g, new Random(5), 30);
        Dijkstra dij = new Dijkstra();
        Random r = new Random(9);
        for (int k = 0; k < 200; k++) {
            int o = r.nextInt(81), d = r.nextInt(81);
            ResultadoCaminho res = dij.calcular(g, o, d);
            verificar(res.isEncontrado(), "a cidade é totalmente alcançável, mas não achou " + o + "->" + d + " (verifique se há bloqueios demais)");
            List<Integer> c = res.getCaminho();
            verificar(c.get(0) == o && c.get(c.size() - 1) == d, "caminho deve começar em " + o + " e terminar em " + d);
            double soma = 0;
            for (int i = 0; i + 1 < c.size(); i++) {
                Aresta a = g.getAresta(c.get(i), c.get(i + 1));
                verificar(a != null && !a.isBloqueada(), "caminho usa rua inexistente ou bloqueada " + c.get(i) + "->" + c.get(i + 1));
                soma += a.getCusto();
            }
            verificar(igual(soma, res.getCusto()), "soma das ruas (" + soma + ") difere do custo (" + res.getCusto() + ")");
            verificar(res.getNosExpandidos() >= 1, "nosExpandidos deve ser >= 1");
        }
    }

    private static void semCaminho() {
        Grafo g = grafoPequeno();   // 3 não tem saída
        Dijkstra dij = new Dijkstra();
        ResultadoCaminho r = dij.calcular(g, 3, 0);
        verificar(!r.isEncontrado() && Double.isInfinite(r.getCusto()) && r.getCaminho().isEmpty(), "3->0 não tem caminho");
        ResultadoCaminho mesmo = dij.calcular(g, 1, 1);
        verificar(mesmo.getCaminho().equals(List.of(1)) && igual(mesmo.getCusto(), 0), "origem=destino deve dar [1] com custo 0");
        g.bloquear(0, 1);
        verificar(!dij.calcular(g, 0, 3).isEncontrado(), "com 0->1 bloqueada, 0 não chega em 3");
        g.desbloquear(0, 1);
        verificar(igual(dij.calcular(g, 0, 3).getCusto(), 25), "desbloqueada: 0->3 custa 25");
        esperaExcecao("origem inexistente", () -> dij.calcular(g, 9, 0));
        esperaExcecao("destino inexistente", () -> dij.calcular(g, 0, 9));
        esperaExcecao("grafo nulo", () -> dij.calcular(null, 0, 1));
    }

    private static void dijkstraNegativo() {
        Grafo g = grafoPequeno();
        g.alterarBonificacao(1, 2, 15);   // 10 - 15 = -5
        esperaExcecao("custo negativo", () -> new Dijkstra().calcular(g, 0, 3));
    }

    // ================= PARTE 2: ServicoDistancias =================

    private static void servicoBate() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(6, 6, 100, 3);
        ServicoDistancias s = new ServicoDistancias(g, new Dijkstra());
        Dijkstra dij = new Dijkstra();
        for (int o = 0; o < 36; o += 5) {
            for (int d = 0; d < 36; d++) {
                ResultadoCaminho ref = dij.calcular(g, o, d);
                verificar(igual(s.custo(o, d), ref.getCusto()), "custo " + o + "->" + d);
                verificar(s.caminho(o, d).equals(ref.getCaminho()) || igual(somaCaminho(g, s.caminho(o, d)), ref.getCusto()),
                        "caminho " + o + "->" + d + " inválido");
            }
        }
        s.prepararCache(Arrays.asList(1, 2, 3));
        verificar(s.getTamanhoCache() >= 3, "prepararCache deve guardar as árvores");
        verificar(s.getArvoresRecalculadas() == 0, "calcular pela primeira vez não conta como recálculo");
    }

    private static void seletivoIgualCompleto() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(12, 12, 100, 11);
        ServicoDistancias s = new ServicoDistancias(g, new Dijkstra());
        int n = g.totalVertices();
        Random r = new Random(77);
        List<Integer> interesse = new ArrayList<>();
        while (interesse.size() < 20) {
            int v = r.nextInt(n);
            if (!interesse.contains(v)) {
                interesse.add(v);
            }
        }
        s.prepararCache(interesse);
        List<Aresta> todas = new ArrayList<>(g.getArestas());
        Dijkstra dij = new Dijkstra();
        for (int passo = 0; passo < 300; passo++) {
            Aresta e = todas.get(r.nextInt(todas.size()));
            int o = e.getOrigem(), d = e.getDestino();
            int tipo = r.nextInt(4);
            if (tipo == 0) {
                g.bloquear(o, d);
            } else if (tipo == 1) {
                g.desbloquear(o, d);
            } else {
                g.alterarFator(o, d, 1 + r.nextDouble() * 3);
            }
            for (int origem : interesse) {
                ArvoreCaminhos zero = dij.calcularArvore(g, origem);
                for (int destino : interesse) {
                    verificar(igual(s.custo(origem, destino), zero.getDistancia(destino)),
                            "passo " + passo + ": cache diz " + s.custo(origem, destino) + " mas do zero dá "
                            + zero.getDistancia(destino) + " (" + origem + "->" + destino + ")");
                }
            }
        }
        int total = 300 * interesse.size();
        System.out.println("    árvores recalculadas: " + s.getArvoresRecalculadas() + " de " + total
                + " possíveis (recalcular tudo a cada mudança) = " + String.format("%.1f", 100.0 * s.getArvoresRecalculadas() / total) + "%");
        verificar(s.getArvoresRecalculadas() < total, "o seletivo deveria recalcular menos que o recálculo completo");
    }

    private static void seletivoPoupa() {
        // linha reta 0-1-2-3-4 de mão dupla, mais uma rua longa 3<->4 e uma "ilha" 5-6 ligada só ao 4
        Grafo g = new Grafo();
        for (int i = 0; i < 7; i++) {
            g.adicionarVertice(i * 10, 0);
        }
        for (int i = 0; i < 4; i++) {
            g.adicionarRuaMaoDupla(i, i + 1, 10);
        }
        g.adicionarRuaMaoDupla(4, 5, 10);
        g.adicionarRuaMaoDupla(5, 6, 10);
        g.adicionarRuaMaoDupla(0, 4, 100);   // atalho ruim, fora de qualquer árvore
        ServicoDistancias s = new ServicoDistancias(g, new Dijkstra());
        s.prepararCache(Arrays.asList(0, 6));

        g.alterarFator(0, 4, 2);   // encarece uma rua que NENHUMA árvore usa
        verificar(s.getArvoresRecalculadas() == 0, "rua fora das árvores não deve recalcular nada (recalculou " + s.getArvoresRecalculadas() + ")");

        // a rua 2->3 é usada só pela árvore de 0 (a árvore de 6 usa o sentido contrário, 3->2)
        g.bloquear(2, 3);
        verificar(s.getArvoresRecalculadas() == 1, "bloquear 2->3 deve recalcular SÓ a árvore de 0, recalculou " + s.getArvoresRecalculadas());
        // sem 2->3, o caminho de 0 até 6 passa pelo atalho 0->4 (custo 100 x 2 = 200) + 4->5->6 (20)
        verificar(igual(s.custo(0, 6), 220), "com 2->3 bloqueada, 0->6 deve custar 220, veio " + s.custo(0, 6));
        verificar(igual(s.custo(6, 0), 60), "a árvore de 6 não mudou: 6->0 continua custando 60, veio " + s.custo(6, 0));

        s.zerarEstatisticas();
        g.desbloquear(2, 3);       // a rua volta e melhora o caminho de 0, mas não o de 6
        verificar(s.getArvoresRecalculadas() == 1, "desbloquear 2->3 deve recalcular só a árvore de 0, recalculou " + s.getArvoresRecalculadas());
        verificar(igual(s.custo(0, 6), 60), "com a rua de volta, 0->6 custa 60, veio " + s.custo(0, 6));
    }

    private static void recalcularTudo() {
        Grafo g = GeradorCidadeSintetica.gerarGrafo(5, 5, 100, 8);
        ServicoDistancias s = new ServicoDistancias(g, new Dijkstra());
        s.prepararCache(Arrays.asList(0, 6, 12, 18, 24));
        s.recalcularTudo();
        verificar(s.getArvoresRecalculadas() == 5, "recalcularTudo deve recalcular as 5 árvores, recalculou " + s.getArvoresRecalculadas());
        verificar(s.getTempoRecalculoNs() > 0, "tempoRecalculoNs deve ser > 0");
        s.zerarEstatisticas();
        verificar(s.getArvoresRecalculadas() == 0 && s.getTempoRecalculoNs() == 0, "zerarEstatisticas");
        s.setAlgoritmo(new Dijkstra());
        verificar(s.getTamanhoCache() == 0, "trocar o algoritmo deve limpar o cache");
    }

    // ================= montagem de dados =================

    /** 4 vértices: 0->1 (10), 1->2 (10), 2->1 (10), 2->3 (5). */
    private static Grafo grafoPequeno() {
        Grafo g = new Grafo();
        for (int i = 0; i < 4; i++) {
            g.adicionarVertice(i * 100.0, 0);
        }
        g.adicionarAresta(0, 1, 10);
        g.adicionarAresta(1, 2, 10);
        g.adicionarAresta(2, 1, 10);
        g.adicionarAresta(2, 3, 5);
        return g;
    }

    /** Muda fator de várias ruas e bloqueia algumas (sem tornar a cidade inteira inalcançável). */
    private static void alterarAleatoriamente(Grafo g, Random r, int quantidade) {
        List<Aresta> todas = new ArrayList<>(g.getArestas());
        for (int i = 0; i < quantidade; i++) {
            Aresta e = todas.get(r.nextInt(todas.size()));
            if (r.nextInt(5) == 0) {
                g.bloquear(e.getOrigem(), e.getDestino());
            } else {
                g.alterarFator(e.getOrigem(), e.getDestino(), 1 + r.nextDouble() * 4);
            }
        }
    }

    private static double[][] floyd(Grafo g) {
        int n = g.totalVertices();
        double[][] d = new double[n][n];
        for (double[] linha : d) {
            Arrays.fill(linha, Double.POSITIVE_INFINITY);
        }
        for (int i = 0; i < n; i++) {
            d[i][i] = 0;
        }
        for (Aresta e : g.getArestas()) {
            d[e.getOrigem()][e.getDestino()] = Math.min(d[e.getOrigem()][e.getDestino()], e.getCusto());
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

    private static double somaCaminho(Grafo g, List<Integer> c) {
        double soma = 0;
        for (int i = 0; i + 1 < c.size(); i++) {
            soma += g.getAresta(c.get(i), c.get(i + 1)).getCusto();
        }
        return soma;
    }

    private static boolean mesmoGrafo(Grafo a, Grafo b) {
        if (a.totalVertices() != b.totalVertices() || a.totalArestas() != b.totalArestas()) {
            return false;
        }
        List<Aresta> ea = a.getArestas(), eb = b.getArestas();
        for (int i = 0; i < ea.size(); i++) {
            if (ea.get(i).getOrigem() != eb.get(i).getOrigem() || ea.get(i).getDestino() != eb.get(i).getDestino()
                    || !igual(ea.get(i).getCusto(), eb.get(i).getCusto())) {
                return false;
            }
        }
        return true;
    }

    // ================= utilitários =================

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
