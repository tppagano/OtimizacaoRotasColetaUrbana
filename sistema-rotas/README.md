# Sistema inteligente para otimização de rotas de coleta e distribuição urbana

Projeto em Java (sem dependências externas). Estrutura NetBeans/Ant preservada.

## Como executar
- **NetBeans:** abrir a pasta, `Run Project` (abre a janela). Para testes e validação: botão direito no arquivo
  `TesteParte1e2`, `TesteParte3a5` ou `ValidacaoExperimental` → *Run File* (Shift+F6).
- **Linha de comando (JDK 11+):**
  ```
  ./build.sh                       # compila para out/ (Windows: build.bat)
  ./run.sh                         # abre a janela
  ./run.sh --testes                # testes das Partes 1 a 5
  ./run.sh --validacao [--rapido]  # validação experimental
  ```
- `nbproject/project.properties` está com `javac.source=25`; ajuste para a versão do seu JDK se necessário.

## Uso da janela
1. Escolha o cenário (Tabela 5x5, 10x10 ou 15x15) e **Carregar**; os veículos e pontos aparecem nas tabelas.
2. **Otimizar** (VRP) e **Baseline** (convencional); a tabela inferior compara as métricas.
3. **Bloquear / Desbloquear / Congestionar** uma via (vértices de origem e destino): o sistema reotimiza e mostra quantas
   árvores de caminho precisaram ser recalculadas (invalidação seletiva).
4. Troque o algoritmo de caminho mínimo (Dijkstra, A*, Bellman-Ford) na barra superior.
5. **Validação experimental** roda a versão rápida dos experimentos.
6. **Montar o seu próprio teste:** clique em **Limpar veículos e pontos** (barra superior). A cidade continua e o
   cadastro fica vazio; cadastre o que quiser pelo formulário (ex.: 1 veículo e 4 pontos). Em cada tabela há também
   **Remover selecionado** (clique na linha antes) e **Limpar todos**. Ao remover, as rotas e métricas antigas somem
   do mapa e da tabela, porque deixaram de valer. Vértices válidos: 0 a N-1 (0 é o depósito; no 5x5, 0 a 24; no 10x10, 0 a 99; no 15x15, 0 a 224).

## O mapa
O único mapa do sistema é o **bairro Tabela, em Cruz das Almas (BA)**, com as ruas reais do OpenStreetMap
(`mapa/tabela.osm`, lido por `dados/ImportadorOSM`). Cada cenário é um recorte dele (`dados/BairroTabela`): os
5x5, 10x10 ou 15x15 cruzamentos mais próximos do centro, onde fica o depósito (vértice 0). Parte das ruas vira mão
única e os pontos de atendimento são sorteados nos cruzamentos, sempre com seed fixa (mesmo cenário a cada execução).
O arquivo `mapa/tabela.osm` precisa ficar na pasta do projeto.

## Como ler o mapa
Cada cor é um veículo e o número no círculo é a **ordem de visita** (não o id do ponto). O quadrado amarelo é o depósito
(vértice 0) e a linha vermelha é uma via bloqueada. **Setinhas cinza** marcam as ruas de **mão única** (ruas sem seta
são de mão dupla): é por isso que a rota às vezes desvia em vez de ir e voltar pela mesma rua.

## O que foi implementado nesta etapa
| Tarefa | Arquivo |
|---|---|
| T23 A* | `algoritmos/AStar` |
| T25 Bellman-Ford | `algoritmos/BellmanFord` |
| T26 Convencional e Metricas | `roteamento/EstrategiaConvencional`, `roteamento/Metricas` |
| T34/T35 VRP | `roteamento/RoteadorVRP` |
| T32/T36 Cenários | `dados/GeradorCidadeSintetica.gerarCenario`, `dados/CenariosValidacao` |
| Interface real | `ui/JanelaPrincipal` (sem `CidadeFalsa`/`RoteamentoFalso`) |
| Auxiliar comum | `roteamento/ConstrutorRota` (monta horários, caminho, custo e tempo igual nas duas estratégias) |
| Testes e validação | `testes/TesteParte3a5`, `testes/ValidacaoExperimental` |

Veja `docs/RELATORIO.md`.
