package rotas.app;

import rotas.algoritmos.AlgoritmoCaminho;
import rotas.algoritmos.Dijkstra;
import rotas.modelo.Cenario;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.Veiculo;
import rotas.roteamento.EstrategiaConvencional;
import rotas.roteamento.EstrategiaRoteamento;
import rotas.roteamento.Metricas;
import rotas.roteamento.ResultadoRoteamento;
import rotas.roteamento.RoteadorVRP;
import rotas.roteamento.ServicoDistancias;

/**
 * FACHADA: único ponto de contato entre a interface gráfica e o núcleo.
 * A UI NUNCA chama Grafo, Dijkstra ou RoteadorVRP diretamente.
 * Responsável: Integrante 5 | Tarefas: T41 (esqueleto), integrações 1-3
 */
public class SistemaRotas {

    private Cenario cenario;
    private ServicoDistancias distancias;
    private ResultadoRoteamento ultimoResultado;
    private ResultadoRoteamento ultimoBaseline;

    // Estratégias: começam com as reais, mas podem ser trocadas (para testes com dados falsos)
    private EstrategiaRoteamento estrategiaVRP = new RoteadorVRP();
    private EstrategiaRoteamento estrategiaBaseline = new EstrategiaConvencional();

    /** Troca o cenário atual e recria o ServicoDistancias (com Dijkstra por padrão). */
    public void carregarCenario(Cenario cenario) {
        this.cenario = cenario;
        this.distancias = new ServicoDistancias(cenario.getGrafo(), new Dijkstra());
        this.ultimoResultado = null;
        this.ultimoBaseline = null;
    }

    public void cadastrarVeiculo(Veiculo veiculo) {
        exigirCenario();
        cenario.getVeiculos().add(veiculo);
    }

    public void cadastrarPonto(PontoAtendimento ponto) {
        exigirCenario();
        cenario.getPontos().add(ponto);
    }

    /** Remove o veículo de id informado. Os resultados antigos deixam de valer e são descartados. */
    public void removerVeiculo(int id) {
        exigirCenario();
        cenario.getVeiculos().removeIf(v -> v.getId() == id);
        descartarResultados();
    }

    /** Remove o ponto de id informado. Os resultados antigos deixam de valer e são descartados. */
    public void removerPonto(int id) {
        exigirCenario();
        cenario.getPontos().removeIf(p -> p.getId() == id);
        descartarResultados();
    }

    public void limparVeiculos() {
        exigirCenario();
        cenario.getVeiculos().clear();
        descartarResultados();
    }

    public void limparPontos() {
        exigirCenario();
        cenario.getPontos().clear();
        descartarResultados();
    }

    /** Roda o VRP e guarda em ultimoResultado. */
    public ResultadoRoteamento otimizar() {
        exigirCenario();
        ultimoResultado = estrategiaVRP.gerarRotas(cenario, distancias);
        return ultimoResultado;
    }

    /** Roda a estratégia convencional e guarda em ultimoBaseline. */
    public ResultadoRoteamento gerarBaseline() {
        exigirCenario();
        ultimoBaseline = estrategiaBaseline.gerarRotas(cenario, distancias);
        return ultimoBaseline;
    }

    /** Altera o grafo (que avisa o ServicoDistancias) e reotimiza. */
    public ResultadoRoteamento alterarFatorVia(int origem, int destino, double fator) {
        exigirCenario();
        cenario.getGrafo().alterarFator(origem, destino, fator);
        return otimizar();
    }

    public ResultadoRoteamento bloquearVia(int origem, int destino) {
        exigirCenario();
        cenario.getGrafo().bloquear(origem, destino);
        return otimizar();
    }

    public ResultadoRoteamento desbloquearVia(int origem, int destino) {
        exigirCenario();
        cenario.getGrafo().desbloquear(origem, destino);
        return otimizar();
    }

    public void setAlgoritmoCaminho(AlgoritmoCaminho algoritmo) {
        exigirCenario();
        distancias.setAlgoritmo(algoritmo);
    }

    public Metricas getMetricas(ResultadoRoteamento resultado) {
        exigirCenario();
        return Metricas.calcular(resultado, cenario);
    }

    // ---- Extras para teste (não mudam o contrato do grupo) ----

    /** Permite trocar o VRP por outro (ex.: um falso, para testar a tela). */
    public void setEstrategiaVRP(EstrategiaRoteamento estrategia) {
        this.estrategiaVRP = estrategia;
    }

    public void setEstrategiaBaseline(EstrategiaRoteamento estrategia) {
        this.estrategiaBaseline = estrategia;
    }

    // ---- Getters ----

    public Cenario getCenario() { return cenario; }
    public ServicoDistancias getDistancias() { return distancias; }
    public ResultadoRoteamento getUltimoResultado() { return ultimoResultado; }
    public ResultadoRoteamento getUltimoBaseline() { return ultimoBaseline; }

    /** Mudou a frota ou os pontos: rotas e baseline anteriores não correspondem mais ao cenário. */
    private void descartarResultados() {
        ultimoResultado = null;
        ultimoBaseline = null;
    }

    private void exigirCenario() {
        if (cenario == null) {
            throw new IllegalStateException("Nenhum cenário carregado. Chame carregarCenario primeiro.");
        }
    }
}