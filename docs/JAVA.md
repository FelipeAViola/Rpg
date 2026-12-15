# Ecos do Veu — A Guerra dos Treze Selos

RPG academico em Java2D/Swing, integrado ao Trabalho_Rpg. Esta entrega implementa o **primeiro capitulo jogavel**, nao uma campanha concluida de treze chefes. O modo classico permanece acessivel pelo menu principal.

A revisao visual usa tela logica **1280 x 720**, janela redimensionavel com letterbox, atlas do guerreiro, cenario em camadas e HUD compacto. Veja o [relatorio da reformulacao](REFORMA_VISUAL.md) e as [capturas reais](capturas/combate-v2.png).

A primeira entrega incremental **3.0** acrescenta atlas proprio do Mago, conjuracoes sincronizadas, efeitos distintos, retrato e selecao animada para as duas classes. A atualizacao completa ainda esta em desenvolvimento. Veja [implementacao, testes, arquivos e pendencias](ECOS_3_0.md) e a [nova selecao](capturas/selecao-v3.png).

## Executar

Requer **JDK 17 ou superior**. Para o adaptador de controle XInput no Windows, use **JDK 22 ou superior**. Em uma IDE Java, abra `src/Main.java`, inclua `resources` no classpath e use a raiz do repositório como diretório de trabalho. A configuração específica de uma IDE não acompanha esta publicação.

No PowerShell, na raiz do projeto:

```powershell
.\executar.ps1
.\executar.ps1 -Testar
.\executar.ps1 -Testar -Empacotar
```

Para repetir o roteiro grafico: `executar.ps1 -TestarInterface`. Exige desktop ativo, abre uma janela e controla temporariamente mouse/teclado por `Robot`; tambem atualiza as capturas em `docs/capturas`. Os testes normais nao fazem isso.

`./executar.ps1 -TestarCasaVisual` percorre a Casa de Lia com as duas classes e refaz as capturas correspondentes.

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
| 1 / 2 / 3 | Escolher uma resposta no dialogo |
| F11 | Alternar tela cheia |
| Z / X, na pausa | Ajustar separadamente efeitos sonoros / musica |
| V, na pausa | Ligar ou desligar efeitos ambientais |

Os menus suspendem a simulacao. Ao perder o foco da janela o jogo pausa. A dificuldade, os volumes e os efeitos ambientais podem ser alterados na pausa; remapeamento livre ainda nao foi implementado. Essas preferencias de apresentacao valem para a sessao atual. As telas classicas sao mantidas centralizadas em seu tamanho original.

Na primeira casa de Eldoria, use **E** na porta. Dentro da casa, use **E** na cama, no fogão, no caderno, na despensa e na saída. As setas escolhem receitas e ações, **Enter** confirma e **Esc** volta. Você também pode clicar nos menus. A despensa oferece os ingredientes iniciais uma vez por jornada. Para consumir uma refeição guardada, abra o inventário com **I**.

No Windows, controles XInput funcionam com **Java 22 ou superior**. Use o direcional ou analógico esquerdo para andar e navegar, **A** para interagir ou confirmar, **B** para voltar e **Y** para abrir o inventário. O script de execução habilita o acesso nativo da JVM. Ao iniciar pelo IntelliJ ou pelo JAR, use a opção de VM `--enable-native-access=ALL-UNNAMED`. [XInput](https://learn.microsoft.com/en-us/windows/win32/api/xinput/nf-xinput-xinputgetstate) · [API nativa do Java](https://docs.oracle.com/en/java/javase/22/docs/api/java.base/java/lang/foreign/package-summary.html)

## Primeiro capitulo

- Eldoria: Lia oferece o resgate de Tomas; Borin forja uma arma; Mira vende pocoes, cura e recompensa duas ervas lunares. Hospedaria restaura recursos e marca checkpoint.
- Floresta: grupos com ataques espacados, arqueiro, inimigo protegido, criatura veloz, plataformas altas com erva e bau, um precipicio atravessavel e uma fogueira.
- Caverna: Tomas, inimigo conjurador, criatura voadora, arma numa rota elevada, miniboss Sentinela do Eco e a memoria protegida por ele.
- Ruinas: inimigos, atalho para Eldoria, checkpoint e acesso ao santuario.
- Grom 7.0: rig articulado, 11 ataques, três fases (limiares em 65% e 30%), sinais de preparação e núcleo vulnerável. Ao vencer, interaja com o selo para escolher restaurá-lo ou libertar a memória do guardião. Veja a descrição atual em [GROM_7_0_COMBATE.md](GROM_7_0_COMBATE.md).

Para percorrer o capitulo: fale com Lia, visite a floresta e a caverna, resgate Tomas, derrote a Sentinela e recolha a memoria. A passagem das ruinas para o santuario esta livre, sem exigir runas ou a memoria da caverna. Descanse antes da arena e enfrente Grom. Volte a Lia e Mira para entregar as missoes secundarias quando desejar. Os objetos coletados e inimigos derrotados nao fornecem recompensas repetidas.

## Arquitetura e preservacao

A versão da pasta recebida acrescenta `CombateGrom`, animação articulada e sistemas da Casa de Lia. Os relatórios `GROM_7_0_COMBATE.md` e `ECOS_6_0.md` detalham essas entregas posteriores às primeiras revisões descritas abaixo.

- `model`: as classes originais `Personagem`, `Guerreiro`, `Mago`, `Monstro`, `Esqueleto`, `Necromante`, `Demonio`, `Dragao`, `Inventario`, `Item`, `Pocao` e `Arma` permanecem. `GuardiaoRaizes` e um novo subtipo de `Monstro`. `CorpoPlataforma` resolve fisica e colisoes; `RegiaoEldoria` define mapas e encontros por IDs estaveis.
- `controller/GerenciadorJogo`: preserva integralmente o fluxo por turnos. Acrescenta uma sessao de `MundoAcao`, que compoe o mesmo heroi, usa a progressao existente e separa atualizacao de mundo de renderizacao.
- `controller/MundoAcao`: controla combate temporal, hitboxes, IA, projeteis, recursos, interacoes, missoes e checkpoints. O adaptador privado `Impacto` recebe o resultado dos metodos polimorficos originais; o dano so e aplicado ao alvo real na janela ativa ou quando um projetil colide. Isso evita contra-ataques automaticos e gasto de mana duplicado ao atingir grupos.
- `Inventario` e utilizado de verdade: suas pocoes curam o heroi e sao consumidas; sua arma equipada aumenta o dano, sem acumular bonus ao reequipar.
- `persistence/GerenciadorSave`: a classe anteriormente vazia agora valida e grava dados versionados. Nao usa serializacao de objetos Java. Novos setters de restauracao em `Mago` e `Guerreiro` validam recursos para carga e checkpoint, preservando os metodos existentes.
- `view/PainelAventura`: entrada, camera horizontal suavizada e desenho. Timer Swing solicita quadros; a simulacao avanca com passo fixo de 1/120 s e a fisica subdivide o movimento. Colisoes nao dependem da velocidade de pintura.
- `view/PainelInicioEcos`: menu do novo modo, continuar, dificuldade, audio e acesso ao classico. A selecao de classe original e reutilizada.
- `view/util/ArteEcos` e `AudioEcos`: arte procedural articulada e efeitos sonoros sintetizados, sem downloads.
- `view/util/CenarioRaizes`: fundo original, camadas intermediarias, terreno estatico em cache, vegetacao e neblina independentes.
- `view/util/AnimadorPersonagem`: controlador de estados e leitura do atlas; ancora dos pes por quadro e transicoes curtas. A execucao visual segue os tempos do ataque real.
- `view/util/HudAventura`: retrato, barras, temas, habilidades e minimapa; `Viewport` compartilha a transformacao entre desenho e mouse.
- O modo classico e seu inventario textual continuam separados por compatibilidade. Saves novos se referem apenas ao modo lateral. Nao existe conversao de partidas antigas, pois o GerenciadorSave anterior nao tinha implementacao.

## Save e morte

`saves/ecos-do-veu.properties` guarda classe, nome, XP, vida, mana/furia, moedas, arma equipada, itens, fatos de missoes, objetos recolhidos, inimigos derrotados, dificuldade, posicao e checkpoint. Ha salvamento em transicoes, descanso, entregas e escolhas; tambem existe salvar na pausa.

A escrita usa arquivo temporario seguido de troca atomica quando suportada. A ultima versao valida fica em `.bak`. Carga invalida apresenta uma mensagem e preserva a sessao ativa; o backup nao e carregado silenciosamente. Para recupera-lo, copie o `.bak` para o nome original com o jogo fechado.

Morte custa 15% das moedas e permite voltar ao ultimo descanso com vida e mana restauradas. Itens, missoes e recompensas ja obtidas sao preservados. Inimigos derrotados permanecem derrotados neste capitulo para evitar repeticao e exploracao de recompensas.

A mochila reserva espaco para armas de missao. Ao atingir o limite de consumiveis, pocoes dadas como recompensa sao convertidas em 10 moedas; o comerciante interrompe a venda. A forja nao cobra para substituir uma arma que ja seja superior a sua melhoria.

## Testes e limites desta entrega

`ItensInventarioTeste` preserva os testes anteriores. `AcaoTeste` cobre fisica, pulo variavel, coyote time, jump buffering, paredes, plataformas, integracao de itens/armas, janela de dano, projeteis, recursos, esquiva, invulnerabilidade, dificuldade, transicoes, missoes, enigma, checkpoints, saves invalidos, backup, ambos os padroes/fases de Grom e as duas conclusoes do capitulo. Os testes usam arquivos temporarios e nao alteram saves do jogador.

Os testes de roteiro posicionam o personagem nos pontos de interacao e isolam inimigos em alguns testes de acerto; nao substituem uma sessao humana completa para avaliar diversao, dificuldade ou todos os saltos. O fluxo grafico tambem foi exercitado com `Robot` (teclado real). A meta de apresentacao e aproximadamente 60 FPS; ainda nao ha medicao formal em computadores diversos.

Ainda faltam os outros doze chefes e regioes, a conclusao da campanha de treze selos, escalada em escadas, habilidades desbloqueaveis, veneno/sangramento, configuracao livre de teclas, uma paisagem sonora final, mais enigmas e animacoes finais do elenco. Ha fogo e congelamento no primeiro capitulo, alem de trilhas sintetizadas para vila, exploracao, caverna e chefe. O limite atual e nivel 4, reutilizando os limiares do projeto original. Nao e uma versao pronta para comercializacao.

O desenvolvimento seguinte deve expandir os sistemas validados de mapas, encontros, objetivos e chefes, mantendo conteudo novo jogavel antes de anunciar cada regiao. A ordem planejada dos demais confrontos e Tharok, Morghul, Varkhan, Seraphis, Ymir, Nereida, Vaelith, Darius, Azrath, Aetherion, Eco do Protagonista e Malachar. Esses confrontos ainda nao possuem implementacao.

## Recursos e licencas

A arte procedural de `ArteEcos` e os sinais sonoros de `AudioEcos` foram criados neste desenvolvimento, sem imagens ou audios de jogos comerciais. O modo classico e a selecao original ainda utilizam os PNGs preexistentes em `resources/assets`; o repositorio nao informa autores/licencas desses arquivos. Sua procedencia precisa ser documentada ou os recursos substituidos antes de distribuicao comercial. Nenhuma licenca de terceiros foi presumida. Fontes utilizam familias logicas da JVM.

O fundo novo e o atlas do guerreiro estao em `resources/assets/ecos-v2`; foram gerados com a ferramenta integrada imagegen, sem recursos externos de jogos comerciais. [Origem, limitacoes e prompts completos](../resources/assets/ecos-v2/ORIGEM.md). Os demais conjuntos de arte e suas limitações estão relacionados nos [créditos atuais](RECURSOS_E_CREDITOS.md).
