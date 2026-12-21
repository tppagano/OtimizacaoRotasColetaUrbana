package rotas.ui;

/**
 * Validação dos campos do PainelCadastro (T43), separada da tela para poder ser testada sem GUI.
 * Aceita vírgula ou ponto como separador decimal ("12,5" ou "12.5"). Em caso de erro lança
 * IllegalArgumentException com uma mensagem pronta para mostrar ao usuário.
 */
public final class ValidadorCadastro {

    private ValidadorCadastro() { }

    public static final class DadosVeiculo {
        public final double capacidade;
        public final double velocidade;
        DadosVeiculo(double capacidade, double velocidade) { this.capacidade = capacidade; this.velocidade = velocidade; }
    }

    public static final class DadosPonto {
        public final int vertice;
        public final double demanda;
        public final double janelaInicio;
        public final double janelaFim;
        public final int prioridade;
        DadosPonto(int vertice, double demanda, double janelaInicio, double janelaFim, int prioridade) {
            this.vertice = vertice;
            this.demanda = demanda;
            this.janelaInicio = janelaInicio;
            this.janelaFim = janelaFim;
            this.prioridade = prioridade;
        }
    }

    public static DadosVeiculo validarVeiculo(String capacidade, String velocidade) {
        double cap = numero("Capacidade", capacidade);
        double vel = numero("Velocidade", velocidade);
        if (cap <= 0) throw new IllegalArgumentException("Capacidade deve ser maior que zero.");
        if (vel <= 0) throw new IllegalArgumentException("Velocidade deve ser maior que zero.");
        return new DadosVeiculo(cap, vel);
    }

    /** @param totalVertices quantidade de vértices da cidade carregada; use -1 se ainda não se sabe. */
    public static DadosPonto validarPonto(String vertice, String demanda, String janelaInicio,
                                          String janelaFim, String prioridade, int totalVertices) {
        int v = inteiro("Vértice", vertice);
        double dem = numero("Demanda", demanda);
        double ini = numero("Janela início", janelaInicio);
        double fim = numero("Janela fim", janelaFim);
        int prio = inteiro("Prioridade", prioridade);
        if (v < 0) throw new IllegalArgumentException("Vértice não pode ser negativo.");
        if (totalVertices >= 0 && v >= totalVertices) {
            throw new IllegalArgumentException("Vértice " + v + " não existe (a cidade tem " + totalVertices + " vértices, de 0 a " + (totalVertices - 1) + ").");
        }
        if (dem < 0) throw new IllegalArgumentException("Demanda não pode ser negativa.");
        if (ini >= fim) throw new IllegalArgumentException("A janela de início deve ser menor que a de fim.");
        if (prio < 1 || prio > 3) throw new IllegalArgumentException("Prioridade deve ser 1, 2 ou 3.");
        return new DadosPonto(v, dem, ini, fim, prio);
    }

    private static double numero(String campo, String texto) {
        String t = texto == null ? "" : texto.trim();
        if (t.isEmpty()) throw new IllegalArgumentException("Preencha o campo " + campo + ".");
        try {
            double d = Double.parseDouble(t.replace(',', '.'));
            if (Double.isNaN(d) || Double.isInfinite(d)) throw new NumberFormatException();
            return d;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(campo + " inválido: use um número (ex.: 120 ou 12,5).");
        }
    }

    private static int inteiro(String campo, String texto) {
        String t = texto == null ? "" : texto.trim();
        if (t.isEmpty()) throw new IllegalArgumentException("Preencha o campo " + campo + ".");
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(campo + " inválido: use um número inteiro.");
        }
    }
}
