package rotas.modelo;

import java.util.ArrayList;
import java.util.List;
import rotas.estruturas.Grafo;

/** Tudo que define um problema: a cidade (grafo), a frota e os pontos. */
public class Cenario {

    private final String nome;
    private final long seed;
    private final Grafo grafo;
    private final List<Veiculo> veiculos = new ArrayList<>();
    private final List<PontoAtendimento> pontos = new ArrayList<>();

    public Cenario(String nome, long seed, Grafo grafo) {
        this.nome = nome;
        this.seed = seed;
        this.grafo = grafo;
    }

    public String getNome() { return nome; }
    public long getSeed() { return seed; }
    public Grafo getGrafo() { return grafo; }
    public List<Veiculo> getVeiculos() { return veiculos; }
    public List<PontoAtendimento> getPontos() { return pontos; }
}
