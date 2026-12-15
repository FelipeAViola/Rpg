# Ecos do Véu — primeira migração para Unity 6

Adaptado do ZIP `Trabalho_Rpg_Java.zip` enviado em 18/11/2026. A referência desta entrega é **Ecos do Véu — A Guerra dos Treze Selos**, a versão de ação lateral. A descrição anterior de um RPG com PostgreSQL não corresponde à versão presente neste ZIP. Este jogo usa arquivos de progresso locais.

## Abrir no projeto que você já criou

1. Pare o **Play** da Unity pelo botão quadrado no alto.
2. Extraia o ZIP desta entrega.
3. Copie a pasta **EcosDoVeuUnity** inteira para a pasta **Assets** do projeto Unity. Não coloque dentro de RPG2DStarter. A estrutura deve ser `Assets/EcosDoVeuUnity/Runtime`, `Editor` e `Resources`.
4. Volte à Unity e aguarde terminar de importar/compilar.
5. No menu superior, escolha **Ecos do Veu → 1 - Preparar e abrir o jogo**. Se a cena atual tiver alterações, salve quando a Unity perguntar.
6. O comando configura as imagens, verifica regras e recursos e cria uma cena nova. Quando aparecer a confirmação, clique em **OK → Play → aba Game**.
7. Escolha **Nova jornada**, Guerreiro ou Mago e clique em **Iniciar jornada**. Clique em Continuar para percorrer o prólogo. Clique dentro de Game para o teclado funcionar.

O jogo é desenhado por código na aba **Game** durante o Play. A aba **Scene** não contém os personagens e plataformas como GameObjects individuais. Isso é esperado nesta adaptação. A simulação de plataforma foi portada para C# e utiliza as coordenadas originais; não depende do Rigidbody2D da base anterior.

A cena anterior não é apagada. A cada execução do comando é criado um nome de cena novo. A nova cena fica primeiro na lista de build, preservando as outras entradas. Para voltar a outro projeto/cena, abra o arquivo correspondente em Assets.

## O que foi adaptado

- Oito áreas, 44 blocos de terreno/plataformas, 35 pontos de interação e 18 encontros extraídos do código Java com os mesmos IDs e coordenadas.
- Artes originais, os 64 quadros dos atlas base, poses extras de ataque e fundos de floresta, Campanário e Arquivo.
- Guerreiro e Mago, atributos base, níveis 1–4 e limiares de XP 30/80/130.
- Movimento lateral, aceleração, pulo variável, tolerância de borda, antecipação de salto, descida de plataforma, corrida e esquiva.
- Leve em três golpes, forte, especial, arcano/fogo/gelo, mana/fúria, defesa, energia, poções e meditação.
- Perseguição e preparação de inimigos, ataques à distância, escudo, lentidão, queimadura, empurrão e padrões/fases dos três chefes.
- NPCs, lojas, forja, resgate de Tomas, ervas, baús, atalhos, checkpoints e escolhas dos selos/finais.
- Menu, seleção de classe, prólogo, HUD, inventário, diário, conexões de mapas, pausa e tela de morte.
- Save Unity separado e importador opcional de saves Java v1. Arquivo Java nunca é modificado.

## Diferenças e limites explícitos

Esta é uma **primeira adaptação**, não uma conversão automática com equivalência integral já comprovada.

- O modo clássico por turnos ainda não foi migrado.
- Cenário e interface foram reimplementados em desenho 2D por código. Não têm todos os detalhes, sombras, camadas, transições e efeitos do renderizador Java.
- A iluminação com raios 2D e a trilha sintetizada original ainda não foram portadas. Há efeitos sonoros simples sintetizados em C#.
- Os diálogos conservam o roteiro e decisões, com alguns textos abreviados.
- O teclado e o mouse atendem a todos os menus. Há um adaptador parcial para gamepads reconhecidos pelo Input System, para movimento e ações; navegação completa dos painéis/remapeamento ainda não foi concluída. Nenhum controle físico foi testado.
- Configurações de volume/dificuldade/efeitos de apresentação são da sessão, exceto dificuldade registrada no save da campanha.
- O enquadramento/escala e a apresentação dos NPCs diferem do Java. Os atlas e imagens não foram redesenhados.
- A portabilidade deste primeiro pacote é desktop. Não inclui controles de toque nem testes em celular/Web.

## Validação desta entrega

Executado neste ambiente:

- Análise sintática dos cinco arquivos C# com parser tree-sitter.
- Conferência de quantidades/IDs e igualdade dos números da geometria extraída do Java.
- Conferência de limites dos 64 recortes e âncoras dos atlas.
- Comparação SHA-256 das imagens copiadas com as imagens do ZIP original.
- Conferência de caminhos de recursos e integridade do ZIP final.

**Não havia Unity nem compilador C# disponível neste ambiente. O pacote não foi compilado nem executado em Play aqui.** Não há afirmação de equivalência visual, de campanha completa testada nem de balanceamento validado.

O comando de preparação executa verificações de física, salto, poções, classes, níveis, restauração e rejeição de progresso inconsistente dentro da Unity. Também é possível executá-las em **Ecos do Veu → 3 - Verificar regras e recursos**. Elas foram incluídas, mas ainda não executadas nesta entrega.

Roteiro de aceitação no seu editor:

1. Criar a cena e abrir o menu no Play sem erros vermelhos na Console.
2. Iniciar com cada classe; andar, pular, soltar o salto, descer plataformas e esquivar contra obstáculos.
3. Confirmar colisões, dano único por golpe, combo, forte, projéteis, mana/fúria, defesa e poções.
4. Pausar enquanto anda, soltar teclas e retomar; testar perda de foco.
5. Completar NPCs/missões, mudar de área, descansar, salvar e continuar.
6. Jogar contra Grom, Véspera e Arquivista e testar as escolhas finais.
7. Importar uma cópia de um save Java, continuar e conferir local, itens e progresso.

## Importar seu progresso Java (opcional)

1. Pare o Play.
2. Use **Ecos do Veu → 2 - Importar save do Java (opcional)**.
3. Selecione o arquivo `saves/ecos-do-veu.properties` dentro do projeto Java que você utiliza.
4. O documento é validado antes da gravação. Se já houver save Unity, a interface pergunta se deseja substituí-lo.
5. Entre no Play e escolha **Continuar jornada**.

O importador aceita o formato v1 gerado por `Properties.store` do projeto recebido, com escapes Unicode. Ele não é um importador genérico de qualquer arquivo properties: linhas com continuação manual não são suportadas. Documentos inválidos são recusados e não alteram a partida ativa.

O progresso Unity é salvo em `Application.persistentDataPath/EcosDoVeuUnity/campanha.json`, com backup `.bak` do último documento válido. O caminho exato é registrado na Console ao preparar a cena. Nenhum save pessoal do ZIP foi incluído no pacote de distribuição.

## Controles

| Entrada | Ação |
| --- | --- |
| A/D ou setas laterais | Andar |
| Espaço | Pular; segurar aumenta a altura |
| S/baixo + Espaço | Descer plataforma |
| Shift | Esquivar ao pressionar; correr mantendo |
| J | Leve; três novos pressionamentos formam o combo |
| F | Forte |
| K | Especial da classe |
| U | Gelo do Mago |
| L | Defender |
| E | Interagir |
| H | Poção |
| R | Meditar como Mago |
| I / O / M | Inventário / diário / mapa |
| Esc | Abrir/fechar painel de pausa |
| 1 a 5 | Opção de diálogo |
| Enter | Próximo trecho / primeira resposta / renascer |
| F5 | Salvar durante exploração |
| F11 | Tela cheia |

## Continuar pelo VS Code

Abra a pasta completa do projeto Unity no VS Code, a pasta que contém **Assets**, **Packages** e **ProjectSettings**. Edite e salve os arquivos abaixo; a Unity recompila automaticamente.

| Arquivo | Função |
| --- | --- |
| `Runtime/EcosModel.cs` | Estruturas, corpo de plataforma, inimigos, itens e documento de save |
| `Runtime/EcosCampaign.cs` | Campanha, combate, IA, interações, missões e progressão |
| `Runtime/EcosSaveStore.cs` | Validação, save Unity e leitura do save Java |
| `Runtime/EcosGame.cs` | Entrada, renderização 2D, telas e efeitos sonoros |
| `Editor/EcosSetup.cs` | Criação da cena, configuração das texturas e verificações |
| `Resources/Ecos/Data/Maps.json` | Mapas extraídos de RegiaoEldoria.java |
| `Resources/Ecos/Data/Atlases.json` | Recortes e âncoras das animações |
| `Resources/Ecos/Data/Historia.txt` | Texto da história original |
| `Resources/Ecos/Art/` | Imagens originais e documentos de origem |

Os comentários e namespaces separam a versão Unity da base RPG2DStarter. Nenhuma credencial, banco PostgreSQL, Java, PowerShell XInput ou instalação adicional de biblioteca é necessária para a adaptação.
