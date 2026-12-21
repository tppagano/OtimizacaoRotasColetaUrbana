package rotas.roteamento;

import rotas.modelo.Cenario;

/** Contrato comum ao VRP e à estratégia convencional, para compará-los do mesmo jeito. */
public interface EstrategiaRoteamento {

    String getNome();

    /**
     * Distribui os pontos do cenário entre os veículos.
     * Cada Rota deve sair com paradas, horariosChegada, caminhoVertices, custoTotal e tempoTotal preenchidos.
     */
    ResultadoRoteamento gerarRotas(Cenario cenario, ServicoDistancias distancias);
}
