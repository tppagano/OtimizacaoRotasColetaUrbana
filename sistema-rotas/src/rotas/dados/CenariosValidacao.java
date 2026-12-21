package rotas.dados;

import rotas.modelo.Cenario;

/**
 * Cenários fixos usados nos experimentos e na demonstração: todos no bairro Tabela (Cruz das Almas-BA).
 * Tamanhos (cruzamentos / pontos / veículos): pequeno 5x5 / 5 / 1; médio 10x10 / 15 / 2; grande 15x15 / 30 / 3.
 * Seeds fixas, então os resultados são sempre reproduzíveis.
 */
public class CenariosValidacao {

    public static Cenario pequeno() {
        return BairroTabela.cenario("Tabela 5x5", 5, 1, 5, 101);
    }

    public static Cenario medio() {
        return BairroTabela.cenario("Tabela 10x10", 10, 2, 15, 202);
    }

    public static Cenario grande() {
        return BairroTabela.cenario("Tabela 15x15", 15, 3, 30, 303);
    }
}
