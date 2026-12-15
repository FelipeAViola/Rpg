# Ecos do Veu — A Guerra dos Treze Selos

RPG de ação lateral em Java2D/Swing, com **três capítulos jogáveis**, oito áreas, três chefes principais e a Sentinela do Eco como miniboss. O modo clássico está no menu principal. Leia o [rascunho editável da história](docs/HISTORIA.txt).

O elenco do modo de ação ganhou sprites pintados, e o guerreiro e o mago ganharam novos quadros para o terceiro golpe, o giro e as conjurações de fogo e gelo. As fogueiras e a lanterna de Mira usam luz direta com raios 2D na CPU, bloqueados pelo terreno. Magias e projéteis usam halos em cache. A pausa oferece a opção de desligar efeitos ambientais.

A revisao visual usa tela logica **1280 x 720**, janela redimensionavel com letterbox, atlas do guerreiro, cenario em camadas e HUD compacto. Veja o [relatorio da reformulacao](docs/REFORMA_VISUAL.md) e as [capturas reais](docs/capturas/combate-v2.png).

A primeira entrega incremental **3.0** acrescenta atlas proprio do Mago, conjuracoes sincronizadas, efeitos distintos, retrato e selecao animada para as duas classes. A atualizacao completa ainda esta em desenvolvimento. Veja [implementacao, testes, arquivos e pendencias](docs/ECOS_3_0.md) e a [nova selecao](docs/capturas/selecao-v3.png).

## Executar

Requer **JDK 17 ou superior**, sem bibliotecas externas. O IntelliJ deste computador esta configurado com OpenJDK 27. No IntelliJ, abra `src/Main.java` e clique no triangulo verde ao lado de `main`, ou selecione **Ecos do Veu** na lista de execucao e clique em Run. O modulo `Trabalho_Rpg` inclui `resources` automaticamente; a configuracao compartilhada em `.run` usa a raiz do projeto como diretorio de trabalho. Se o projeto ja estava aberto durante a atualizacao, aguarde a sincronizacao ou reabra o projeto.

No PowerShell, na raiz do projeto:

```powershell
.\executar.ps1
.\executar.ps1 -Testar
.\executar.ps1 -Testar -Empacotar
```

Para repetir o roteiro gráfico, use `executar.ps1 -TestarInterface`. Exige desktop ativo, abre uma janela normal e controla temporariamente mouse/teclado por `Robot`. As capturas ficam em uma nova pasta com data e hora em `out/validacao-robot`. O teste usa um save temporário. Os testes normais executam sem entrada nativa.

O script procura o JDK em `JAVA_HOME`, no PATH e em `%USERPROFILE%/.jdks`. Compila com `--release 17`. `-SomenteCompilar` apenas compila. A demonstracao executavel fica em `out/EcosDoVeu-demo.jar`:

```powershell
java -jar out/EcosDoVeu-demo.jar
```

Se o `java` do PATH for o antigo Java 8, use o `bin/java.exe` do JDK configurado no IntelliJ. Nao e necessario modificar globalmente o Java do computador.

## Controles do modo de acao

| Entrada | Acao |
| --- | --- |
| A / D, esquerda / direita | Andar |
| Espaco | Pular; manter pressionado sobe mais |
| S / baixo + espaco | Descer plataformas atravessaveis |
| Shift | Esquivar ao pressionar; correr ao manter |
| J | Ataque; tres golpes consecutivos aumentam o dano do terceiro |
| F | Ataque forte, com preparação de 300 ms e recuperação maior |
| K | Especial: giro do guerreiro / fogo do mago |
| U | Especial congelante do mago (30 mana) |
| L | Defesa; escudo do guerreiro protege a frente |
| H | Consumir uma pocao de vida |
| R | Meditar como mago (+30 mana, com intervalo) |
| E | Conversar, investigar, descansar, mudar de area |
| I | Inventario: setas e Enter ou clique para usar/equipar |
| O | Diario de missoes |
| M | Mapa das conexoes |
| Esc | Pausa e configuracoes |
| 1 a 5 | Escolher uma resposta no diálogo |
| F11 | Alternar tela cheia |
| Z / X, na pausa | Ajustar separadamente efeitos sonoros / musica |
| V, na pausa | Ligar ou desligar efeitos ambientais |

Os menus suspendem a simulacao. Ao perder o foco da janela o jogo pausa. A dificuldade, os volumes e os efeitos ambientais podem ser alterados na pausa; remapeamento livre ainda nao foi implementado. Essas preferencias de apresentacao valem para a sessao atual. As telas classicas sao mantidas centralizadas em seu tamanho original.

## Controle no Windows

Use um controle reconhecido pelo Windows como XInput. O jogo procura um controle ativo e aceita conexão durante a partida. No menu, use direcional e **A**. Na seleção de classe, esquerda/direita troca a classe e **A** inicia usando o nome exibido. A edição do nome é feita pelo teclado. [Documentação do XInput](https://learn.microsoft.com/en-us/windows/win32/xinput/getting-started-with-xinput).

| Controle | Ação |
| --- | --- |
| Analógico esquerdo / direcional | Andar |
| A / baixo + A | Pular / descer pela plataforma |
| B | Esquivar ao pressionar e correr ao segurar |
| X / RB / RT | Leve / especial / forte do guerreiro ou gelo do mago |
| LT / LS / RS | Defender / usar poção / meditar com o mago |
| Y | Interagir |
| Start / LB / Back / cima | Pausa / inventário / mapa / diário |
| Direcional, A e B | Navegar, confirmar e voltar em diálogos e painéis |

## Campanha

Veja os comportamentos, parâmetros de combate e roteiro de teste em [Jogabilidade](docs/JOGABILIDADE.md).

- Eldoria: Lia oferece o resgate de Tomas; Borin forja uma arma; Mira vende pocoes, cura e recompensa duas ervas lunares. Hospedaria restaura recursos e marca checkpoint.
- Floresta: grupos com ataques espacados, arqueiro, inimigo protegido, criatura veloz, plataformas altas com erva e bau, um precipicio atravessavel e uma fogueira.
- Caverna: Tomas, inimigo conjurador, criatura voadora, arma numa rota elevada, miniboss Sentinela do Eco e a memoria protegida por ele.
- Ruinas: inimigos, atalho para Eldoria, checkpoint e acesso ao santuario.
- Grom defende o primeiro selo com investidas, ondas de choque e raízes precedidas por marcas no chão. A escolha no selo abre a passagem aos canais.
- Nos Canais do Sino, procure o baú nas plataformas e descanse antes do Campanário. Véspera usa uma lança para cruzar o salão e toca ondas de choque que mudam na segunda fase. Examine o segundo selo para liberar o Arquivo.
- No Arquivo do Breu, leia a inscrição e descanse na última lanterna. O Arquivista usa leques de projéteis e colunas de tinta que marcam o chão. O livro no fim do caminho encerra a jornada com dois desfechos.
- Borin e Mira oferecem histórias e dicas que acompanham o progresso. A caverna e suas missões podem ser visitadas por quem quiser descobrir mais sobre o juramento.

Para percorrer o capitulo: fale com Lia, visite a floresta e a caverna, resgate Tomas, derrote a Sentinela e recolha a memoria. A passagem das ruinas para o santuario esta livre, sem exigir runas ou a memoria da caverna. Descanse antes da arena e enfrente Grom. Volte a Lia e Mira para entregar as missoes secundarias quando desejar. Os objetos coletados e inimigos derrotados nao fornecem recompensas repetidas.

## Arquitetura e preservacao

- `model`: as classes originais `Personagem`, `Guerreiro`, `Mago`, `Monstro`, `Esqueleto`, `Necromante`, `Demonio`, `Dragao`, `Inventario`, `Item`, `Pocao` e `Arma` permanecem. `GuardiaoRaizes` e um novo subtipo de `Monstro`. `CorpoPlataforma` resolve fisica e colisoes; `RegiaoEldoria` define mapas e encontros por IDs estaveis.
- `controller/GerenciadorJogo`: preserva integralmente o fluxo por turnos. Acrescenta uma sessao de `MundoAcao`, que compoe o mesmo heroi, usa a progressao existente e separa atualizacao de mundo de renderizacao.
- `controller/MundoAcao`: controla combate temporal, hitboxes, IA, projeteis, recursos, interacoes, missoes e checkpoints. O adaptador privado `Impacto` recebe o resultado dos metodos polimorficos originais; o dano so e aplicado ao alvo real na janela ativa ou quando um projetil colide. Isso evita contra-ataques automaticos e gasto de mana duplicado ao atingir grupos.
- `Inventario` e utilizado de verdade: suas pocoes curam o heroi e sao consumidas; sua arma equipada aumenta o dano, sem acumular bonus ao reequipar.
- `persistence/GerenciadorSave`: a classe anteriormente vazia agora valida e grava dados versionados. Nao usa serializacao de objetos Java. Novos setters de restauracao em `Mago` e `Guerreiro` validam recursos para carga e checkpoint, preservando os metodos existentes.
- `view/PainelAventura`: entrada, camera horizontal suavizada e desenho. Timer Swing solicita quadros; a simulacao avanca com passo fixo de 1/120 s e a fisica subdivide o movimento. Colisoes nao dependem da velocidade de pintura.
- `view/PainelInicioEcos`: menu do novo modo, continuar, dificuldade, audio e acesso ao classico. A selecao de classe original e reutilizada.
- `view/util/ElencoEcos`, `ArteEcos` e `AudioEcos`: sprites pintados, elementos procedurais e áudio sintetizado.
- `view/util/LuzEcos`: máscaras de luz fixa calculadas e reutilizadas, com halos dinâmicos para o combate.
- `view/util/ControleXInput`: leitura fora da thread de desenho. No Windows, usa um processo auxiliar do PowerShell que lê a biblioteca XInput do sistema.
- `view/util/CenarioRaizes`: fundo original, camadas intermediarias, terreno estatico em cache, vegetacao e neblina independentes.
- `view/util/AnimadorPersonagem`: controlador de estados e leitura do atlas; ancora dos pes por quadro e transicoes curtas. A execucao visual segue os tempos do ataque real.
- `view/util/HudAventura`: retrato, barras, temas, habilidades e minimapa; `Viewport` compartilha a transformacao entre desenho e mouse.
- O modo classico e seu inventario textual continuam separados por compatibilidade. Saves novos se referem apenas ao modo lateral. Nao existe conversao de partidas antigas, pois o GerenciadorSave anterior nao tinha implementacao.

## Save e morte

`saves/ecos-do-veu.properties` guarda classe, nome, XP, vida, mana/furia, moedas, arma equipada, itens, fatos de missoes, objetos recolhidos, inimigos derrotados, dificuldade, posicao e checkpoint. Ha salvamento em transicoes, descanso, entregas e escolhas; tambem existe salvar na pausa.

A escrita usa arquivo temporario seguido de troca atomica quando suportada. A ultima versao valida fica em `.bak`. Carga invalida apresenta uma mensagem e preserva a sessao ativa; o backup nao e carregado silenciosamente. Para recupera-lo, copie o `.bak` para o nome original com o jogo fechado.

Morte custa 15% das moedas e permite voltar ao último descanso com vida e mana restauradas. Itens, missões e encontros derrotados são preservados. Um save concluído na versão anterior agora retoma a aventura com a escolha de Grom registrada e o caminho aos canais aberto.

A mochila reserva espaco para armas de missao. Ao atingir o limite de consumiveis, pocoes dadas como recompensa sao convertidas em 10 moedas; o comerciante interrompe a venda. A forja nao cobra para substituir uma arma que ja seja superior a sua melhoria.

## Testes e limites desta entrega

`ItensInventarioTeste` preserva os testes anteriores. `AcaoTeste` cobre fisica, pulo variavel, coyote time, jump buffering, paredes, plataformas, integracao de itens/armas, janela de dano, projeteis, recursos, esquiva, invulnerabilidade, dificuldade, transicoes, missoes, enigma, checkpoints, saves invalidos, backup, ambos os padroes/fases de Grom e as duas conclusoes do capitulo. Os testes usam arquivos temporarios e nao alteram saves do jogador.

Os testes de roteiro posicionam o personagem nos pontos de interacao e isolam inimigos em alguns testes de acerto; nao substituem uma sessao humana completa para avaliar diversao, dificuldade ou todos os saltos. O fluxo grafico tambem foi exercitado com `Robot` (teclado real). A meta de apresentacao e aproximadamente 60 FPS; ainda nao ha medicao formal em computadores diversos.

Os três capítulos formam um arco completo. A expansão dos dez selos restantes fica em aberto no epílogo. O limite de progressão é o nível 4 e as trilhas são sintetizadas.

## Recursos e licencas

A arte procedural de `ArteEcos` e os sinais sonoros de `AudioEcos` foram criados neste desenvolvimento, sem imagens ou audios de jogos comerciais. O modo classico e a selecao original ainda utilizam os PNGs preexistentes em `resources/assets`; o repositorio nao informa autores/licencas desses arquivos. Sua procedencia precisa ser documentada ou os recursos substituidos antes de distribuicao comercial. Nenhuma licenca de terceiros foi presumida. Fontes utilizam familias logicas da JVM.

Os atlas base e o fundo da floresta estão em `resources/assets/ecos-v2`. Os novos sprites, poses de ataque e fundos estão em `resources/assets/ecos-v4`. [Origem dos recursos base](resources/assets/ecos-v2/ORIGEM.md) e [prompts dos novos recursos](resources/assets/ecos-v4/ORIGEM.md).
