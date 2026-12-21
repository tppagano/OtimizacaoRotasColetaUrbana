package rotas.estruturas;

import rotas.modelo.Aresta;

/**
 * Quem quer ser avisado quando uma aresta muda (padrão Observer).
 * Implementado por: ServicoDistancias (invalidação seletiva - T15).
 *
 * CONTRATO: custoAntigo/custoNovo valem Double.POSITIVE_INFINITY quando a aresta está/fica bloqueada.
 */
public interface OuvinteGrafo {
    void arestaAlterada(Aresta aresta, double custoAntigo, double custoNovo);
}
