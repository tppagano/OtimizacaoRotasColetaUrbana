package rotas.dados;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import rotas.estruturas.Grafo;
import rotas.modelo.Aresta;
import rotas.modelo.Cenario;

/**
 * Único mapa do sistema: o bairro Tabela, em Cruz das Almas (BA), com as ruas reais do OpenStreetMap
 * (arquivo mapa/tabela.osm). Os cenários são recortes dele: os N x N cruzamentos mais próximos do centro.
 * Parte das ruas vira mão única (sorteio com seed fixa, então o resultado é sempre o mesmo) e os pontos de
 * atendimento são sorteados nos cruzamentos.
 */
public class BairroTabela {

    private static final String ARQUIVO = "mapa" + File.separator + "tabela.osm";
    private static final double PROBABILIDADE_MAO_UNICA = 0.35;   // das ruas que são de mão dupla no OSM

    private static Grafo completo;   // lido uma vez; nunca alterado (cada cenário monta o seu próprio grafo)

    /** Cenário com lado x lado cruzamentos do bairro, depósito no cruzamento central (vértice 0). */
    public static Cenario cenario(String nome, int lado, int veiculos, int pontos, long seed) {
        Grafo grafo = recorte(lado * lado, seed);
        return GeradorCidadeSintetica.gerarCenario(nome, grafo, veiculos, pontos, seed);
    }

    private static synchronized Grafo completo() {
        if (completo == null) {
            try {
                completo = ImportadorOSM.importar(localizarArquivo());
            } catch (Exception e) {
                throw new IllegalStateException("Não consegui ler o mapa do bairro (" + ARQUIVO + "): " + e.getMessage(), e);
            }
        }
        return completo;
    }

    /** Procura mapa/tabela.osm na pasta de trabalho e subindo a partir de onde o programa está compilado. */
    private static File localizarArquivo() throws IOException {
        List<File> pontos = new ArrayList<>();
        pontos.add(new File("."));
        try {
            pontos.add(new File(BairroTabela.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        } catch (Exception ignorado) {
            // sem informação do local do código: fica só a pasta de trabalho
        }
        for (File inicio : pontos) {
            File pasta = inicio.getAbsoluteFile();
            for (int i = 0; i < 5 && pasta != null; i++, pasta = pasta.getParentFile()) {
                File candidato = new File(pasta, ARQUIVO);
                if (candidato.isFile()) {
                    return candidato;
                }
                candidato = new File(new File(pasta, "sistema-rotas"), ARQUIVO);
                if (candidato.isFile()) {
                    return candidato;
                }
            }
        }
        throw new IOException("arquivo " + ARQUIVO + " não encontrado (ele fica na pasta do projeto)");
    }

    /** Os 'k' cruzamentos mais próximos do centro (por distância pelas ruas), com mão única sorteada. */
    private static Grafo recorte(int k, long seed) {
        Grafo g = completo();
        int n = g.totalVertices();
        if (k > n) {
            throw new IllegalArgumentException("O bairro só tem " + n + " cruzamentos; pedidos: " + k);
        }
        // vizinhança sem considerar o sentido das ruas
        List<List<int[]>> viz = new ArrayList<>();
        List<List<Double>> dist = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            viz.add(new ArrayList<>());
            dist.add(new ArrayList<>());
        }
        for (Aresta e : g.getArestas()) {
            viz.get(e.getOrigem()).add(new int[]{e.getDestino()});
            dist.get(e.getOrigem()).add(e.getDistancia());
            viz.get(e.getDestino()).add(new int[]{e.getOrigem()});
            dist.get(e.getDestino()).add(e.getDistancia());
        }
        // Dijkstra a partir do vértice 0 (centro): os primeiros k vértices fechados formam um bloco conexo
        double[] d = new double[n];
        java.util.Arrays.fill(d, Double.MAX_VALUE);
        d[0] = 0;
        PriorityQueue<double[]> fila = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        fila.add(new double[]{0, 0});
        boolean[] fechado = new boolean[n];
        List<Integer> escolhidos = new ArrayList<>();
        while (!fila.isEmpty() && escolhidos.size() < k) {
            double[] topo = fila.poll();
            int v = (int) topo[1];
            if (fechado[v]) {
                continue;
            }
            fechado[v] = true;
            escolhidos.add(v);
            for (int i = 0; i < viz.get(v).size(); i++) {
                int w = viz.get(v).get(i)[0];
                double nd = d[v] + dist.get(v).get(i);
                if (!fechado[w] && nd < d[w]) {
                    d[w] = nd;
                    fila.add(new double[]{nd, w});
                }
            }
        }
        Map<Integer, Integer> novoId = new HashMap<>();
        Grafo r = new Grafo();
        for (int v : escolhidos) {
            novoId.put(v, r.adicionarVertice(g.getVertice(v).getX(), g.getVertice(v).getY()));
        }

        // ruas entre vértices escolhidos, uma vez por par (a < b), na ordem do grafo (determinístico)
        Map<Long, double[]> ruas = new LinkedHashMap<>();   // par -> {distancia, temIda, temVolta}
        for (Aresta e : g.getArestas()) {
            Integer a = novoId.get(e.getOrigem());
            Integer b = novoId.get(e.getDestino());
            if (a == null || b == null) {
                continue;
            }
            int menor = Math.min(a, b), maior = Math.max(a, b);
            double[] r2 = ruas.computeIfAbsent(((long) menor << 32) | maior, c -> new double[]{e.getDistancia(), 0, 0});
            r2[a < b ? 1 : 2] = 1;
        }
        Random random = new Random(seed);
        for (Map.Entry<Long, double[]> en : ruas.entrySet()) {
            int a = (int) (en.getKey() >> 32);
            int b = (int) (long) en.getKey();
            double dist2 = en.getValue()[0];
            boolean ida = en.getValue()[1] == 1, volta = en.getValue()[2] == 1;
            double fator = 1 + random.nextDouble();
            boolean sortearSentido = random.nextDouble() < PROBABILIDADE_MAO_UNICA;
            boolean sentidoDireto = random.nextBoolean();
            if (ida && volta && sortearSentido) {   // mão dupla no OSM que o sistema transforma em mão única
                ida = sentidoDireto;
                volta = !sentidoDireto;
            }
            if (ida) {
                r.adicionarAresta(a, b, dist2);
                r.alterarFator(a, b, fator);
            }
            if (volta) {
                r.adicionarAresta(b, a, dist2);
                r.alterarFator(b, a, fator);
            }
        }
        GeradorCidadeSintetica.garantirAlcance(r);   // mão única só onde ninguém fica ilhado
        return r;
    }
}
