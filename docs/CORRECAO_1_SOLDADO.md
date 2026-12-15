# Correção 1 — Soldado das Raízes

## Diagnóstico do estado encontrado

O vídeo `sla.12(1).mp4` não estava anexado nem foi localizado no projeto ou nas pastas de mídia pesquisadas. Não foi feita análise direta dos segundos 25–35. Foi feita análise do código, dos atlas dos protagonistas e da janela real do projeto.

A versão geométrica original era desenhada por comandos Java2D em `ArteVegetal`. Entretanto, **o Soldado já tinha recebido na etapa 5 um atlas de oito poses**, utilizado por um ramo específico dessa classe. Portanto, o ponto de partida real desta correção não era mais o boneco geométrico. Os demais tipos continuam na renderização anterior e não foram alterados aqui.

Problemas confirmados no Soldado: só duas poses de caminhada; nenhuma corrida própria, alerta, garra esquerda ou reação desenhada ao dano; morte em uma pose com desaparecimento; recorte/escala da célula inteira sem alinhamento dos pés; barra de vida atravessando o topo do sprite; efeito de dano criava uma imagem e um filtro a cada pintura.

## Substituição realizada

Dois atlas originais com transparência e **40 poses efetivamente usadas**, carregados pelo cache existente. O novo desenho apresenta volumes de casca, raízes articuladas, ombros de folhas e musgo, garras e cabeça de madeira. Não foi criado um sistema de combate novo. IA, velocidades, preparação, dano, defesas, corpo físico, vida, XP, moedas, salvamento e mapas foram preservados.

| Ação | Quadros usados | Sincronização |
| --- | ---: | --- |
| Repouso/respiração | 2 | Relógio da simulação |
| Caminhada | 8 | Distância realmente percorrida em patrulha |
| Corrida | 8 | Distância realmente percorrida em perseguição |
| Alerta | 2 | Transição da patrulha para perseguição/preparação |
| Preparação | 4 | Dois para cada braço, respeitando `tempo/preparacaoTotal` |
| Garra direita | 2 | Contato e seguimento no relógio `golpeVisual` existente |
| Garra esquerda | 2 | Alternância visual conforme o padrão de ataque existente |
| Recuperação | 2 | Janela de recuperação existente |
| Dano | 2 | Reação breve no relógio de impacto existente |
| Recuo | 2 | Impulso e duração originais |
| Morte | 6 | Colapso em raízes/folhas dentro do segundo já reservado à morte |

A alternância de braços é visual: não foi introduzido golpe extra nem dano novo. A corrida usa poses próprias na perseguição, mantendo a velocidade original. O alerta ocupa o início da leitura visual da ameaça, sem prolongar ou encurtar a preparação do ataque.

Pés ancorados na base do corpo; altura visual de referência 76, próxima das 72 unidades dos atlas dos heróis. O corpo permanece 32 × 52, como antes: não foi alterada a física para ajustar a imagem. Barra e indicador do Soldado foram reposicionados acima da cabeça. Rastro de garra e poucas folhas complementam as poses sem gerar projéteis ou dano. Os quadros são normalizados em cache, e não filtrados novamente a cada impacto. Animadores são guardados com chaves fracas para liberar encontros após a troca de mapa.

## Arquivos da correção

| Arquivo | Alteração |
| --- | --- |
| `src/view/util/AnimadorSoldadoRaizes.java` | Novo renderizador/controlador visual exclusivo do Soldado, leitura e normalização dos atlas |
| `src/view/util/ArteVegetal.java` | Ramo do Soldado passa a usar o novo animador |
| `src/view/util/ArteEcos.java` | Soldado usa sua reação própria, evitando imagem/filtro temporários de dano |
| `src/view/PainelAventura.java` | Somente posicionamento da barra e indicador do Soldado |
| `resources/assets/soldado-raizes/atlas.png` | Atlas de ações |
| `resources/assets/soldado-raizes/locomocao.png` | Oito passadas por ciclo |
| `resources/assets/soldado-raizes/ORIGEM.md` | Origem, referências e especificação dos recursos |
| `tests/SoldadoVisualTeste.java` | Testes de pixels, movimento, dano, morte e preservação da lógica |
| `tests/SoldadoInterfaceTeste.java` | Janela real, combate automático e captura de PNG/GIF |
| `executar.ps1` | Acrescenta o teste do Soldado à suíte normal |
| `docs/capturas/soldado-*` | Evidências capturadas no jogo |

Uma comparação de hashes com o início desta tarefa confirmou a preservação dos arquivos de Guerreiro, Mago, Grom, demais inimigos, casas, NPCs, mapas, configurações, XP e código de combate. Os três arquivos preexistentes de `src` editados por esta correção foram `ArteVegetal`, `ArteEcos` e `PainelAventura`. Na última conferência, `Main.java` também apresentou uma alteração externa de espaço em branco, que foi preservada; esta tarefa não o editou. Nenhum asset anterior foi sobrescrito.

## Capturas e execução real

- [Antes: Mago e Soldado](capturas/soldado-antes.png).
- [Depois: Mago e novo Soldado](capturas/soldado-depois.png).
- [Captura do desktop restrita à janela do jogo](capturas/soldado-depois-janela.png).
- [Garra direita](capturas/soldado-garra-direita.png), [garra esquerda](capturas/soldado-garra-esquerda.png).
- [Reação ao dano da magia](capturas/soldado-reacao-dano.png).
- [Desintegração e recompensa](capturas/soldado-desintegracao.png).
- [GIF do combate no painel real](capturas/soldado-em-jogo.gif).

O roteiro abre `TelaPrincipal`, inicia o Mago, usa a saída existente para a floresta e posiciona os dois personagens. Usa save temporário próprio. As imagens comparativas são obtidas do painel Swing real, com o mesmo enquadramento; também há captura por `Robot` apenas da área da janela. A comparação anterior foi executada com cópias das três classes anteriores em um classpath separado, sem reverter arquivos do projeto.

No trecho animado, o temporizador e a simulação normais ficam ativos: o Soldado aproxima-se, prepara e aplica as duas garras; o Mago bloqueia e lança duas magias originais. O Soldado recebe 21 de dano em cada uma, morre e concede os 20 XP/10 moedas originais uma vez. O GIF é um recorte de quadros realmente pintados pelo jogo, sem ilustrações conceituais sobrepostas. Ele é amostrado e não representa uma medição de FPS. A entrada foi isolada somente na instância automatizada de teste para evitar interferência de teclas durante a captura.

## Testes e limites

Compilação com Java `--release 17`; suíte existente aprovada, mais **121 verificações** específicas dos atlas, transparência, poses, movimento real das pernas, ausência de avanço durante pausa, antecipação sem dano, sincronismo da garra direita, garra esquerda, dano do Mago, recuo, desintegração e recompensa sem duplicação. O roteiro gráfico abre e fecha somente a própria janela, sem alterar o save do jogador.

Ensaio local de 300 quadros, incluindo dois passos de simulação e pintura offscreen por quadro: antes, mediana 14,02 ms e p95 22,95 ms; na última repetição depois, mediana 14,53 ms e p95 24,52 ms. Os valores são próximos, mas não demonstram 60 FPS constantes, especialmente porque p95 supera 16,67 ms. Não houve otimização dos outros componentes nesta correção. O GIF final contém 58 amostras de 620 × 210 pixels da cena real; seu tempo de reprodução é aproximado.

Nenhum estado solicitado está sem sprite. O resultado está pronto para **validação da nova aparência em jogo**. Para acabamento final mais exigente, ainda cabem retoques manuais na continuidade anatômica de algumas poses e intermediários adicionais para dano/alerta/respiração. As 40 poses não são uma garantia de animação comercial perfeita. Não há afirmação de análise do vídeo ausente nem de ausência total de bugs. A próxima correção não foi iniciada.

## Repetir

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File executar.ps1 -Testar
& "$env:USERPROFILE/.jdks/openjdk-27/bin/java.exe" -cp "out/eco-classes;out/eco-tests;resources" SoldadoInterfaceTeste depois
```

O segundo comando abre a janela de teste e atualiza as evidências. Para jogar normalmente, executar `Main.java` ou `executar.ps1`.
