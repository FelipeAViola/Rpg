# Reformulacao visual — primeiro conjunto jogavel

## Diagnostico e escopo

O repositorio tinha um capitulo lateral funcional em Swing/Java2D, cinco mapas conectados, combate com janela ativa, classes originais integradas, missoes, Grom e save validado. Os problemas predominantes eram personagens geometricos, poucos estados visuais, plataformas planas, HUD grande e janela fixa 960x600.

O video e a imagem citados no pedido nao foram recebidos. A referencia para comparacao foi a versao anterior executada localmente, junto com a descricao artistica escrita. Nao foi feita analise de anexos ausentes.

Esta revisao concentra as fases B–G no capitulo existente. Nao implementa a campanha restante, nem declara que a arte provisoria equivale a uma referencia profissional.

## Alteracoes verificaveis

- Tela logica 1280x720. `Viewport` preserva 16:9, produz barras em janelas de outra proporcao e converte o mouse pela mesma transformacao. F11 alterna tela cheia sem destruir a janela e seus recursos.
- Camada distante original com floresta, luar e ruinas. Arvores intermediarias cacheadas usam velocidade parallax diferente; o terreno jogavel, os arcos, o primeiro plano, os vaga-lumes e a neblina sao camadas separadas. Colisoes permanecem nos mapas reais.
- Terrenos com pedra, musgo, lianas e raizes. A parte estatica e rasterizada uma vez por mapa; apenas o trecho visivel e desenhado. Efeitos ambientais podem ser desligados na pausa com V, mantendo sinais de combate visiveis.
- Atlas original do guerreiro em 32 celulas. Estados visuais cobrem repouso, locomocao, salto/subida/queda, aterrissagem, esquiva, defesa, golpes, dano e morte. Quadros de ataque seguem preparacao, execucao e recuperacao da simulacao. Pes ancorados por alpha e transicoes breves reduzem saltos entre poses.
- Aceleracao e desaceleracao curtas, controle no ar e resposta mais leve do mago. A fisica mantem o pulo variavel e agora permite configurar as tolerancias de borda e antecipacao.
- Janela para registrar o proximo golpe do combo durante a recuperacao. Segundo e terceiro ataques usam quadros diferentes. O terceiro golpe mantem o bonus existente; vida, mana, furia e progressao nao foram reequilibradas arbitrariamente.
- Corte de energia azul sincronizado com a janela ativa, particulas, numeros de dano, hitstop curto, tremor discreto e flash recortado no desenho do inimigo. Recuo respeita a fisica; dano nao bloqueado interrompe o ataque do jogador. Cada alvo continua recebendo um unico acerto por golpe.
- Esqueletos com costelas, articulacoes, arco ou escudo; criaturas velozes e voadoras possuem silhuetas proprias. Grom recebeu corpo com casca e raizes, nucleo luminoso, bracos de preparacao e proporcao maior com hurtbox aumentada de forma correspondente. Seus dois padroes e fases continuam reais.
- HUD com retrato, moldura tematica, barras menores, atalhos de habilidades, quantidade real de pocoes, recarga de esquiva e minimapa de terreno, jogador, interacoes e inimigos vivos. Objetivo e local mantem posicoes constantes. Controles completos ficam principalmente na pausa.
- Trilhas sintetizadas originais distintas para vila, exploracao, caverna e chefe, com volumes separados de musica e efeitos. Ha sons distintos para pulo, aterrissagem, magia, espada e menus. A fila de efeitos continua limitada para evitar acumulacao. Sem dispositivo de audio, o jogo continua funcionando.

## Arquivos desta revisao

| Arquivo | Responsabilidade |
| --- | --- |
| `src/view/util/CenarioRaizes.java` | Camadas e cache de terreno |
| `src/view/util/AnimadorPersonagem.java` | Estados, quadros e ancoragem |
| `src/view/util/HudAventura.java` | HUD, temas e minimapa |
| `src/view/util/Viewport.java` | Coordenadas logicas e mouse |
| `src/view/util/ArteEcos.java` | Arte procedural dos demais personagens e Grom |
| `src/view/util/AudioEcos.java` | Sintese, trilhas, volumes e encerramento |
| `src/view/PainelAventura.java` | Integracao dos renderizadores, controles e camera |
| `src/view/TelaPrincipal.java` | Redimensionamento, F11 e telas legadas centralizadas |
| `src/view/PainelInicioEcos.java`, `PainelCriacao.java` | Apresentacao e entrada na jornada |
| `src/controller/MundoAcao.java` | Aceleracao, combo antecipado, impacto e reacoes |
| `src/model/CorpoPlataforma.java` | Tolerancias configuraveis |
| `tests/AcaoTeste.java`, `ApresentacaoTeste.java` | Regressao e novos contratos |
| `tests/InterfaceVisualTeste.java` | Roteiro opcional de teclado, mouse, resize, F11 e capturas |
| `executar.ps1` | Inclui a nova suite de testes |
| `resources/assets/ecos-v2/` | PNGs novos, origem e prompts |

`Personagem`, `Arma`, `Pocao`, `Inventario`, regras originais de `Guerreiro`/`Mago` e o formato de save foram preservados nesta revisao. O modo classico permanece acessivel.

## Validacao

`executar.ps1 -Testar` executa 42 verificacoes do inventario, 51 da simulacao/campanha/save e 24 da apresentacao e controle: **117 verificacoes** nesta revisao. A suite nova verifica transformacao de mouse, letterbox, transparencia/cache do atlas, quadros ativos, estados de animacao, aceleracao/desaceleracao, combo antecipado, tolerancias e volumes.

Um roteiro com `java.awt.Robot` exerceu clique no menu, entrada na jornada, movimento real pelo teclado, pausa, clique apos redimensionar para 1024x768 e alternancia de F11. As capturas abaixo vieram da interface executada. O roteiro posicionou o personagem por dados de teste para registrar as ruinas e a arena; nao sao mockups, mas tambem nao demonstram uma sessao humana completa do inicio ao fim.

- [Versao anterior executada](capturas/antes-v1.png)
- [Menu atual](capturas/menu-v2.png)
- [Ruinas atuais](capturas/ruinas-v2.png)
- [Golpe com acerto e dano real](capturas/combate-v2.png)
- [Grom preparando um ataque](capturas/grom-v2.png)
- [Janela 4:3 com letterbox](capturas/janela-4x3-v2.png)

Medicao local de 40 pinturas offscreen, depois de 8 aquecimentos, com alvo 1280x720: antes do cache de terreno, mediana 21,95 ms / p95 46,05 ms; apos o cache, mediana 16,06 ms / p95 26,03 ms. A repeticao com a area de conteudo ajustada por pack registrou 16,53 ms / p95 22,00 ms. Esse ensaio mede a pintura em BufferedImage, sem o loop completo e sem representar outros computadores. **60 FPS constantes ainda nao foram comprovados.**

## Limitacoes e proximo trabalho

As poses geradas do guerreiro ainda precisam de limpeza e uniformizacao artistica; caminhada/corrida compartilham um ciclo com ritmos diferentes. A transicao de direcao nao tem uma sequencia exclusiva, e ataque aereo reutiliza quadros de combate. Mago e demais criaturas ainda nao possuem atlas de arte final. As construcoes e o chefe usam desenho procedural original, visivelmente provisório em relacao ao fundo detalhado.

Musica e efeitos sao sintetizados, sem gravacoes orquestrais ou paisagem sonora final; nao houve avaliacao auditiva humana. Preferencias de volume/ambiente ainda nao persistem entre execucoes. Arte final, balanceamento humano, acessibilidade, remapeamento e testes em diferentes GPUs continuam necessarios. Os outros doze chefes e regioes continuam pendentes; Malachar permanece o decimo terceiro confronto planejado, sem duplicacao como um decimo quarto chefe.
