# Ecos do Véu — projeto Godot

Adaptação em GDScript do ZIP **Trabalho_Rpg_Java.zip** enviado nesta conversa. Inclui a campanha lateral de **A Guerra dos Treze Selos** e o modo clássico por turnos. O projeto Java original permanece independente.

## Abrir e jogar

1. Baixe **Godot 4 para Windows x86_64, edição padrão**, em https://godotengine.org/download/windows/ . Extraia o arquivo do editor e execute o `.exe`. Este projeto usa GDScript; não depende da edição .NET, de Java ou de Unity.
2. Extraia **EcosDoVeu_Godot_Corrigido.zip** numa pasta própria, por exemplo na Área de Trabalho.
3. No gerenciador inicial do Godot, clique em **Importar / Import**.
4. Selecione o arquivo **project.godot** da pasta extraída e escolha **Importar e editar / Import & Edit**.
5. Aguarde a importação das imagens e pressione **F5**. O jogo abre na janela de execução do Godot. Clique nela para o teclado receber os comandos.
6. Escolha **Nova jornada · ação lateral** ou **Modo clássico · por turnos**.

Não é preciso criar outro projeto, escolher template ou montar cada objeto. O renderizador **Compatibility** e a cena inicial já estão configurados. A interface usa nós Control criados por código; o cenário usa desenho 2D em Node2D e a física lateral portada do Java. Ao abrir o editor sem executar, é normal que o cenário completo ainda não apareça: pressione F5.

O pacote foi validado com **Godot 4.6.3 Standard, Linux, em modo headless**. A configuração declara Godot 4.6. Versões 4.x posteriores podem importar o projeto; o comportamento nelas ainda precisa de confirmação. Não use Godot 3.

## Se aparecer falha de extração ao importar ZIP

Feche o aviso e cancele a importação incompleta. No Windows, clique com o botão direito no ZIP → **Extrair Tudo** e escolha uma pasta nova. Depois use **Importar** no Godot e selecione **project.godot**, não o ZIP.

Este pacote corrigido contém o projeto na raiz e entradas explícitas para as pastas. A extração pelo Windows seguida da importação do project.godot evita depender do extrator de ZIP do gerenciador.

## Como o Godot funciona neste projeto

- **Projeto:** a pasta com `project.godot`, imagens, cenas e scripts.
- **Cena:** um conjunto de nós; `scenes/main.tscn` é a cena inicial.
- **Nó:** elemento que desenha, mostra interface, toca áudio ou organiza outros elementos.
- **Script:** o código que dá comportamento aos nós. Esta adaptação usa GDScript.
- **F5:** executa o projeto pela cena inicial. **F8:** interrompe a execução pelo editor.

Você pode editar os scripts no próprio Godot. Não é necessário fazer toda alteração manualmente no editor visual. Também é possível abrir a pasta no VS Code para editar os arquivos.

## O que foi aproveitado do jogo recebido

- Os oito mapas da campanha, 44 blocos/plataformas, 35 pontos de interação e 18 encontros, com os mesmos IDs e números de geometria de `RegiaoEldoria.java`.
- As 36 imagens originais, sem redesenho ou alteração dos bytes; os documentos de origem das artes acompanham os arquivos.
- As animações base de Guerreiro e Mago, 64 recortes/âncoras de atlas e poses extras de golpes/conjurações.
- Atributos, XP, progressão até nível 4, movimento lateral, pulo variável, tolerância de borda, antecipação de salto e plataformas atravessáveis.
- Ataque leve/combo, forte, especiais das classes, arcano/fogo/gelo, mana/fúria, defesa, energia, poções, corrida, esquiva e meditação.
- Encontros, perseguição, ataques anunciados, projéteis, escudo, queimadura, lentidão, empurrão e duas fases dos chefes.
- Lia, Tomas, Borin e Mira; resgate, ervas, forja, lojas, baús, memória, atalhos, descanso e checkpoints.
- Grom, Véspera e Arquivista; três capítulos, escolhas dos selos e dois desfechos.
- Menu, seleção de classe, prólogo, HUD, inventário, diário, mapa de conexões, pausa e telas de morte/final.
- Modo clássico com sete salas, batalhas por turnos, tesouros, poção/essência, meditação, fuga, golpe de sangue e Dragão.

## Diferenças e pendências

Esta é uma adaptação funcional de código, não uma reprodução visual idêntica ao Java.

- O cenário, as construções e a interface foram reimplementados com as ferramentas do Godot. Parte dos diálogos foi abreviada, preservando o roteiro e as escolhas.
- A iluminação por raios/oclusão do Java e a trilha musical sintetizada original ainda não foram portadas integralmente. Há halos simples e efeitos sonoros sintetizados em GDScript.
- As transições das animações e alguns efeitos de combate ainda precisam de polimento visual.
- Existe mapeamento de gamepad por ações do Godot, mas não houve teste com controle físico. Teclado e mouse são os caminhos testados para as telas. Remapeamento por uma tela de configurações ainda não foi implementado.
- As preferências de volume e efeitos valem para a sessão. A dificuldade da campanha faz parte do save.
- O modo clássico não tem save nesta entrega, como o fluxo separado do projeto original. O salvamento descrito abaixo pertence à campanha de ação.
- O teste foi automático e sem janela. Não houve avaliação visual renderizada, auditiva humana ou campanha inteira percorrida manualmente. Desempenho em computadores diferentes e exportação Windows ainda precisam de validação.

## Salvar, continuar e importar o progresso Java

Na campanha de ação, use **F5 durante a exploração** ou **Esc → Salvar progresso**. Transições, descansos e decisões também solicitam salvamento. O arquivo Godot é separado: `user://campanha.json`. O último documento válido fica em `campanha.json.bak`.

O projeto usa diretório de dados próprio, `EcosDoVeuGodot`, evitando substituir o save Java ou o save da adaptação Unity. Uma falha de leitura/validação é mostrada; não carrega o backup silenciosamente.

Para aproveitar seu progresso antigo:

1. No menu do jogo, escolha **Importar progresso do Java**.
2. Selecione **saves/ecos-do-veu.properties** do projeto Java que você utiliza.
3. O arquivo é lido e validado. Se já existir progresso Godot, haverá confirmação antes da substituição.
4. Escolha **Continuar jornada**.

O arquivo Java não é modificado. O importador aceita o formato v1 gerado pelo projeto recebido, incluindo escapes Unicode. Não é um leitor genérico de qualquer arquivo properties: continuação manual de linhas não é suportada. Nenhum save pessoal foi incluído neste ZIP.

## Controles da campanha

| Entrada | Ação |
| --- | --- |
| A/D ou setas laterais | Andar |
| Espaço | Pular; segurar sobe mais |
| S/baixo + Espaço | Descer plataforma |
| Shift | Esquivar ao pressionar; correr ao manter |
| J | Ataque leve; novos pressionamentos formam combo |
| F | Ataque forte |
| K | Especial da classe |
| U | Gelo do Mago |
| L | Defesa |
| E | Interagir |
| H | Poção |
| R | Meditar como Mago |
| I / O / M | Inventário / diário / mapa |
| Esc | Pausa ou fechar painel |
| 1 a 5 | Escolher resposta de diálogo |
| Enter | Avançar prólogo; confirmar botão com foco; voltar ao checkpoint |
| F5 no jogo | Salvar durante exploração |
| F11 | Alternar tela cheia |

Nos menus, use o mouse ou Tab/Enter. No clássico, as ações ficam nos botões. O golpe de sangue sacrifica vida; pode ser útil para o Mago quando a mana acabar.

Gamepad mapeado: analógico/direcional para mover; A pulo; B esquiva/corrida; X leve; Y interação; RB especial; RT forte do Guerreiro/gelo do Mago; LT defesa; L3 poção; R3 meditar; LB inventário; Back mapa; Start pausa. O reconhecimento depende dos dispositivos suportados pelo Godot e não foi testado fisicamente.

## Onde editar

| Arquivo/pasta | Função |
| --- | --- |
| `project.godot` | Configurações e cena inicial |
| `scenes/main.tscn` | Nó principal da aplicação |
| `scripts/main.gd` | Entrada, interface nativa, desenho, câmera e efeitos sonoros |
| `scripts/body.gd` | Colisões e movimento lateral portados de CorpoPlataforma.java |
| `scripts/campaign.gd` | Campanha, combate, IA, NPCs, missões e progressão |
| `scripts/classic.gd` | Salas e combate por turnos |
| `scripts/save_store.gd` | Validação, gravação, restauração e importação Java |
| `data/maps.json` | Geometria e pontos extraídos de RegiaoEldoria.java |
| `data/atlases.json` | Recortes e âncoras das animações |
| `assets/` | Imagens originais e documentos de origem |
| `docs/HISTORIA.txt` | História original |
| `tests/` | Testes automáticos que usam a própria engine |
| `export_presets.cfg` | Configuração inicial para exportar Windows x86_64 |

A mudança da campanha e da geometria é feita pelos scripts/JSON. Não existem GameObjects ou arquivos C# da versão Unity neste projeto.

## Verificações executadas

No Godot 4.6.3, em modo headless:

- Importação do projeto e inicialização da cena sem erros de script.
- **168 verificações de regras/integração aprovadas**, com física, pulo, parede, plataforma, consistência entre 30/60/144 Hz, ataques, recursos, efeitos, IA, missões, selos, checkpoints, ambos os finais, save/backup, documento inválido, importação Java e montagem das telas.
- **41 botões conferidos dentro da área 1280 × 720**, com sinais de seleção de classe/ataque e criação dos seis efeitos sonoros testados.
- **Duas campanhas clássicas concluídas automaticamente**, uma por classe, usando ações normais e uma estratégia determinística. Isso confirma esses roteiros, não todas as estratégias possíveis.
- Comparação das imagens por SHA-256 e dos mapas com a extração do código Java; verificação dos 64 recortes e da integridade do ZIP.

Nos testes de campanha lateral, o personagem é posicionado diretamente nos pontos de interação e os chefes são derrotados por chamadas controladas ao combate. Isso testa regras e desbloqueios; não comprova que todo salto, rota, dificuldade ou combate de chefe tenha sido percorrido naturalmente por uma pessoa.

Para repetir os testes com o executável Godot disponível no terminal:

```text
godot --headless --path . --script res://tests/run_tests.gd
godot --headless --path . --script res://tests/ui_layout.gd
godot --headless --path . --script res://tests/classic_campaign.gd
```

Os testes de save usam arquivos temporários e não alteram a jornada principal.

## Gerar um executável Windows depois

O preset Windows Desktop está incluído. Pelo editor, instale os modelos de exportação correspondentes à versão que você estiver usando e abra **Projeto → Exportar**. O destino configurado é `builds/EcosDoVeu.exe`.

Ainda não foi gerado nem testado um executável Windows nesta entrega. Para jogar no editor com F5, os modelos de exportação não são necessários.

## Links oficiais pesquisados

- Download Windows: https://godotengine.org/download/windows/
- Conceitos de nós e cenas: https://docs.godotengine.org/en/stable/getting_started/step_by_step/nodes_and_scenes.html
- Linguagens e GDScript: https://docs.godotengine.org/en/stable/getting_started/step_by_step/scripting_languages.html
- Primeiro jogo 2D, em português: https://docs.godotengine.org/pt-br/stable/getting_started/first_2d_game/index.html
- Gerenciador/importação de projetos: https://docs.godotengine.org/en/stable/tutorials/editor/project_manager.html
- Desenho 2D por código: https://docs.godotengine.org/en/stable/tutorials/2d/custom_drawing_in_2d.html
- Salvamento: https://docs.godotengine.org/en/stable/tutorials/io/saving_games.html
- Execução por linha de comando: https://docs.godotengine.org/en/stable/tutorials/editor/command_line_tutorial.html
