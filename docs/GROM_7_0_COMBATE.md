# Grom 7.0 — reconstrução do combate

Entrega funcional de 18/11/2026, construída sobre a correção espacial registrada em [GROM_7_0_ETAPA_1.md](GROM_7_0_ETAPA_1.md). O trabalho desta rodada vai além daquela etapa: rig articulado, ataques, poderes, IA, fases, vulnerabilidade, câmera, laboratório e destruição estão integrados ao jogo. A qualidade comercial e a dificuldade para pessoas ainda precisam de avaliação humana; os testes abaixo não são essa avaliação.

## Diagnóstico dos arquivos reais

`GuardiaoRaizes` tinha 480 de vida; `MundoAcao.Inimigo` concentrava a IA em cinco estados genéricos. A escolha de poder era modular, com pouca relação com a posição do jogador. O disparo acontecia ao terminar a preparação, sem uma etapa própria para percorrer a trajetória física do membro. A mesma caixa 120 × 160 funcionava como corpo, alvo e investida. O bônus de recuperação não possuía núcleo com colisão espacial própria. A morte premiava imediatamente, escolhia duas poses e desaparecia em quatro segundos.

`ArteGrom` possuía oito poses inteiras. A etapa anterior havia corrigido as margens transparentes e o apoio no solo, mas não havia articulação. Em comparação, `AnimadorPersonagem` e os atlas dos heróis já separavam estados e acompanhavam o relógio real do ataque. O princípio de sincronismo foi aproveitado; a anatomia de Grom recebeu seu próprio esqueleto.

A câmera de `PainelAventura` usava margens fixas de ±210, insuficientes para mãos erguidas e ataques aéreos. O terreno e a física já compartilhavam a referência Y=500; não havia motivo para corrigir a batalha alterando as hitboxes para caber na imagem.

O vídeo `game play4.6.mp4` não foi encontrado localmente nesta sessão. Não houve análise dos segundos 76–86. A referência artística usada foi o PNG original do repositório, preservado em `resources/assets/ecos-v5/grom.png`.

## Movimento corporal e apoio

**Problema / causa:** mudanças entre imagens inteiras não produziam movimentos coordenados de ombro, cotovelo, mão, cabeça e tronco.

**Solução:** `PoseGrom` descreve ombros, cotovelos e mãos, com solução de duas articulações por braço. `AnimadorGrom` monta tronco, cabeça/copa, braços, antebraços/garras, galhos, placas e sustentação. O tronco gira sobre o apoio do quadril; os ombros acompanham essa transformação. As texturas se sobrepõem nas juntas. Respiração e observação movimentam tronco/cabeça; preparação, conjuração, reação ao dano, atordoamento e transições têm poses próprias.

As raízes principais continuam no plano da base física. Na investida, os apoios laterais alternam sustentação e avanço: durante 65% do ciclo, seu deslocamento local compensa o deslocamento do corpo. O tronco reage à transferência de massa. O salto usa uma parábola de 155 unidades durante 1,15 s, com alvo limitado à arena e sombra no terreno. É a única ação que separa intencionalmente a base do chão.

**Arquivos:** `model/PoseGrom`, `view/util/AnimadorGrom`, encaminhamento em `ArteGrom`, atlas `assets/grom/partes.png`.

**Teste / resultado:** `GromSoloTeste` verificou 858 amostras de pixels do corpo, sem sombra, com duas classes, espelhamento, zoom e os 11 ataques. Erro máximo medido: **0,638 unidade**. A prova de apoio é feita quando o corpo está no chão; o salto possui teste separado de elevação/aterrissagem.

**Pendências:** avaliação artística humana de juntas em poses extremas, torção dos braços e continuidade das texturas. O rig é animado por articulações e poses contínuas; não foram desenhados dezenas de quadros completos à mão.

## Golpes e poderes

**Problema / causa:** efeitos e dano surgiam no encerramento de uma preparação genérica, com pouca correspondência anatômica.

**Solução:** todos os ataques têm preparação, execução, recuperação e exposição. A garra acompanha a mão calculada pelo mesmo esqueleto usado para desenhar. O golpe físico só consulta colisão durante a execução e registra um acerto por golpe. A investida possui aceleração/desaceleração, limites e recuperação. Ao parar no limite, produz impacto no terreno.

| Ataque | Fase mínima | Preparação | Execução | Recuperação | Exposição |
| --- | ---: | ---: | ---: | ---: | ---: |
| Esmagamento ancestral | 1 | 0,85 s | 0,50 s | 1,00 s | 1,30 s |
| Garra horizontal | 1 | 0,60 s | 0,55 s | 0,65 s | 0,75 s |
| Investida colossal | 1 | 0,90 s | 0,85 s | 1,00 s | 1,40 s |
| Raízes subterrâneas | 1 | 0,90 s | 0,65 s | 0,70 s | 1,10 s |
| Rajadas de espinhos | 2 | 0,85 s | 1,10 s | 0,70 s | 1,00 s |
| Prisão de raízes | 2 | 1,00 s | 0,50 s | 0,80 s | 1,10 s |
| Flores corrompidas | 2 | 1,10 s | 0,60 s | 0,70 s | 1,10 s |
| Queda colossal | 2 | 1,05 s | 1,15 s | 1,00 s | 1,70 s |
| Ira da Floresta | 3 | 1,25 s | 1,60 s | 0,90 s | 1,80 s |
| Núcleo instável | 3 | 1,00 s | 0,90 s | 0,70 s | 1,30 s |
| Esmagamento com duas mãos | 3 | 0,95 s | 0,60 s | 1,00 s | 1,50 s |

Os esmagamentos lançam ondas a partir do impacto. As raízes são anunciadas por rachaduras, começam com broto, crescem até 92 unidades e quebram/recuam; suas caixas acompanham a altura e só ficam perigosas após o crescimento inicial. Os padrões localizados preservam espaço fora deles. A prisão exerce controle por áreas, sem retirar o comando do jogador com uma imobilização longa.

Os espinhos saem da região dos galhos/ombros, em três rajadas com corredores alternados. Há trajetórias horizontais e diagonais; não foi implementada uma chuva vertical independente. As flores têm broto fechado/aberto, crescimento, aviso de disparo, projéteis e destruição em duas ações do jogador. Permanecem no máximo três objetos de flor; o padrão atual nasce em dois pontos. Espada e magias realmente as atingem. Ira combina flores e raízes; duas mãos pode acrescentar raízes na fase 3 quando o orçamento de perigos permite.

Os poderes receberam texturas originais próprias para raiz, espinho, flor, ruptura e onda. Sons sintéticos distintos são acionados nos eventos de conjuração, lançamento, rugido e impacto; não são acionados pelo desenho.

**Arquivos:** `controller/CombateGrom`, integração em `MundoAcao`, `AtlasGromEfeitos`, `AnimadorGrom`, `EfeitosMagia`, `AudioEcos`, `assets/grom/poderes.png`.

**Teste / resultado:** os 11 ataques foram executados individualmente. Foram verificados preparação inofensiva, execução, recuperação, exposição, salto, crescimento/aviso das raízes, destruição real de flores pelas duas classes e ausência de dano duplicado da garra. Uma regressão confirma que a onda não se destrói ao nascer por tocar a própria colisão do terreno.

**Pendências:** escuta humana dos sons, refinamento dos intermediários de abertura da flor e avaliação visual das trajetórias em jogo livre. Fogo/gelo têm impacto visual próprio; não foi acrescentado um sistema novo de estados elementais específico do chefe.

## IA, fases e vulnerabilidade

**Problema / causa:** sequência modular, fases determinadas apenas pela vida e recuperação sem linguagem corporal própria.

**Solução:** `CombateGrom` usa `DESPERTANDO`, `OBSERVANDO`, `PREPARANDO`, `EXECUTANDO`, `RECUPERANDO`, `VULNERAVEL`, `ATORDOADO`, `TRANSICAO`, `MORRENDO`, `DERROTADO`. O controlador considera distância, altura, fase, recarga, últimos dois ataques e permanência do jogador na mesma posição. A variação é determinista, útil para reproduzir testes, e depende do contexto; não há consulta a comandos futuros do jogador.

O poder e seu alvo ficam fixados na preparação. Não há repetição consecutiva, cancelamento para reagir instantaneamente ao jogador ou troca de poder no meio da animação. As fases liberam conjuntos reais de ataques. Os limiares continuam em 65% e 30%, com transformação de 2,2 s; cada uma ocorre uma vez. A passagem espera o fim da janela atual. Um golpe que atravessaria um limiar é limitado ao próximo, impedindo apagar duas fases. Durante a transformação, perigos/projéteis do chefe são removidos, o jogador pode se posicionar e nenhum dano de Grom é aplicado.

A armadura reduz o dano líquido para 45%. Na exposição, o multiplicador é 110%; acertar espacialmente o núcleo exposto acrescenta 15%. Portanto, existem oportunidades fora das janelas e uma vantagem clara para o contra-ataque. Golpes fortes acumulam postura; um atordoamento na exposição tem imunidade de 12 s contra repetição.

**Arquivos:** `CombateGrom`, `MundoAcao`, `HudAventura`.

**Teste / resultado:** escolha contextual, recargas, variedade, ausência de repetição consecutiva, duas transições únicas, limitação de burst, dano adicional no núcleo e impossibilidade de atordoamento permanente foram verificados. A simulação de investida produz posição equivalente a 60/120 Hz, com diferença inferior a uma unidade.

**Pendências:** mais perfis humanos e sementes/contextos de posicionamento. Os testes deterministas não provam que toda combinação emergente seja divertida ou esteja perfeitamente equilibrada.

## Balanceamento e sobrevivência

**Problema / causa:** poucos poderes e alta disponibilidade de dano permitiam encerrar o confronto sem aprender as fases. Também era possível atacar enquanto mantinha a proteção da defesa.

**Solução:** vida de 480 para 4.000, junto com armadura/exposição, pressão contextual, novas áreas, execução física, recargas e recuperações. A vida não foi o único ajuste. O teste de duração usa o dano real das classes e arma da região. Ataques comuns ficam aproximadamente em 16–23% da vida máxima; golpes pesados, em 27–34%, antes de defesa/esquiva. A dificuldade Difícil acrescenta 12% aos danos de Grom.

Foram preservados 0,85 s de invulnerabilidade ao receber dano, esquiva, poções, fúria e meditação. Só contra Grom, bloquear custa 32 de energia e exige encerrar o próprio ataque. O escudo visual do Mago consulta a mesma condição, evitando indicar proteção inexistente. Outras lutas mantêm suas regras anteriores.

**Teste:** `GromBalanceamentoTeste`, Normal, nível 3, arma +12 da caverna, vida/recursos completos antes de começar, quatro poções no inventário. Os bots usam somente comandos reais durante o combate, sem teleporte, dano artificial, cura externa ou restauração de mana. Observam estados/marcadores diretamente; a leitura visual humana não está simulada.

| Resultado | Guerreiro | Mago |
| --- | ---: | ---: |
| Vitória, incluindo destruição e sem introdução | 97,48 s | 101,53 s |
| Fases presentes | 3 | 3 |
| Acertos sofridos | 5 | 9 |
| Vida antes do prêmio | 104 | 53 |
| Comandos de ataque normal | 135 | 159 |
| Especiais | 17 | 22 |
| Meditações | 0 | 21 |
| Poções consumidas | 2 | 4 |

O bot Guerreiro que repete ataques sem reagir perdeu na fase 1 em **26,67 s**, após cinco acertos recebidos. O ensaio também mostrou falhas de estratégias intermediárias, principalmente ao perseguir o chefe no salto ou permanecer entre raízes; essas estratégias foram corrigidas no bot para usar os avisos existentes, não por imunidade artificial.

**Arquivos:** `GuardiaoRaizes`, `CombateGrom`, compatibilidade de defesa em `MundoAcao`/`EfeitosMagia`, `tests/GromBalanceamentoTeste`.

**Resultado:** ambas as classes têm uma vitória reproduzível dentro da referência inicial de 90–180 s, com custos e danos registrados. A sobrevivência não é garantida para jogadores humanos ou equipamentos inferiores.

**Pendências:** sessões humanas completas com ambas as classes, equipamentos variados e dificuldade Difícil. Não foi alterado o sistema geral de mana/fúria para fabricar esse resultado.

## Câmera, arena e ferramentas

**Solução:** `CameraGrom` calcula o enquadramento a partir do jogador e do limite visual do rig. Reserva espaço para o HUD, abre o zoom durante a preparação do salto e suaviza a aproximação. O zoom máximo é 0,82; no salto, 0,65. O chefe tem limites de deslocamento coerentes com sua largura visual e um ponto de aterrissagem dentro da arena. Nenhuma hitbox foi redimensionada para caber na tela.

`GromLaboratorio.main` abre uma sessão nova diretamente na arena, sem ler um save. O modo bloqueia escrita de save, inclusive pelo menu, e não concede XP/moedas reais a cada repetição. Pode ser executado com argumento `mago`; sem argumento usa Guerreiro. F3 mostra chão, âncora, caixa vulnerável, corpo sólido, núcleo, garras e ossos. F4 muda a fase, F5 reinicia o chefe/progresso da sessão de ensaio e restaura o herói, F6 percorre os ataques e F8 pula a apresentação. Enter pula despertar/destruição. O laboratório mostra pinturas por segundo e custo do paint; esse contador não mede o compositor/monitor.

**Arquivos:** `CameraGrom`, `PainelAventura`, `HudAventura`, `GromLaboratorio`.

**Teste / resultado:** garras e jogador foram projetados na tela em combinações de chefe à esquerda/centro/direita, jogador nos dois extremos e ataques pesado/horizontal/aéreo. Também foi testada a reserva vertical abaixo do HUD. Os testes genéricos de viewport continuam cobrindo outros formatos de janela.

**Pendências:** acompanhamento humano da câmera suavizada em movimentos extremos e tela cheia. O ensaio de PNG usa a câmera alvo diretamente para registrar poses; não deve ser confundido com uma gravação manual da suavização.

## Despertar, destruição e persistência

**Solução:** despertar de 2,8 s, com levantamento do corpo/cabeça, braços, núcleo e rugido, sem dano enquanto o jogador está sem controle. A derrota dura **7,2 s**: instabilidade do núcleo, rachaduras, placas caindo, perda de sustentação, inclinação, fragmentação texturizada da cabeça/tronco, liberação de energia e restos no chão. Não é um fade do sprite inteiro. Os fragmentos reutilizam pixels e texturas da criatura, com gravidade visual e contato com o terreno.

Ao chegar a zero, não há novas decisões ou perigos ofensivos. Recompensa, fato `grom`, XP, moedas e salvamento só são concluídos no encerramento, ou ao pular. O fragmento do selo fica visível/interagível depois dessa conclusão.

Foi acrescentado o campo **opcional** `gromDerrotaPendente=true` ao documento de versão 1 quando se salva durante a destruição. A carga retoma a sequência, sem refazer a luta; o prêmio ainda está pendente. Saves anteriores, sem o campo, continuam aceitos. Não há alteração destrutiva ou migração dos arquivos do jogador.

**Arquivos:** `CombateGrom`, `MundoAcao`, `AnimadorGrom`, `PainelAventura`, `HudAventura`.

**Teste / resultado:** recompensa adiada e única, ausência de ofensiva após a morte, skip idempotente, salvamento no meio da destruição, carga/skip posterior e save final sem recriar o chefe. A suíte da campanha continua verificando as duas escolhas do selo.

**Pendências:** acabamento artístico humano do colapso e dos fragmentos. O laboratório é isolado; os ensaios normais de persistência usam diretórios temporários.

O comportamento anterior de encontros vivos foi preservado: carregar um save feito antes da derrota recria Grom, sem serializar seu HP/pose do meio da luta. O campo novo cobre a vitória que já aconteceu e ainda está sendo apresentada; não é um sistema de snapshot completo do combate.

## Otimização e validação

As duas texturas novas são carregadas em cache no despertar, antes do primeiro golpe. As cópias são preparadas com alpha pré-multiplicado, reduzidas uma vez; o desenho não cria imagens intermediárias grandes. A física mantém o passo fixo existente de 120 Hz. Raízes, flores, projéteis e partículas têm limites. O fundo estático tem cache exclusivo da arena, com quantização pequena de parallax; a névoa de frente e o combate continuam temporais. Outras regiões não foram reformuladas.

Medições de paint do painel 1280 × 720 em buffer, 100 amostras após 25 aquecimentos, câmera alvo e simulação real separada. Não são FPS apresentados pelo monitor:

| Cenário | Mediana | p95 |
| --- | ---: | ---: |
| Investida | 13,89 ms | 18,25 ms |
| Espinhos | 14,26 ms | 17,96 ms |
| Raízes | 13,09 ms | 18,70 ms |
| Transição | 13,88 ms | 21,52 ms |
| Destruição | 12,70 ms | 15,97 ms |

O orçamento de 60 FPS é 16,67 ms. As medianas estão abaixo, mas vários p95 ainda excedem esse valor. **60 FPS estáveis não estão comprovados.** Há variação entre execuções e não houve perfil em múltiplas máquinas. Estes dados não escondem os picos nem autorizam declarar a otimização encerrada.

Compilação de produção e testes: OpenJDK 27 com `--release 17 -encoding UTF-8`. Build do IntelliJ também verificado. Suíte executada:

- Inventário: 42 verificações.
- Ação/campanha/save: 50 verificações; o bloco antigo que forçava a sequência modular de Grom foi substituído pela nova integração e pelos testes próprios.
- Apresentação: 24; Mago: 85; vegetais: aprovado; Soldado: 121.
- Grom solo: 858 amostras sem sombra.
- Grom combate: 6.088 verificações, incluindo câmera, flores, núcleo, continuidade da recuperação dos braços, orientação das ondas, atordoamento, salto, fases, skip, reinício do laboratório e persistência.
- Grom balanceamento: vitórias das duas classes e derrota da estratégia sem reação.

O script `executar.ps1 -Testar` inclui as três regressões de Grom. Nesta máquina, a política de PowerShell impede executar o script diretamente; os binários do JDK foram usados sem alterar essa política. Para capturas, execute `GromEnsaioVisual` com as classes de produção/testes e `resources` no classpath. `GromChaoVisualTeste` mantém sua entrada e encaminha ao ensaio novo, sem sobrescrever capturas históricas da etapa 1.

No IntelliJ, execute o `main` de `src/GromLaboratorio.java`. Com as classes compiladas, também é possível abrir diretamente pelo terminal:

```powershell
$javaGrom = Join-Path $env:USERPROFILE '.jdks/openjdk-27/bin/java.exe'
& $javaGrom -cp 'out/eco-classes;resources' GromLaboratorio
& $javaGrom -cp 'out/eco-classes;resources' GromLaboratorio mago
```

## Evidências de execução

PNGs e GIFs são quadros do `paint` real da janela/painel do jogo, em estados controlados. O harness não envia teclado/mouse global, não captura o desktop, não lê/escreve o save do jogador e não apresenta arte gerada como execução. Os GIFs amostram a animação em 10 quadros/s para inspeção, com recorte/redução da captura; isso não é a taxa do jogo.

- [Preparação do esmagamento](capturas/grom-7-esmagamento-preparo.png), [execução da garra](capturas/grom-7-garra-execucao.png), [salto](capturas/grom-7-salto-execucao.png).
- [Raízes e núcleo](capturas/grom-7-raizes-nucleo.png), [flores](capturas/grom-7-flores-nucleo.png).
- [Destruição intermediária](capturas/grom-7-morte-4.png), [colapso/fragmentos](capturas/grom-7-morte-6.png).
- GIFs: [esmagamento](capturas/grom-7-esmagamento.gif), [raízes](capturas/grom-7-raizes.gif), [destruição](capturas/grom-7-destruicao.gif).

As duas imagens de recursos e os prompts finais estão documentados em [assets/grom/ORIGEM.md](../resources/assets/grom/ORIGEM.md). São recursos integrados, não evidências de execução.

## Arquivos e limites de escopo

Produção nova: `controller/CombateGrom.java`, `model/PoseGrom.java`, `view/util/AnimadorGrom.java`, `view/util/AtlasGromEfeitos.java`, `view/util/CameraGrom.java`, `GromLaboratorio.java`.

Integração: `GuardiaoRaizes`, `MundoAcao`, `ArteGrom`, `PainelAventura`, `HudAventura`, `EfeitosMagia`, `AudioEcos`. Testes: `GromCombateTeste`, `GromBalanceamentoTeste`, `GromEnsaioVisual`, atualização de `GromSoloTeste`, entrada compatível de `GromChaoVisualTeste`, bloco de Grom em `AcaoTeste` e lista do script.

Casas, NPCs, inventário, outros inimigos, regiões e os atlas dos heróis foram preservados. `Main.java` não foi alterado. As modificações preexistentes no repositório foram mantidas; não houve operação destrutiva de Git. Uma tentativa de remoção transitória de dois arquivos para substituição foi recusada pela revisão automática; os arquivos/classes foram mantidos e adaptados por edição.

Esta entrega fornece uma batalha nova e testável, mas não certifica acabamento comercial, ausência de todos os casos extremos, diversão ou equilíbrio humano. Permanecem o refinamento artístico das juntas/fragmentos, os picos de pintura acima de 16,67 ms e playtests humanos completos. Não são apresentados como concluídos.
