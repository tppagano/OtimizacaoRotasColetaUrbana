package rotas.ui;

import java.util.ArrayList;
import rotas.app.SistemaRotas;
import rotas.modelo.PontoAtendimento;
import rotas.modelo.TipoPonto;
import rotas.modelo.Veiculo;
import rotas.roteamento.ResultadoRoteamento;

/**
 * Ponte entre o PainelCadastro (que fala em números simples) e a fachada SistemaRotas
 * (que trabalha com objetos Veiculo e PontoAtendimento).
 * Responsável: Integrante 5
 */
public class AcoesCadastro implements PainelCadastro.Acoes {

    // O formulário não pergunta estes dados, então usamos valores padrão:
    private static final int DEPOSITO = 0;               // vértice de saída e chegada dos veículos
    private static final double INICIO_TURNO = 0;        // minutos desde 00h00
    private static final double FIM_TURNO = 1440;        // 24 h
    private static final double TEMPO_SERVICO = 0;       // min parado em cada ponto

    private final SistemaRotas sistema;
    private final PainelMapa painelMapa;
    private final PainelResultados painelResultados;

    public AcoesCadastro(SistemaRotas sistema, PainelMapa painelMapa, PainelResultados painelResultados) {
        this.sistema = sistema;
        this.painelMapa = painelMapa;
        this.painelResultados = painelResultados;
    }

    @Override
    public void cadastrarVeiculo(double capacidade, double velocidade) {
        int id = proximoIdVeiculo();
        sistema.cadastrarVeiculo(new Veiculo(id, "Veículo " + id, capacidade, DEPOSITO,
                velocidade, INICIO_TURNO, FIM_TURNO));
    }

    @Override
    public void cadastrarPonto(int vertice, double demanda, double janelaInicio,
                               double janelaFim, int prioridade) {
        int id = proximoIdPonto();
        sistema.cadastrarPonto(new PontoAtendimento(id, "Ponto " + id, vertice, TipoPonto.ENTREGA,
                demanda, janelaInicio, janelaFim, prioridade, TEMPO_SERVICO));
    }

    @Override
    public void removerVeiculo(int id) {
        sistema.removerVeiculo(id);
        limparTela();
    }

    @Override
    public void removerPonto(int id) {
        sistema.removerPonto(id);
        limparTela();
    }

    @Override
    public void limparVeiculos() {
        sistema.limparVeiculos();
        limparTela();
    }

    @Override
    public void limparPontos() {
        sistema.limparPontos();
        limparTela();
    }

    /** Depois de remover algo, as rotas desenhadas e as métricas antigas não valem mais. */
    private void limparTela() {
        painelMapa.setRotas(new ArrayList<>());
        painelResultados.atualizar();
    }

    /** Id novo = maior id existente + 1 (continua único mesmo depois de remover itens do meio). */
    private int proximoIdVeiculo() {
        int maior = 0;
        for (Veiculo v : sistema.getCenario().getVeiculos()) {
            maior = Math.max(maior, v.getId());
        }
        return maior + 1;
    }

    private int proximoIdPonto() {
        int maior = 0;
        for (PontoAtendimento p : sistema.getCenario().getPontos()) {
            maior = Math.max(maior, p.getId());
        }
        return maior + 1;
    }

    private void exigirCadastro() {
        if (sistema.getCenario().getVeiculos().isEmpty() || sistema.getCenario().getPontos().isEmpty()) {
            throw new IllegalStateException("Cadastre ao menos 1 veículo e 1 ponto antes de gerar as rotas.");
        }
    }

    @Override
    public void otimizar() {
        exigirCadastro();
        ResultadoRoteamento r = sistema.otimizar();
        painelMapa.setRotas(r.getRotas());
        painelResultados.atualizar();
    }

    @Override
    public void gerarBaseline() {
        exigirCadastro();
        ResultadoRoteamento r = sistema.gerarBaseline();
        painelMapa.setRotas(r.getRotas());
        painelResultados.atualizar();
    }
}
