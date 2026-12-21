package rotas.dados;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import rotas.estruturas.Grafo;
import rotas.modelo.Aresta;
import rotas.modelo.Cenario;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.TipoPonto;
import rotas.modelo.Veiculo;

/**
 * Gera cidades sintéticas em grade, de forma REPRODUTÍVEL (mesma seed = mesma cidade).
 * Responsáveis: Integrante 1 (T12 - grafo) | Integrante 3 (T32 - pontos e veículos)
 */
public class GeradorCidadeSintetica {

    // Padrões dos cenários gerados (unidades do contrato: min desde 00h00, m/min, vértice do depósito)
    private static final int DEPOSITO = 0;
    private static final double VELOCIDADE = 500;      // 30 km/h
    private static final double INICIO_TURNO = 480;    // 8h00
    private static final double FIM_TURNO = 1080;      // 18h00

    /**
     * Grade linhas x colunas, vértices espaçados 'espacamento' metros. O id do vértice é linha * colunas + coluna.
     * Metade das ruas (em média) vira mão única, com sentido sorteado; fatores entre 1 e 2.
     * GARANTIA: dá para ir de qualquer vértice a qualquer outro (se preciso, ruas de mão única viram mão dupla). T12
     */
    public static Grafo gerarGrafo(int linhas, int colunas, double espacamento, long seed) {
        if (linhas <= 0 || colunas <= 0) {
            throw new IllegalArgumentException("Linhas e colunas devem ser positivas.");
        }
        if (!Double.isFinite(espacamento) || espacamento <= 0) {
            throw new IllegalArgumentException("O espaçamento deve ser positivo.");
        }
        Grafo grafo = new Grafo();
        Random random = new Random(seed);

        for (int i = 0; i < linhas; i++) {
            for (int j = 0; j < colunas; j++) {
                grafo.adicionarVertice(j * espacamento, i * espacamento);
            }
        }
        for (int i = 0; i < linhas; i++) {
            for (int j = 0; j < colunas; j++) {
                int atual = i * colunas + j;
                if (j + 1 < colunas) {
                    criarRua(grafo, atual, atual + 1, espacamento, random);
                }
                if (i + 1 < linhas) {
                    criarRua(grafo, atual, atual + colunas, espacamento, random);
                }
            }
        }
        garantirAlcance(grafo);
        return grafo;
    }

    /** Monta o cenário: grafo + 1 depósito + veículos + pontos com demanda/janela/prioridade aleatórias. T32 (Parte 4) */
    public static Cenario gerarCenario(String nome, Grafo grafo, int qtdVeiculos, int qtdPontos, long seed) {
        if (grafo == null || grafo.totalVertices() < 2) {
            throw new IllegalArgumentException("O grafo precisa ter pelo menos 2 vértices.");
        }
        if (qtdVeiculos <= 0 || qtdPontos <= 0) {
            throw new IllegalArgumentException("Quantidade de veículos e de pontos deve ser positiva.");
        }
        if (qtdPontos > grafo.totalVertices() - 1) {
            throw new IllegalArgumentException("Há mais pontos do que vértices livres (o vértice 0 é o depósito).");
        }
        Random random = new Random(seed);
        Cenario cenario = new Cenario(nome, seed, grafo);

        // pontos em vértices distintos, nunca no depósito (vértice 0)
        List<Integer> livres = new ArrayList<>();
        for (int v = 1; v < grafo.totalVertices(); v++) {
            livres.add(v);
        }
        java.util.Collections.shuffle(livres, random);

        double demandaTotal = 0;
        double maiorDemanda = 0;
        for (int i = 0; i < qtdPontos; i++) {
            double demanda = 10 + 5 * random.nextInt(11);               // 10 a 60 kg
            double tempoServico = 5 + random.nextInt(6);                // 5 a 10 min
            double janelaInicio = INICIO_TURNO;
            double janelaFim = FIM_TURNO;
            if (random.nextDouble() < 0.4) {                            // 40% têm janela estreita
                janelaInicio = INICIO_TURNO + 30 * random.nextInt(15);  // 8h00 a 15h00
                janelaFim = Math.min(FIM_TURNO, janelaInicio + 120 + 30 * random.nextInt(5));
            }
            double sorteio = random.nextDouble();
            int prioridade = sorteio < 0.15 ? 3 : (sorteio < 0.40 ? 2 : 1);
            TipoPonto tipo = random.nextBoolean() ? TipoPonto.COLETA : TipoPonto.ENTREGA;
            cenario.getPontos().add(new PontoAtendimento(i + 1, "Ponto " + (i + 1), livres.get(i), tipo,
                    demanda, janelaInicio, janelaFim, prioridade, tempoServico));
            demandaTotal += demanda;
            maiorDemanda = Math.max(maiorDemanda, demanda);
        }

        // frota: capacidade total ~25% acima da demanda total, e nunca menor que o maior pedido
        double capacidade = Math.max(maiorDemanda, Math.ceil(demandaTotal * 1.25 / qtdVeiculos / 10.0) * 10.0);
        for (int i = 0; i < qtdVeiculos; i++) {
            cenario.getVeiculos().add(new Veiculo(i + 1, "Veículo " + (i + 1), capacidade, DEPOSITO,
                    VELOCIDADE, INICIO_TURNO, FIM_TURNO));
        }
        return cenario;
    }

    private static void criarRua(Grafo grafo, int a, int b, double espacamento, Random random) {
        boolean maoDupla = random.nextBoolean();
        boolean sentidoDireto = random.nextBoolean();   // só vale para mão única
        double fator = 1 + random.nextDouble();
        if (maoDupla) {
            grafo.adicionarRuaMaoDupla(a, b, espacamento);
            grafo.alterarFator(a, b, fator);
            grafo.alterarFator(b, a, fator);
        } else {
            int origem = sentidoDireto ? a : b;
            int destino = sentidoDireto ? b : a;
            grafo.adicionarAresta(origem, destino, espacamento);
            grafo.alterarFator(origem, destino, fator);
        }
    }

    /**
     * Garante que todo vértice alcança o vértice 0 e é alcançado por ele (logo, todos alcançam todos).
     * Enquanto houver vértice "ruim", as ruas de mão única que encostam nele viram mão dupla.
     * Termina sempre: a grade é conexa, então sempre existe uma rua de mão única encostando num vértice ruim.
     */
    static void garantirAlcance(Grafo grafo) {
        int n = grafo.totalVertices();
        while (true) {
            boolean[] ida = alcancados(grafo, n, false);
            boolean[] volta = alcancados(grafo, n, true);
            List<Aresta> aConverter = new ArrayList<>();
            boolean tudoBom = true;
            for (int v = 0; v < n; v++) {
                if (!ida[v] || !volta[v]) {
                    tudoBom = false;
                }
            }
            if (tudoBom) {
                return;
            }
            for (Aresta e : grafo.getArestas()) {
                boolean maoUnica = grafo.getAresta(e.getDestino(), e.getOrigem()) == null;
                boolean tocaVerticeRuim = !(ida[e.getOrigem()] && volta[e.getOrigem()])
                        || !(ida[e.getDestino()] && volta[e.getDestino()]);
                if (maoUnica && tocaVerticeRuim) {
                    aConverter.add(e);
                }
            }
            for (Aresta e : aConverter) {
                grafo.adicionarAresta(e.getDestino(), e.getOrigem(), e.getDistancia());
                grafo.alterarFator(e.getDestino(), e.getOrigem(), e.getFator());
            }
        }
    }

    /** Busca em largura a partir do vértice 0, no grafo normal (reverso = false) ou com as ruas invertidas. */
    private static boolean[] alcancados(Grafo grafo, int n, boolean reverso) {
        List<List<Integer>> vizinhos = new ArrayList<>();
        for (int v = 0; v < n; v++) {
            vizinhos.add(new ArrayList<>());
        }
        for (Aresta e : grafo.getArestas()) {
            if (reverso) {
                vizinhos.get(e.getDestino()).add(e.getOrigem());
            } else {
                vizinhos.get(e.getOrigem()).add(e.getDestino());
            }
        }
        boolean[] visto = new boolean[n];
        ArrayList<Integer> fila = new ArrayList<>();
        fila.add(0);
        visto[0] = true;
        for (int k = 0; k < fila.size(); k++) {
            for (int w : vizinhos.get(fila.get(k))) {
                if (!visto[w]) {
                    visto[w] = true;
                    fila.add(w);
                }
            }
        }
        return visto;
    }
}
