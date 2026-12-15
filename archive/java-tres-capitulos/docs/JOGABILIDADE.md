# Primeira etapa de jogabilidade

O modo de ação usa plataforma lateral. A simulação está em `controller/MundoAcao`, o teclado e o controle em `view/PainelAventura`, e o movimento e as colisões em `model/CorpoPlataforma`. `AnimadorPersonagem` anima o herói, `ElencoEcos` apresenta os inimigos e `EfeitosMagia` desenha conjurações e projéteis. O ponto de entrada é `Main`, que abre `TelaPrincipal` pelo Swing.

Antes das alterações, a branch era `main` com alterações locais e diversos arquivos sem rastreamento, incluindo o modo de ação. Foram consultados o README, o script de compilação, os módulos do IntelliJ e os testes. A busca nas pastas do projeto e nos diretórios ancestrais encontrou zero arquivos AGENTS.md. As alterações existentes foram mantidas. O trabalho continuou na branch atual.

## Controles

| Entrada | Ação |
| --- | --- |
| A/D ou esquerda/direita | Andar, com aceleração rápida e frenagem ao soltar |
| Espaço | Salto com altura variável, tolerância na borda e pedido antecipado |
| S/baixo + Espaço | Descer por plataforma atravessável |
| J | Ataque leve. Três novos pressionamentos formam a sequência |
| F | Ataque forte de maior preparação, dano e recuperação |
| K | Especial da classe, com seus custos de mana ou fúria |
| U | Gelo do mago, com custo de mana |
| Shift | Dash ao pressionar, corrida ao manter |
| L | Defesa |
| E, H, R | Interagir, poção, meditação do mago |
| I, O, M, Esc | Inventário, diário, mapa, pausa |
| F11 | Tela cheia |

No controle, X é leve, RB é especial, B faz dash e LT defende. RT executa forte do guerreiro ou gelo do mago. O forte do mago fica em F nesta etapa. Os demais comandos de controle seguem a ajuda existente.

Pausar ou perder foco limpa movimento e pedido de ataque pendente. Teclas mantidas ficam bloqueadas até serem soltas. O retorno à janela mantém a pausa. Os testes de entrada Swing verificam a repetição de J, a tecla F e o callback de perda de foco.

## Combate e resposta

Leve, forte e especial possuem preparação, execução e recuperação. O comando antecipado ocupa uma única posição por até 100 ms. Um comando durante a preparação expira se o golpe ainda estiver longe de terminar. Segurar J executa um golpe. Cada novo golpe da sequência exige soltar e pressionar novamente.

O guerreiro usa uma área voltada para a frente, com alvos registrados por execução. Um mesmo golpe pode atingir vários inimigos, cada um uma vez. O mago mantém projéteis, mana e efeitos elementais. O forte usa o ataque básico da classe como cálculo inicial e multiplica seu dano. As habilidades K/U mantêm os contratos e custos originais.

Golpes e projéteis verificam obstáculos sólidos. Plataformas atravessáveis permitem passagem dos ataques. O giro especial do guerreiro agora verifica a frente do personagem. O buffer congela durante a curta pausa de impacto, acompanhando o tempo da simulação.

O empurrão passa por colisões. O atordoamento tem duração limitada e uma proteção posterior que impede renovar o bloqueio a cada acerto. A queimadura causa dano periódico sem gerar novos atordoamentos. Chefes recebem um quarto do empurrão normal. A reação do herói usa o mesmo corpo e a invulnerabilidade de dano já existente.

## Inimigos

Os estados são patrulha, perseguição, preparação, ataque, recuperação, atordoamento e morte. A orientação fica travada durante o golpe anunciado. Inimigos comuns verificam direção, alcance e obstáculos ao atacar. Chefes mantêm seus padrões próprios de ondas, colunas e investidas.

A IA produz velocidade desejada e pedidos de salto. Herói e inimigos compartilham aceleração, frenagem, gravidade, salto e colisões. O antigo inimigo alado agora também cai e salta pela física comum. Suas asas seguem como característica visual.

Ao entrar no alcance, o inimigo espera mesmo durante a recarga. Uma margem de 24 unidades evita alternância constante entre andar e parar. Antes de saltar sobre uma parede baixa, vão ou em direção a uma plataforma elevada, a IA simula a trajetória com a física real e exige pouso válido mais perto do destino. A patrulha pode inverter direção diante de uma rota inviável. A navegação é local, baseada nos blocos, e caminhos que exigem grandes desvios ainda precisam de uma etapa de navegação por várias plataformas.

## Parâmetros

Os principais ajustes ficam em `src/model/AjustesJogabilidade.java`.

| Parâmetro | Valor inicial |
| --- | --- |
| Passo da simulação | 1/120 s |
| Aceleração / frenagem | 4200 / 6000 unidades/s² |
| Controle aéreo | 85% da aceleração |
| Buffer de ataque | 0,10 s |
| Intervalo entre golpes do combo | 0,75 s após o fim do golpe |
| Leve, preparação / fim ativo / duração | 0,12 / 0,30 / 0,42 s |
| Forte, preparação / fim ativo / duração | 0,30 / 0,43 / 0,83 s |
| Multiplicador do forte | 1,75 |
| Alcance leve / forte | 84 / 112 unidades |
| Dash, duração / recarga / invulnerabilidade | 0,17 / 0,55 / 0,07 s |
| Velocidade do dash, guerreiro / mago | 640 / 720 unidades/s |
| Atordoamento leve / forte | 0,14 / 0,23 s |
| Proteção após atordoamento | 0,65 s |
| Empurrão leve / forte | 150 / 260 unidades/s |
| Reação do herói | 0,13 s |
| Margem de parada da IA | 24 unidades |
| Execução / recarga do inimigo comum | 0,16 / 0,68 s |
| Recarga do pedido de salto da IA | 0,60 s |

A conjuração básica do mago mantém 0,14 s de preparação. Os especiais mantêm duração de 0,62 s e o terceiro leve dura 0,50 s. Os tempos e padrões específicos de chefes continuam em `MundoAcao`. Gravidade, velocidade do salto e tolerâncias estão em `CorpoPlataforma`.

## Animação

As poses extras existentes são usadas na preparação, execução e recuperação do forte. O círculo de carga precede o impacto. Cortes, partículas e pausas curtas de impacto usam o relógio da simulação. As áreas reais dos golpes pertencem ao controlador.

O elenco de inimigos dispõe de uma imagem por tipo. Faltam quadros próprios de caminhada, salto, ataque e recebimento de dano. Nesta etapa, as imagens recebem inclinação, oscilação, recuo e arco procedural para representar os estados. Os atlas do herói oferecem poses adicionais, mas ainda há poucos quadros de transição.

## Validação executada

Situação inicial com `executar.ps1 -Testar` passou em 218 verificações.

Após a implementação, `executar.ps1 -Testar -Empacotar` compilou com `javac --release 17`, gerou bytecode versão 61 e passou nas seguintes suítes.

| Suíte | Verificações |
| --- | --- |
| ItensInventarioTeste | 42 |
| AcaoTeste | 67 |
| ApresentacaoTeste | 24 |
| MagoVisualTeste | 85 |
| JogabilidadeTeste | 36 |

`JogabilidadeTeste` cobre dano único em vários alvos, direção, alcance, obstáculos para golpe e projétil, fases do forte, sequência de três comandos, aceitação e expiração do buffer, dash contra paredes, recarga, duração de invulnerabilidade, empurrão contra paredes, atordoamento e proteção, perseguição e parada, retaguarda, salto sobre obstáculo baixo e equivalência da simulação a 30, 60 e 144 Hz.

`JogabilidadeInterfaceTeste` passou usando o mapa de ações Swing em uma janela de teste. Verificou tecla mantida, forte, limpeza no callback de perda de foco e necessidade de soltar uma tecla antes de voltar a andar. A imagem de preparação foi gerada em `out/validacao-jogabilidade/forte-preparacao.png`.

O roteiro `InterfaceVisualTeste` foi corrigido e passou com mouse e teclado nativos, observando 35 estados da interface. O histórico da falha anterior e os resultados da jornada curta estão registrados abaixo. A avaliação humana de uma campanha completa continua no roteiro manual.

Os testes usaram o JDK 27 instalado para compilar e executar com alvo Java 17. O pacote executável é `out/EcosDoVeu-demo.jar`. A configuração compartilhada “Jogo” aponta para `Main` nas duas formas de abrir o projeto. O módulo externo ganhou a pasta de recursos para carregar os sprites atuais.

O pacote atualizado foi aberto por `javaw -jar`, exibiu “Ecos do Veu - A Guerra dos Treze Selos” e encerrou pelo fechamento normal da janela. A execução diretamente pelo botão Run do IntelliJ ainda precisa da conferência manual.

## Continuação da validação Robot em 17/11/2026

A branch inicial ainda era `main`. A branch solicitada foi criada como `jogabilidade/combate-dinamico`, levando todas as alterações locais existentes. Esta continuação alterou `tests/InterfaceVisualTeste.java`, `tests/JogabilidadeInterfaceTeste.java`, `executar.ps1`, o binding de teclado em `src/view/PainelAventura.java`, `README.md` e este relatório, além das novas capturas. Nenhum commit ou push foi feito.

### Causa e correção

O diagnóstico comparou o estado Swing, eventos AWT recebidos e captura real do desktop. Na execução direta pelo executor de comandos, o Swing informava janela focada e menu visível, mas a captura do desktop mostrava o IntelliJ. Nenhum clique ou Enter do Robot chegava à janela do jogo. A captura anterior feita por `paint` mostrava o menu porque desenhava os componentes fora da tela.

O mesmo diagnóstico, iniciado com `Start-Process -WindowStyle Normal`, recebeu o clique na posição calculada, focou o campo de nome e iniciou a jornada pelo Enter. A causa foi a apresentação nativa oculta herdada do executor. Coordenadas, escala de 150% e fluxo dos menus funcionaram nessa comparação.

O script gráfico agora solicita janela normal, guarda stdout/stderr em `out/robot-saida.log` e `out/robot-erro.log` e verifica o código de saída. O handle do processo fica aberto durante a espera para o PowerShell recuperar corretamente esse código. A execução sem desktop, forçada com `-Djava.awt.headless=true`, retornou 1 como esperado.

O roteiro espera a tela de criação, o foco no campo, a jornada criada e o foco na aventura antes de avançar. As ações Robot aguardam confirmação de recebimento dos eventos AWT. Cada movimento ou fase de combate tem uma condição de estado e prazo máximo. Durante a revisão, `Robot.waitForIdle` ficou esperando a fila de uma interface com timers contínuos, confirmado pelo stack da thread principal. Essa chamada foi substituída pela confirmação dos eventos. A consulta periódica a cada 15 ms serve para observar estados.

A jornada também revelou um binding incompleto do Shift físico. O Windows envia o próprio Shift com o modificador Shift ativo, enquanto o mapa anterior só cadastrava a versão sem modificador. Foram registrados os eventos com Shift para pressionar e soltar, incluindo movimento enquanto ele está mantido. O teste Swing adicional cobre esses bindings.

### Execuções e observações

O comando `executar.ps1 -Testar -TestarInterface -Empacotar` terminou com código 0. As 254 verificações de lógica e apresentação passaram, o Robot confirmou 35 estados e o JAR foi atualizado. O roteiro Robot foi repetido após ajustar a captura do dash para o intervalo posterior à invulnerabilidade e passou novamente com 35 estados. `JogabilidadeInterfaceTeste` também passou com a regressão do Shift.

A jornada começou pelo clique em Nova Jornada, criação pelo campo de nome e três páginas da introdução. O herói andou pela vila, executou três leves com novos pressionamentos de J, forte em F e dash em Shift. Depois correu até a placa e entrou naturalmente na floresta com E. O teste usou os timers normais e entrada nativa durante o percurso. O save foi direcionado a uma pasta temporária antes da exploração.

Na floresta, o primeiro inimigo perseguiu o herói, parou e entrou em preparação a 83,5–83,6 unidades. O ataque do herói causou 27 de dano, deixando o inimigo com 13/40 de vida. O teste retomou a exploração pelo clique em Continuar após redimensionar para 960 × 650 e alternou F11 para entrar e sair da tela cheia.

As capturas foram inspecionadas visualmente. O quadro de movimento mostra a pose de caminhada e orientação para a direita. O forte tem poses diferentes de preparação e execução. O dash mostra o personagem abaixado e partículas próximas ao chão. No impacto, aparecem arco do golpe, número de dano e barra de vida reduzida do inimigo. O redimensionamento mantém a cena enquadrada com letterbox e a interface visível.

Os dados de alcance, dano e fases foram verificados automaticamente. A inspeção visual foi feita nas capturas estáticas destes momentos. Ritmo percebido durante uma campanha completa, balanceamento dos chefes e controle físico continuam para avaliação manual.

### Capturas

Cada execução cria uma pasta em `out/validacao-robot/AAAAmmdd-HHmmss`. Os quadros curtos são desenhados no EDT assim que a condição da fase é observada. A imagem `01-desktop.png` usa captura real do Robot e confirmou a janela do jogo à frente do IntelliJ. Os demais PNGs registram o conteúdo da janela.

As imagens selecionadas da execução final e seu log foram preservados em `docs/capturas/jogabilidade-robot-20261117-222722`.

- [Movimento](capturas/jogabilidade-robot-20261117-222722/02-movimento.png).
- [Terceiro leve](capturas/jogabilidade-robot-20261117-222722/03-leve-3.png).
- [Preparação do forte](capturas/jogabilidade-robot-20261117-222722/04-forte-preparacao.png) e [execução](capturas/jogabilidade-robot-20261117-222722/05-forte-execucao.png).
- [Dash](capturas/jogabilidade-robot-20261117-222722/06-dash.png).
- [Aproximação](capturas/jogabilidade-robot-20261117-222722/07-perseguicao.png) e [preparação do inimigo](capturas/jogabilidade-robot-20261117-222722/08-inimigo-preparacao.png).
- [Impacto de 27 de dano](capturas/jogabilidade-robot-20261117-222722/09-impacto.png).
- [Janela redimensionada](capturas/jogabilidade-robot-20261117-222722/10-redimensionamento.png).
- [Log da execução](capturas/jogabilidade-robot-20261117-222722/resultado.txt).

## Roteiro manual

1. Execute `powershell -ExecutionPolicy Bypass -File .\executar.ps1` ou a configuração “Jogo”. Crie um guerreiro e avance a introdução.
2. Ande, solte e inverta direção. Pule com toque curto e depois mantendo Espaço. Desça uma plataforma usando baixo + Espaço.
3. Segure D, pause, solte D e retome. Repita alternando para outra janela enquanto anda. Confira que é preciso um novo comando para se mover.
4. Na floresta, segure J e observe um único ataque. Solte e dê três toques consecutivos. Experimente o segundo toque no fim da recuperação e depois cedo demais.
5. Use F. Observe a carga de 300 ms, o golpe e a recuperação. Compare com J e use um ataque voltado para longe do inimigo.
6. Use Shift perto de uma parede e após atingir o limite do mapa. Confira o bloqueio e a recarga. Observe que o dash continua depois da breve invulnerabilidade.
7. Atraia inimigos até seu alcance e observe a parada antes do ataque. Passe para trás durante a preparação. Leve um inimigo até um obstáculo baixo e observe o salto físico.
8. Empurre um inimigo contra uma parede. Confira que ele retoma ações e que golpes sucessivos não renovam o atordoamento continuamente.
9. Repita com mago, verificando projéteis contra obstáculos, F, fogo, gelo, gasto de mana e meditação.
10. Use poções, equipe arma, conclua uma missão, descanse, salve e carregue. Prossiga pelos chefes e confira o progresso.

## Arquivos desta etapa

- `src/model/AjustesJogabilidade.java` e `CorpoPlataforma.java`.
- `src/controller/MundoAcao.java`.
- `src/view/PainelAventura.java`.
- `src/view/util/AnimadorPersonagem.java`, `ElencoEcos.java`, `EfeitosMagia.java` e `HudAventura.java`.
- `tests/JogabilidadeTeste.java`, `JogabilidadeInterfaceTeste.java` e o instante do comando antecipado em `ApresentacaoTeste.java`, ajustado ao buffer de 100 ms.
- `executar.ps1`, `README.md`, este relatório e `.run/Jogo.run.xml`.
- Na pasta externa, `Trabalho_Rpg_A&F.iml` e `.run/Jogo.run.xml`.
