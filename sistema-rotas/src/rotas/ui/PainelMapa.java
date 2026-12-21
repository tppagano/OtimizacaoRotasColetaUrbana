package rotas.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.Font;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JPanel;
import rotas.app.SistemaRotas;
import rotas.modelo.Aresta;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Rota;
import rotas.modelo.Vertice;

/**
 * Desenha a cidade (vértices/arestas), vias bloqueadas e as rotas.
 * Responsável: Integrante 5 | Tarefas: T42 (cidade), T44 (rotas), T45 (seleção de via)
 */
public class PainelMapa extends JPanel {

    private static final int MARGEM = 40;
    private static final int ESPACO_LEGENDA = 170;   // faixa à direita reservada para a legenda

    // Cores das rotas (sem vermelho, que é a cor das vias bloqueadas)
    private static final Color[] PALETA = {
        new Color(31, 119, 180),   // azul
        new Color(255, 127, 14),   // laranja
        new Color(44, 160, 44),    // verde
        new Color(148, 103, 189),  // roxo
        new Color(140, 86, 75),    // marrom
        new Color(227, 119, 194),  // rosa
        new Color(23, 190, 207),   // ciano
        new Color(188, 189, 34)    // oliva
    };

    private final SistemaRotas sistema;
    private List<Vertice> vertices = new ArrayList<>();
    private List<Aresta> arestas = new ArrayList<>();
    private List<Rota> rotas = new ArrayList<>();
    // "origem->destino" de todas as arestas: serve para descobrir quais ruas são de mão única (sem a volta)
    private Set<Long> ligacoes = new HashSet<>();

    // Valores da conversão metros -> pixels (recalculados a cada desenho)
    private double minX, minY, escala;
    private double offsetX;   // deslocamento para centralizar o mapa na área sem a legenda

    public PainelMapa(SistemaRotas sistema) {
        this.sistema = sistema;
    }

    /** Recebe a cidade a desenhar e manda redesenhar. */
    public void setCidade(List<Vertice> vertices, List<Aresta> arestas) {
        this.vertices = vertices;
        this.arestas = arestas;
        ligacoes = new HashSet<>();
        for (Aresta a : arestas) {
            ligacoes.add(chave(a.getOrigem(), a.getDestino()));
        }
        repaint();
    }

    /** Recebe as rotas a desenhar por cima da cidade e manda redesenhar. */
    public void setRotas(List<Rota> rotas) {
        this.rotas = rotas;
        repaint();
    }

    private Color cor(int indiceRota) {
        return PALETA[indiceRota % PALETA.length];
    }

    /** Calcula minX, minY e a escala para a cidade caber no painel sem deformar. */
        /** Calcula minX, minY, a escala e o centralizamento, sem invadir a faixa da legenda. */
    private void calcularEscala() {
        minX = Double.MAX_VALUE;
        minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (Vertice v : vertices) {
            minX = Math.min(minX, v.getX());
            maxX = Math.max(maxX, v.getX());
            minY = Math.min(minY, v.getY());
            maxY = Math.max(maxY, v.getY());
        }
        double larguraCidade = Math.max(maxX - minX, 1);
        double alturaCidade = Math.max(maxY - minY, 1);

        // largura disponível = painel inteiro menos as margens e menos a faixa da legenda
        double areaLargura = getWidth() - ESPACO_LEGENDA;
        double escalaX = (areaLargura - 2.0 * MARGEM) / larguraCidade;
        double escalaY = (getHeight() - 2.0 * MARGEM) / alturaCidade;
        escala = Math.min(escalaX, escalaY);

        // centraliza o mapa horizontalmente dentro da área disponível
        offsetX = (areaLargura - larguraCidade * escala) / 2.0;
    }

        private double pixelX(Vertice v) {
        return offsetX + (v.getX() - minX) * escala;
    }

    private double pixelY(Vertice v) {
        // Y invertido: na tela o Y cresce para baixo
        return getHeight() - MARGEM - (v.getY() - minY) * escala;
    }

    private void desenharAresta(Graphics2D g2, Aresta a) {
        Vertice o = vertices.get(a.getOrigem());
        Vertice d = vertices.get(a.getDestino());
        g2.draw(new Line2D.Double(pixelX(o), pixelY(o), pixelX(d), pixelY(d)));
    }

    // ---------------- Desenho em camadas ----------------

    /** Largura das ruas em pixels: proporcional ao tamanho médio de um quarteirão na tela (entre 1.5 e 7). */
    private float larguraRua() {
        double soma = 0;
        int n = 0;
        for (Aresta a : arestas) {
            Vertice o = vertices.get(a.getOrigem());
            Vertice d = vertices.get(a.getDestino());
            soma += Math.hypot(pixelX(o) - pixelX(d), pixelY(o) - pixelY(d));
            n++;
        }
        double media = n == 0 ? 50 : soma / n;
        return (float) Math.max(1.5, Math.min(7, media * 0.20));
    }

    private void desenharRuas(Graphics2D g2) {
        float w = larguraRua();
        BasicStroke contorno = new BasicStroke(w + 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        BasicStroke miolo = new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        // ruas livres: contorno cinza-claro e miolo branco (aparência de mapa de rua)
        g2.setStroke(contorno);
        g2.setColor(new Color(190, 186, 176));
        for (Aresta a : arestas) {
            if (!a.isBloqueada()) {
                desenharAresta(g2, a);
            }
        }
        g2.setStroke(miolo);
        g2.setColor(Color.WHITE);
        for (Aresta a : arestas) {
            if (!a.isBloqueada()) {
                desenharAresta(g2, a);
            }
        }
        // ruas bloqueadas, em vermelho
        g2.setStroke(new BasicStroke(Math.max(3f, w), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Color.RED);
        for (Aresta a : arestas) {
            if (a.isBloqueada()) {
                desenharAresta(g2, a);
            }
        }
    }

    private static long chave(int origem, int destino) {
        return ((long) origem << 32) | (destino & 0xFFFFFFFFL);
    }

    private boolean ehMaoUnica(Aresta a) {
        return !ligacoes.contains(chave(a.getDestino(), a.getOrigem()));
    }

    /** Setinha no meio da rua, apontando para o sentido permitido. Só nas ruas de mão única. */
    private void desenharSetasMaoUnica(Graphics2D g2) {
        for (Aresta a : arestas) {
            if (!ehMaoUnica(a)) {
                continue;
            }
            Vertice o = vertices.get(a.getOrigem());
            Vertice d = vertices.get(a.getDestino());
            g2.setColor(a.isBloqueada() ? Color.RED : new Color(70, 70, 70));
            desenharSeta(g2, (pixelX(o) + pixelX(d)) / 2.0, (pixelY(o) + pixelY(d)) / 2.0,
                    Math.atan2(pixelY(d) - pixelY(o), pixelX(d) - pixelX(o)), 6);
        }
    }

    /** Triângulo preenchido centrado em (x, y), com a ponta voltada para o ângulo dado. */
    private void desenharSeta(Graphics2D g2, double x, double y, double angulo, double tamanho) {
        Path2D.Double seta = new Path2D.Double();
        seta.moveTo(x + tamanho * Math.cos(angulo), y + tamanho * Math.sin(angulo));
        seta.lineTo(x + tamanho * Math.cos(angulo + 2.5), y + tamanho * Math.sin(angulo + 2.5));
        seta.lineTo(x + tamanho * Math.cos(angulo - 2.5), y + tamanho * Math.sin(angulo - 2.5));
        seta.closePath();
        g2.fill(seta);
    }

    private void desenharRotas(Graphics2D g2) {
        int n = rotas.size();
        for (int i = 0; i < n; i++) {
            List<Integer> caminho = rotas.get(i).getCaminhoVertices();
            g2.setColor(cor(i));
            g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            // deslocamento lateral: separa rotas que passam pela mesma rua
            double deslocamento = (i - (n - 1) / 2.0) * 4;

            for (int k = 0; k + 1 < caminho.size(); k++) {
                Vertice a = vertices.get(caminho.get(k));
                Vertice b = vertices.get(caminho.get(k + 1));
                double x1 = pixelX(a), y1 = pixelY(a);
                double x2 = pixelX(b), y2 = pixelY(b);
                double dx = x2 - x1, dy = y2 - y1;
                double comprimento = Math.hypot(dx, dy);
                if (comprimento == 0) {
                    continue;
                }
                // vetor perpendicular à rua, com tamanho = deslocamento
                double ox = -dy / comprimento * deslocamento;
                double oy = dx / comprimento * deslocamento;
                g2.draw(new Line2D.Double(x1 + ox, y1 + oy, x2 + ox, y2 + oy));
            }
        }
    }

    private void desenharVertices(Graphics2D g2) {
        float w = larguraRua();
        if (w < 4f) {
            return;   // cidade grande: os cruzamentos já aparecem no encontro das ruas
        }
        g2.setColor(new Color(120, 116, 108));
        for (Vertice v : vertices) {
            g2.fill(new Ellipse2D.Double(pixelX(v) - 2.5, pixelY(v) - 2.5, 5, 5));
        }
    }

    private void desenharDepositos(Graphics2D g2) {
        Set<Integer> depositos = new HashSet<>();
        for (Rota r : rotas) {
            depositos.add(r.getVeiculo().getVerticeDeposito());
        }
        if (sistema != null && sistema.getCenario() != null) {
            for (rotas.modelo.Veiculo v : sistema.getCenario().getVeiculos()) {
                depositos.add(v.getVerticeDeposito());
            }
        }
        for (int id : depositos) {
            Vertice v = vertices.get(id);
            Rectangle2D.Double quadrado = new Rectangle2D.Double(pixelX(v) - 9, pixelY(v) - 9, 18, 18);
            g2.setColor(new Color(255, 215, 0));
            g2.fill(quadrado);
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(2f));
            g2.draw(quadrado);
        }
    }

    private void desenharParadas(Graphics2D g2) {
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < rotas.size(); i++) {
            List<PontoAtendimento> paradas = rotas.get(i).getParadas();
            for (int k = 0; k < paradas.size(); k++) {
                Vertice v = vertices.get(paradas.get(k).getVerticeId());
                double cx = pixelX(v);
                double cy = pixelY(v);

                Ellipse2D.Double circulo = new Ellipse2D.Double(cx - 11, cy - 11, 22, 22);
                g2.setColor(cor(i));
                g2.fill(circulo);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(circulo);

                // número da ordem de visita, centralizado no círculo
                String texto = String.valueOf(k + 1);
                int tx = (int) (cx - fm.stringWidth(texto) / 2.0);
                int ty = (int) (cy + (fm.getAscent() - fm.getDescent()) / 2.0);
                g2.drawString(texto, tx, ty);
            }
        }
    }

        private void desenharLegenda(Graphics2D g2) {
        int linhas = rotas.size() + 2;   // uma por rota + a via bloqueada + a seta de mão única
        int largura = 150;
        int altura = linhas * 18 + 8;

        // canto superior direito
        int x0 = getWidth() - largura - 10;
        int y0 = 10;

        // caixa branca com borda
        g2.setColor(new Color(255, 255, 255, 230));
        g2.fillRect(x0, y0, largura, altura);
        g2.setColor(Color.LIGHT_GRAY);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(x0, y0, largura, altura);

        int x = x0 + 8;
        int y = y0 + 15;
        g2.setStroke(new BasicStroke(4f));
        for (int i = 0; i < rotas.size(); i++) {
            g2.setColor(cor(i));
            g2.drawLine(x, y, x + 25, y);
            g2.setColor(Color.BLACK);
            g2.drawString(rotas.get(i).getVeiculo().getNome(), x + 32, y + 4);
            y += 18;
        }
        // linha da via bloqueada
        g2.setColor(Color.RED);
        g2.drawLine(x, y, x + 25, y);
        g2.setColor(Color.BLACK);
        g2.drawString("Via bloqueada", x + 32, y + 4);
        // seta de mão única
        y += 18;
        g2.setColor(new Color(70, 70, 70));
        desenharSeta(g2, x + 12, y, 0, 6);
        g2.setColor(Color.BLACK);
        g2.drawString("Rua de mão única", x + 32, y + 4);
    
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (vertices.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        calcularEscala();

        // fundo de mapa (terreno claro)
        g2.setColor(new Color(238, 235, 226));
        g2.fillRect(0, 0, getWidth(), getHeight());

        desenharRuas(g2);
        desenharSetasMaoUnica(g2);
        desenharRotas(g2);
        desenharVertices(g2);
        desenharDepositos(g2);
        desenharParadas(g2);
        desenharLegenda(g2);

        g2.dispose();
    }
}