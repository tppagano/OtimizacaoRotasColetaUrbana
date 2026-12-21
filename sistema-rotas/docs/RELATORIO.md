# Relatório da validação experimental

## Cenários utilizados

A validação utiliza o mapa real do bairro **Tabela, em Cruz das Almas-BA**, importado do arquivo `mapa/tabela.osm` (OpenStreetMap). Os experimentos de roteamento não utilizam mais os antigos mapas sintéticos de 10x10, 30x30 e 60x60.

Os três cenários são recortes do mesmo bairro, com o depósito no cruzamento central. As ruas de mão única e os pontos de atendimento são definidos com seeds fixas.

| Cenário | Cruzamentos | Veículos | Pontos de atendimento |
|---|---:|---:|---:|
| Pequeno | 5x5 (25) | 1 | 5 |
| Médio | 10x10 (100) | 2 | 15 |
| Grande | 15x15 (225) | 3 | 30 |

## Procedimento

- **A — Caminho mínimo:** Dijkstra e A* são comparados em 300 pares origem-destino no recorte 15x15. Em seguida, Dijkstra e Bellman-Ford são comparados em 10 origens no recorte 10x10. Por fim, são introduzidas 20 vias com custo negativo para verificar a recusa do Dijkstra e a capacidade do Bellman-Ford de resolver o problema sem ciclo negativo.
- **B — Roteamento:** a estratégia convencional (ordem de cadastro) é comparada ao VRP (vizinho mais próximo com restrições) nos três recortes. São usadas cinco seeds por cenário, mantendo iguais o mapa, os pontos e os veículos entre as duas estratégias.
- **C — Grafo dinâmico:** no cenário médio (10x10), são simulados 30 eventos de congestionamento, bloqueio e liberação. Compara-se a invalidação seletiva do cache com o recálculo de todas as árvores de caminhos.

## Resultados obtidos

### A — Algoritmos de caminho mínimo

| Experimento | Resultado |
|---|---|
| Dijkstra x A* — Tabela 15x15, 300 pares | 0 divergências de custo; A* expandiu 57 nós em média, contra 107 do Dijkstra (53,2% dos nós expandidos). Tempos médios observados: 0,548 ms (A*) e 1,444 ms (Dijkstra). |
| Dijkstra x Bellman-Ford — Tabela 10x10, 10 origens | 0 distâncias divergentes; tempos médios medidos: 0,70 ms e 0,79 ms por origem, respectivamente. |
| Custos negativos — 20 vias | Dijkstra recusou 30 de 30 origens; Bellman-Ford resolveu as 30 e satisfez a condição de otimalidade em todas. |

### B — Comparação das estratégias de roteamento

Médias de cinco seeds. Os custos são distâncias em metros; os tempos totais são minutos.

| Cenário / métrica | Convencional | VRP | Variação do VRP |
|---|---:|---:|---:|
| **Pequeno — custo total (m)** | 2.225,5 | 1.755,2 | −21,1% |
| Pequeno — tempo total (min) | 103,9 | 286,6 | +176,0% |
| Pequeno — veículos usados | 1,0 | 1,0 | 0,0% |
| Pequeno — ocupação média | 78,6% | 68,0% | −13,4% |
| Pequeno — janelas violadas | 0,8 | 0,0 | −100,0% |
| Pequeno — pontos não atendidos | 0,0 | 0,6 | — |
| **Médio — custo total (m)** | 14.015,5 | 8.016,0 | −42,8% |
| Médio — tempo total (min) | 361,5 | 600,8 | +66,2% |
| Médio — veículos usados | 2,0 | 2,0 | 0,0% |
| Médio — ocupação média | 78,6% | 75,8% | −3,6% |
| Médio — janelas violadas | 1,6 | 0,0 | −100,0% |
| Médio — pontos não atendidos | 0,0 | 0,6 | — |
| **Grande — custo total (m)** | 35.383,7 | 19.970,6 | −43,6% |
| Grande — tempo total (min) | 882,7 | 915,2 | +3,7% |
| Grande — veículos usados | 3,0 | 3,0 | 0,0% |
| Grande — ocupação média | 79,1% | 77,4% | −2,2% |
| Grande — janelas violadas | 4,0 | 0,0 | −100,0% |
| Grande — pontos não atendidos | 0,0 | 0,6 | — |

**Interpretação:** nos três cenários, o VRP reduziu a distância total e eliminou as violações das janelas de atendimento. Entretanto, aumentou o tempo total nos cenários pequeno e médio, e deixou em média 0,6 ponto sem atendimento por cenário. Isso evidencia a limitação da heurística de vizinho mais próximo com restrições: ela seleciona pontos viáveis localmente, mas não garante o menor tempo total nem o atendimento de todos os pontos.

### C — Atualização dinâmica do grafo

No cenário médio (Tabela 10x10), com 30 eventos:

| Métrica | Invalidação seletiva | Recálculo completo |
|---|---:|---:|
| Árvores recalculadas | 222 | 480 |
| Tempo de recálculo | 184,0 ms | 229,0 ms |

A invalidação seletiva reduziu em **53,8%** a quantidade de árvores recalculadas e em **19,7%** o tempo de recálculo. As duas abordagens produziram rotas com o mesmo custo em **30 de 30 eventos**.

## Considerações e limitações

- Os resultados representam os recortes do bairro Tabela contidos no arquivo OSM do projeto, e não toda a cidade de Cruz das Almas.
- As médias do experimento de roteamento usam cinco seeds fixas. Os tempos de execução são medições locais e podem variar conforme o computador e a carga do sistema; devem ser interpretados como referência, não como valores absolutos.
- O VRP prioriza a viabilidade de capacidade, janela de atendimento e retorno ao depósito, mas a heurística gulosa não assegura ótimo global e pode deixar pontos sem atendimento.
- A igualdade de custos e as contagens de nós são indicadores estruturais mais estáveis do que os tempos medidos.

Os resultados detalhados por seed da parte B estão em `validacao_resultados.csv`; a saída integral da execução está em `resultado_validacao.txt`.
