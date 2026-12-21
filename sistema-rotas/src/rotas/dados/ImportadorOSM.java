package rotas.dados;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import rotas.estruturas.Grafo;

/**
 * Lê um arquivo .osm (exportado do openstreetmap.org) e monta o Grafo das ruas reais do trecho.
 * - vértices = cruzamentos e pontas de rua; arestas = trechos entre eles, com a distância real em metros;
 * - respeita mão única (oneway) e rotatórias; ignora calçadas, escadas, ciclovias e trilhas;
 * - mantém só a maior parte da cidade em que dá para ir de qualquer vértice a qualquer outro (fortemente conexa);
 * - o vértice 0 (depósito) é o cruzamento mais próximo do centro do mapa.
 */
public class ImportadorOSM {

    private static final Set<String> IGNORADAS = new HashSet<>(Arrays.asList(
            "footway", "path", "steps", "cycleway", "pedestrian", "track", "bridleway", "corridor",
            "construction", "proposed", "raceway", "bus_guideway", "elevator", "platform"));

    public static Grafo importar(File arquivo) throws IOException, XMLStreamException {
        Map<Long, double[]> nos = new HashMap<>();          // id -> {lat, lon}
        List<long[]> vias = new ArrayList<>();              // cada via: ids dos nós
        List<Integer> sentidos = new ArrayList<>();         // 0 = mão dupla, 1 = só no sentido do desenho, -1 = inverso

        XMLInputFactory fabrica = XMLInputFactory.newInstance();
        fabrica.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        fabrica.setProperty("javax.xml.stream.isSupportingExternalEntities", false);
        try (InputStream in = new FileInputStream(arquivo)) {
            XMLStreamReader r = fabrica.createXMLStreamReader(in);
            List<Long> refs = null;
            Map<String, String> tags = null;
            while (r.hasNext()) {
                int ev = r.next();
                if (ev == XMLStreamConstants.START_ELEMENT) {
                    String nome = r.getLocalName();
                    if (nome.equals("node")) {
                        nos.put(Long.parseLong(r.getAttributeValue(null, "id")),
                                new double[]{Double.parseDouble(r.getAttributeValue(null, "lat")),
                                    Double.parseDouble(r.getAttributeValue(null, "lon"))});
                    } else if (nome.equals("way")) {
                        refs = new ArrayList<>();
                        tags = new HashMap<>();
                    } else if (nome.equals("nd") && refs != null) {
                        refs.add(Long.parseLong(r.getAttributeValue(null, "ref")));
                    } else if (nome.equals("tag") && tags != null) {
                        tags.put(r.getAttributeValue(null, "k"), r.getAttributeValue(null, "v"));
                    }
                } else if (ev == XMLStreamConstants.END_ELEMENT && r.getLocalName().equals("way") && refs != null) {
                    String hw = tags.get("highway");
                    if (hw != null && !IGNORADAS.contains(hw) && refs.size() >= 2) {
                        long[] ids = new long[refs.size()];
                        for (int i = 0; i < ids.length; i++) {
                            ids[i] = refs.get(i);
                        }
                        vias.add(ids);
                        sentidos.add(sentido(tags));
                    }
                    refs = null;
                    tags = null;
                }
            }
            r.close();
        }
        if (vias.isEmpty()) {
            throw new IOException("Nenhuma rua encontrada no arquivo. Exporte uma área com ruas (tag highway).");
        }

        // nós que viram vértices: pontas de via ou usados em 2+ vias (cruzamentos)
        Map<Long, Integer> uso = new HashMap<>();
        for (long[] v : vias) {
            for (long id : v) {
                uso.merge(id, 1, Integer::sum);
            }
        }
        Map<Long, Integer> indice = new HashMap<>();
        List<Long> ordem = new ArrayList<>();
        for (long[] v : vias) {
            for (int i = 0; i < v.length; i++) {
                boolean importante = i == 0 || i == v.length - 1 || uso.get(v[i]) >= 2;
                if (importante && nos.containsKey(v[i]) && !indice.containsKey(v[i])) {
                    indice.put(v[i], ordem.size());
                    ordem.add(v[i]);
                }
            }
        }

        // trechos entre vértices consecutivos de cada via; distância = soma dos segmentos reais
        double lat0 = 0, lon0 = 0;
        for (long id : ordem) {
            lat0 += nos.get(id)[0];
            lon0 += nos.get(id)[1];
        }
        lat0 /= ordem.size();
        lon0 /= ordem.size();
        double mPorGrauLat = 110540.0;
        double mPorGrauLon = 111320.0 * Math.cos(Math.toRadians(lat0));

        Map<Long, Double> arestas = new HashMap<>();   // chave origem*2^32+destino -> menor distância
        for (int k = 0; k < vias.size(); k++) {
            long[] v = vias.get(k);
            int sentido = sentidos.get(k);
            int ultimo = -1;
            double acumulada = 0;
            for (int i = 0; i < v.length; i++) {
                double[] p = nos.get(v[i]);
                if (p == null) {
                    ultimo = -1;
                    continue;
                }
                if (i > 0 && nos.get(v[i - 1]) != null) {
                    double[] q = nos.get(v[i - 1]);
                    acumulada += Math.hypot((p[1] - q[1]) * mPorGrauLon, (p[0] - q[0]) * mPorGrauLat);
                }
                Integer idx = indice.get(v[i]);
                if (idx != null) {
                    if (ultimo >= 0 && idx != ultimo && acumulada > 0.5) {
                        if (sentido >= 0) {
                            arestas.merge(chave(ultimo, idx), acumulada, Math::min);
                        }
                        if (sentido <= 0) {
                            arestas.merge(chave(idx, ultimo), acumulada, Math::min);
                        }
                    }
                    ultimo = idx;
                    acumulada = 0;
                }
            }
        }

        // maior componente fortemente conexa (Kosaraju)
        int n = ordem.size();
        List<List<Integer>> saida = new ArrayList<>();
        List<List<Integer>> entrada = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            saida.add(new ArrayList<>());
            entrada.add(new ArrayList<>());
        }
        for (long c : arestas.keySet()) {
            int o = (int) (c >> 32);
            int d = (int) c;
            saida.get(o).add(d);
            entrada.get(d).add(o);
        }
        int[] comp = componentes(n, saida, entrada);
        int[] tamanho = new int[n + 1];
        for (int c : comp) {
            tamanho[c]++;
        }
        int melhor = 0;
        for (int c = 0; c < n; c++) {
            if (tamanho[c] > tamanho[melhor]) {
                melhor = c;
            }
        }
        List<Integer> mantidos = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (comp[i] == melhor) {
                mantidos.add(i);
            }
        }
        if (mantidos.size() < 3) {
            throw new IOException("As ruas do arquivo não formam uma malha conexa grande o bastante.");
        }

        // depósito (vértice 0) = mais próximo do centro
        double cx = 0, cy = 0;
        for (int i : mantidos) {
            double[] p = nos.get(ordem.get(i));
            cx += (p[1] - lon0) * mPorGrauLon;
            cy += (p[0] - lat0) * mPorGrauLat;
        }
        cx /= mantidos.size();
        cy /= mantidos.size();
        int centro = mantidos.get(0);
        double melhorDist = Double.MAX_VALUE;
        for (int i : mantidos) {
            double[] p = nos.get(ordem.get(i));
            double d = Math.hypot((p[1] - lon0) * mPorGrauLon - cx, (p[0] - lat0) * mPorGrauLat - cy);
            if (d < melhorDist) {
                melhorDist = d;
                centro = i;
            }
        }
        mantidos.remove(Integer.valueOf(centro));
        mantidos.add(0, centro);

        Grafo grafo = new Grafo();
        Map<Integer, Integer> novoId = new HashMap<>();
        for (int i : mantidos) {
            double[] p = nos.get(ordem.get(i));
            novoId.put(i, grafo.adicionarVertice((p[1] - lon0) * mPorGrauLon, (p[0] - lat0) * mPorGrauLat));
        }
        for (Map.Entry<Long, Double> e : arestas.entrySet()) {
            Integer o = novoId.get((int) (e.getKey() >> 32));
            Integer d = novoId.get((int) (long) e.getKey());
            if (o != null && d != null && grafo.getAresta(o, d) == null) {
                grafo.adicionarAresta(o, d, e.getValue());
            }
        }
        return grafo;
    }

    private static int sentido(Map<String, String> tags) {
        String ow = tags.get("oneway");
        if ("-1".equals(ow) || "reverse".equals(ow)) {
            return -1;
        }
        if ("yes".equals(ow) || "true".equals(ow) || "1".equals(ow)
                || "roundabout".equals(tags.get("junction")) || "motorway".equals(tags.get("highway"))) {
            return 1;
        }
        return 0;
    }

    private static long chave(int origem, int destino) {
        return ((long) origem << 32) | (destino & 0xFFFFFFFFL);
    }

    /** Kosaraju iterativo: devolve o número da componente de cada vértice. */
    private static int[] componentes(int n, List<List<Integer>> saida, List<List<Integer>> entrada) {
        boolean[] visto = new boolean[n];
        int[] fim = new int[n];
        int cont = 0;
        for (int s = 0; s < n; s++) {
            if (visto[s]) {
                continue;
            }
            ArrayDeque<int[]> pilha = new ArrayDeque<>();
            pilha.push(new int[]{s, 0});
            visto[s] = true;
            while (!pilha.isEmpty()) {
                int[] topo = pilha.peek();
                List<Integer> viz = saida.get(topo[0]);
                if (topo[1] < viz.size()) {
                    int w = viz.get(topo[1]++);
                    if (!visto[w]) {
                        visto[w] = true;
                        pilha.push(new int[]{w, 0});
                    }
                } else {
                    fim[cont++] = topo[0];
                    pilha.pop();
                }
            }
        }
        int[] comp = new int[n];
        Arrays.fill(comp, -1);
        int atual = 0;
        for (int k = n - 1; k >= 0; k--) {
            int s = fim[k];
            if (comp[s] != -1) {
                continue;
            }
            ArrayDeque<Integer> pilha = new ArrayDeque<>();
            pilha.push(s);
            comp[s] = atual;
            while (!pilha.isEmpty()) {
                int v = pilha.pop();
                for (int w : entrada.get(v)) {
                    if (comp[w] == -1) {
                        comp[w] = atual;
                        pilha.push(w);
                    }
                }
            }
            atual++;
        }
        return comp;
    }
}
