# Grom 7.0 — etapa 1: contato com o solo

Implementado e verificado em 18/11/2026. Esta entrega cobre a correção espacial inicial. As etapas 2–10 não foram iniciadas. A reconstrução completa de Grom não está concluída.

O mapeamento técnico do código real, realizado antes da correção, identificou:

| Responsabilidade | Implementação atual / diagnóstico |
| --- | --- |
| Atributos | `model/GuardiaoRaizes`: vida 480, defesa 9, ataque 23, XP 140. |
| Posição e física | `MundoAcao.Inimigo` cria corpo 120 × 160 em Y=340. `CorpoPlataforma` integra gravidade e colisões. `RegiaoEldoria`, mapa 4, define chão em Y=500 e plataformas atravessáveis em Y=365. O chefe nasce abaixo dessas plataformas e permanece apoiado no chão. |
| IA e fases | `MundoAcao.atualizarIA`, estados `PATRULHA`, `PERSEGUICAO`, `PREPARACAO`, `RECUPERACAO`, `MORTO`. Limiares de fase 65%/30%; transição de 1,4 s. A seleção atual usa sequência modular e poder preparado fixado. |
| Ataques e projéteis | `executarAtaqueInimigo`, `atualizarProjeteis` e atualização de `Perigo`. Seis poderes atuais; ondas/efeitos ainda usam algumas coordenadas Y fixas. |
| Hitboxes/hurtboxes | O corpo retangular único é usado pelo ataque do Guerreiro, colisão de magia e investida. Não existem ainda caixas articuladas de garras ou núcleo. |
| Sprites e animação | `ArteEcos.monstro` encaminha imediatamente Grom para `ArteGrom`; o desenho procedural antigo de chefe mais abaixo é inalcançável nesse fluxo. `AssetManager` guarda o PNG em cache. `ArteGrom` escolhe entre oito poses e aplicava o recorte incorreto. Não existe ainda animação por membros para Grom. |
| Câmera/camadas | `PainelAventura.quadro` considera jogador e chefe, com zoom suavizado entre 0,64 e 0,9. `paintComponent` aplica a mesma transformação de câmera/zoom/tremor ao terreno e ao chefe; a câmera não explica a lacuna relativa entre eles. `CenarioRaizes.terreno` usa os mesmos blocos físicos. |
| Dano | `MundoAcao.atingir`: proteção durante transição; bônus de dano nos últimos 0,9 s de recuperação. Grom não recebe recuo normal; o encaminhamento direto para `ArteGrom` também evita o antigo flash genérico. |
| Morte/recompensa | `atingir` entrega prêmio uma vez com `premiado` e registra `grom` em fatos/derrotados imediatamente. A IA depois só incrementa `morte`; poses 5/7 com fade, remoção visual após 4 s. Ainda não há destruição em estágios. |
| Save/progressão | `dadosSave`, `carregar`, `carregarMapa` e `GerenciadorSave` preservam IDs estáveis, fatos, derrotados e escolha do selo. O chefe derrotado não é recriado ao carregar. |

Essas limitações de combate/animação foram identificadas, mas não alteradas nesta primeira etapa.

**Problema:** as raízes ficavam suspensas, principalmente nas poses da segunda linha do atlas.

**Causa:** `ArteGrom` desenhava o retângulo transparente de cada célula em um destino fixo de 360 × 338, de Y = base − 330 até base + 8. As raízes efetivamente desenhadas terminam em alturas diferentes dentro das células. A lacuna resultante era aproximadamente 12–31 unidades do mundo. A origem usada era o retângulo da célula, não o contato das raízes. O atlas tem 1774 × 887 pixels; a antiga grade inteira 443 × 443 também acumulava erro de recorte e deixava as últimas colunas/linha fora da divisão.

**Evidência anterior à alteração:** logpoints não suspensivos do debugger IntelliJ registraram `base=500.0`, `y=340.0`, `vy=0.0`, `noChao=true` nas poses de repouso, preparação, impacto e transição. Portanto, o corpo físico já estava no chão. [Eventos originais do debugger](grom-chao-logpoints.json). O ensaio abriu a janela real com uma entrada temporária de diagnóstico, removida ao terminar. Os breakpoints preexistentes do usuário foram preservados; o logpoint criado foi removido.

**Solução:** cada quadro agora tem metadados de recorte, limites visíveis e âncora na borda inferior das raízes. O contorno é medido uma vez com alpha ≥64, evitando ruído quase transparente. As células usam fronteiras proporcionais que cobrem todo o atlas, inclusive dimensões ímpares. Todos os quadros compartilham a escala; não se redimensiona cada silhueta para uma altura artificial. A âncora de cada pose coincide com `corpo.base()`. A respiração discreta se transforma em torno desse contato. O sprite continua seguindo a física durante deslocamentos, sem um Y fixo embutido no desenho.

Uma sombra elíptica suave, em cache e proporcional à largura inferior das raízes, é desenhada apenas quando `noChao` é verdadeiro. Ela não participa da detecção nem dos testes de contato. Não há criação de imagens grandes, leitura de pixels ou carregamento de sprites no loop de desenho; a medição das oito células acontece na inicialização do cache.

**Arquivos modificados nesta etapa:**

- `src/view/util/ArteGrom.java`: leitura do atlas, âncoras, transformação, sombra e desenho da depuração.
- `src/view/PainelAventura.java`: opção F3 e overlay exclusivo de Grom, usando a transformação normal da cena.
- `tests/GromSoloTeste.java`: regressão espacial e integração com combate/persistência.
- `tests/GromChaoVisualTeste.java`: janela real, poses controladas e capturas do próprio painel.
- `executar.ps1`: inclui `GromSoloTeste` na suíte normal.
- Este relatório, eventos do debugger e capturas em `docs/capturas/grom-chao-*`.

**Depuração:** F3 alterna a exibição. Também pode ser ativada com a opção JVM `-Decos.debug.grom=true`. Verde: superfície real do bloco de chão; amarelo: limite visível do sprite e cruz da âncora; vermelho: caixa atualmente usada como hit/hurtbox; ciano: centro físico, com coordenadas X/Y. Essa etapa não separa as futuras hitboxes de membros e núcleo. O chão mostrado é consultado nos blocos da arena, sem reposicionamento automático do chefe.

**Testes e resultados comprovados:**

- Compilação de produção e testes com OpenJDK 27, `javac --release 17 -encoding UTF-8`. Build do IntelliJ também aprovado, sem problemas reportados.
- `GromSoloTeste`: 19.860 verificações, incluindo 602 amostras de pixels reais, sem sombra, com erro máximo de 0,700 unidade do mundo na rasterização. A tolerância do teste é 2,5 unidades para acomodar alpha/interpolação em zoom baixo; o resultado medido ficou abaixo de uma unidade.
- Todas as oito poses existentes, duas direções, respiração, zoom 1 / 0,9 / 0,64 e coordenadas fracionárias de câmera. Na morte, o limiar de alpha acompanha a opacidade preexistente para medir o mesmo contorno.
- Posições físicas X=160, 750 e 1250 na arena; apoio físico em Y=500. Um apoio artificial em Y=570, somente no teste, confirma que o renderizador segue a base física e não contém uma correção fixa para Y=500.
- Simulação real a 120 Hz com Guerreiro e Mago: preparação, execução, recuperação, investida, transições, dano e morte. Os seis poderes atuais foram executados nas três fases. O teste cura e reposiciona o herói e força os limiares de vida do chefe para isolar a questão espacial; não é uma avaliação de dificuldade ou duração de luta.
- Derrota pelo caminho normal de dano, recompensa de 90 moedas uma única vez, ausência de repetição durante a morte e gravação em arquivos temporários. O formato de save e seus identificadores não foram alterados.
- Suíte preexistente aprovada: inventário (42), ação/campanha/save (53), apresentação (24), Mago (85), vegetais e Soldado (121).

**Capturas do jogo:** os PNGs e o GIF vêm do `paint` real de `TelaPrincipal`/`PainelAventura`, com a arena carregada em memória. Não são imagens conceituais. Os estados são controlados pelo harness para inspeção; o GIF não representa combate livre nem novas animações.

- [Antes](capturas/grom-chao-antes.png).
- [Depois, sem depuração](capturas/grom-chao-depois-limpo.png).
- [Depois, com chão, âncora e caixas](capturas/grom-chao-depois.png).
- [Preparação](capturas/grom-chao-depois-preparacao.png), [impacto](capturas/grom-chao-depois-golpe.png), [dano](capturas/grom-chao-depois-dano.png), [transição](capturas/grom-chao-depois-transicao.png), [morte](capturas/grom-chao-depois-morte.png).
- [Sequência dos seis estados](capturas/originais/README.md): recorte direto de 512 × 480 da área do chefe e chão.

**Desempenho medido:** pintura do painel em imagem 1280 × 720, 180 amostras após 40 aquecimentos. Baseline sob debugger: mediana 18,52 ms / p95 25,05 ms. Duas execuções posteriores com overlay: 17,51 / 28,22 ms e 19,85 / 31,74 ms. Os contextos são diferentes e há variação; estes números não demonstram ganho nem regressão conclusivos. Também não são FPS de apresentação na tela. Parte das amostras excede 16,7 ms; 60 FPS ainda não estão comprovados. A medição completa por poder e a otimização ficam pendentes para a etapa 10.

**Preservação:** o PNG original de Grom permanece intacto. Não foram alterados IA, ataques, atributos, fases, colisão física, física compartilhada, heróis, outros inimigos, casas, NPCs, inventário, missões ou persistência. A mudança em `PainelAventura` apenas adiciona a observação de Grom. O repositório já continha numerosas alterações e arquivos não rastreados; foram preservados. Nenhuma operação destrutiva de Git foi utilizada.

**Reprodução:** na raiz do projeto, com produção/testes compilados, execute separadamente:

```powershell
$javaGrom = Join-Path $env:USERPROFILE '.jdks/openjdk-27/bin/java.exe'
& $javaGrom -cp 'out/eco-classes;out/eco-tests;resources' GromSoloTeste
& $javaGrom -cp 'out/eco-classes;out/eco-tests;resources' GromChaoVisualTeste depois
```

`executar.ps1 -Testar` também inclui a regressão nova em ambientes que permitem scripts. Nesta sessão, a política local bloqueou o script; compilação e testes foram executados diretamente pelos binários do JDK, sem alterar a política do computador. O harness gráfico exige desktop disponível, abre sua própria janela e grava PNGs/GIFs do painel; não envia teclado/mouse nem captura outras janelas. Ele usa apenas save temporário. Não execute o parâmetro `antes` na versão corrigida para evitar sobrescrever as evidências anteriores.

**Pendências:** o vídeo `game play4.6.mp4` e uma referência artística separada não foram encontrados nos arquivos locais; não houve análise dos segundos 76–86. A referência disponível foi o atlas original do projeto. A arte continua tendo oito poses: não foram criados novos quadros ou partes corporais nesta etapa. Continuam pendentes articulação corporal, movimento pesado, novos golpes/poderes, IA, transições elaboradas, câmera, equilíbrio e destruição cinematográfica, nas etapas 2–10 solicitadas. A reação do terreno aos golpes pertence às próximas etapas de movimento/impacto. A ancoragem correta não resolve essas limitações.
