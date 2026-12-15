# Ecos do Veu 3.0 — entrega incremental 1

Esta entrega inicia a atualizacao solicitada. **A atualizacao 3.0 completa nao esta concluida.** O trabalho executado se concentra no diagnostico, protecao, Mago, selecao e efeitos das magias que ja funcionavam.

## Diagnostico e protecao

Foram inspecionados os arquivos de criacao, aventura, animacao, arte, cenario, HUD, assets, simulacao, controlador, regioes, save, Guerreiro, Mago, inventario e janela, alem do README e relatorio visual anterior. A base inicial passou nas 117 verificacoes existentes. Ja havia muitas alteracoes locais anteriores a este pedido; foram preservadas.

Snapshot local anterior a esta implementacao: `out/backup-v3/antes-v3.zip` (fontes, testes, recursos, configuracoes, documentacao e saves). Hashes dos saves originais: `out/backup-v3/saves-sha256.json`. Esses arquivos sao locais e ignorados pelo Git. Nao houve push, merge, remocao de classes, instalacao de drivers ou mudanca de configuracoes globais.

O Mago era desenhado por `ArteEcos.pessoa`, enquanto o Guerreiro usava um atlas. O animador mantinha dados estaticos exclusivos do Guerreiro. Os ataques ja tinham preparacao de .14 s para projeteis, fogo com dano em area e queimadura, gelo com lentidao de tres segundos, defesa com energia e esquiva com colisao. O save aceita mapas 0–4 e uma lista fechada de fatos; interiores exigirao extensao deliberada dessa validacao.

## Implementado

- Atlas proprio do Mago: manto bordado azul/violeta, cajado, cristal, tecidos e silhueta distintos do Guerreiro.
- `AtlasPersonagem` compartilha leitura, recortes, cache, ancoragem dos pes, desenho e retrato entre as classes, a criacao e o HUD.
- Mago integrado ao animador existente. Conjuracoes basica, especial e aerea possuem poses diferentes; a liberacao coincide com o disparo real aos .14 s. Salto, queda, aterrissagem, esquiva, defesa, dano e morte usam o atlas.
- Estado visual de meditacao com efeito proprio e duracao .65 s; a recuperacao continua usando `Mago.meditar()`, com cooldown existente de 1.2 s e vulnerabilidade preservada.
- Criacao com fundo de fantasia, cartoes equivalentes e animados para as duas classes, atributos vindos do enum existente, resumo de habilidades reais e destaque da selecao. A troca por setas agora transfere o foco ao outro cartao, evitando que Enter volte para a classe anterior. O timer de preview para ao ocultar a tela.
- HUD do Mago utiliza o mesmo atlas. O modo classico conserva seus sprites originais.
- Arcano com nucleo luminoso e rastro; fogo com chamas e faiscas; gelo com silhueta cristalina. Preparacao tem brilho/simbolo. Defesa apresenta barreira/runas somente enquanto ha energia suficiente para absorver um golpe. Sons de conjuracao com frequencias distintas e cores de impacto por elemento.
- Efeitos visuais em classe separada da simulacao, com loops limitados e sem criar listas de particulas por quadro.

## Regras preservadas e compatibilidade

Ataque arcano basico continua sem custo de mana; fogo e gelo custam 30 de 60 mana; meditar recupera 30. A defesa reduz o dano e gasta energia como antes; nao representa invulnerabilidade. A esquiva do Mago continua sendo um deslocamento rapido resolvido pela fisica, nao um teleporte instantaneo. Nenhuma explosao arcana nova foi implementada.

Formato de save permanece **versao 1**, sem campos novos obrigatorios ou alteracao dos mapas/IDs. Posicoes, itens e fatos nao foram migrados. Os testes novos usam pasta temporaria, sem gravar nos saves do jogador.

Antes dos interiores: manter a leitura de versao 1, definir IDs estaveis de interiores, ampliar validacao de mapas, guardar ponto exterior de retorno e testar carga dentro/fora de edificios. Preferencias e remapeamentos devem ficar em arquivo independente do progresso. Nao inserir novos IDs arbitrariamente na lista atual.

## Arquivos alterados nesta entrega

| Arquivo | Mudanca |
| --- | --- |
| `src/view/PainelCriacao.java` | Cartoes, previews e foco |
| `src/view/PainelAventura.java` | Atlas do Mago e efeitos separados |
| `src/view/util/AnimadorPersonagem.java` | Duas classes e sincronizacao de conjuracao |
| `src/view/util/HudAventura.java` | Retrato compartilhado |
| `src/view/util/AudioEcos.java` | Sons das tres conjuracoes |
| `src/controller/MundoAcao.java` | Estado visual de meditacao, tipo de magia e impacto |
| `executar.ps1` | Inclui a suite nova nos testes normais |
| `README.md` | Instrucoes e status desta entrega |

Novos: `src/view/util/AtlasPersonagem.java`, `src/view/util/EfeitosMagia.java`, `tests/MagoVisualTeste.java`, `tests/InterfaceMagoTeste.java`, `resources/assets/ecos-v2/mago-atlas.png`, `resources/assets/ecos-v2/MAGO-ORIGEM.md`, este relatorio e quatro capturas em `docs/capturas`.

## Executar e testar

IntelliJ: executar `src/Main.java` ou a configuracao **Ecos do Veu**. Nenhuma biblioteca externa foi adicionada nesta entrega.

PowerShell na raiz (a politica local bloqueia scripts; Bypass vale somente para esse processo):

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\executar.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\executar.ps1 -Testar -Empacotar
```

O JAR `out/EcosDoVeu-demo.jar` inclui os dois atlas e pode ser aberto com `java -jar` usando JDK 17+. O Java antigo do PATH deste computador pode exigir o executavel do JDK do IntelliJ.

Testes automaticos: 42 de inventario, 51 de simulacao/campanha/save, 24 de apresentacao e 85 novos = **202 verificacoes**. A suite nova cobre todas as 64 celulas dos dois atlas, alpha/cache, sincronizacao, consumo de mana, recusa sem mana, meditacao e cooldown, conjuracao aerea, colisao/dano de gelo, fim da lentidao e validacao de save versao 1.

`InterfaceMagoTeste` abre a janela Swing e envia eventos somente aos componentes do jogo, sem Robot ou entradas para outros aplicativos. Verifica selecao das duas classes, especial pela interface e abertura da criacao classica. Capturas reais inspecionadas visualmente:

- [Selecao](capturas/selecao-v3.png)
- [Mago conjurando](capturas/mago-conjuracao-v3.png)
- [Guerreiro preservado](capturas/guerreiro-v3.png)
- [Criacao classica](capturas/criacao-classica-v3.png)

Medicao local de pintura offscreen do Guerreiro em 1280x720, 8 aquecimentos e 40 amostras: mediana **14.74 ms**, p95 **16.84 ms**. Nao mede FPS do loop completo. Nao foi coletado um baseline de desempenho imediatamente anterior a esta entrega; os dados historicos da revisao v2 nao sao uma comparacao controlada.

Nao houve sessao humana completa de campanha para nenhuma das classes, avaliacao auditiva humana ou teste em outros computadores. A abertura de telas e as capturas sao verificacoes automatizadas, nao testes manuais de jogabilidade.

## Pendencias explicitas

- Etapa 2 ainda parcial: limpeza artistica das poses, ciclos exclusivos de corrida e meditacao, teleporte curto real e explosao arcana, melhorias adicionais de impacto e teste humano completo com as duas classes.
- Etapas 3–6: atlas dos NPCs, construcoes, baus/fogueiras, hospedaria/interiores, livros, dialogos, diario, navegacao, auditoria de saltos e inventario em grade continuam pendentes. Os recursos correspondentes da versao anterior continuam funcionando.
- Etapa 7: biblioteca de gamepads ainda nao selecionada ou integrada. Nenhum dispositivo fisico foi testado. Nao ha deteccao, remapeamento, troca automatica de simbolos ou compatibilidade declarada. A selecao exige consulta a documentacao oficial atual de bibliotecas, licenca, binarios nativos e empacotamento; nenhuma dependencia foi instalada por antecipacao.
- Etapas 8–9: Grom e seus padroes existentes preservados; outros chefes, novas configuracoes persistentes, acessibilidade ampla, benchmark completo e polimento da campanha permanecem pendentes.
- Mago e Guerreiro usam atlas gerados ainda provisorios; NPCs, construcoes e monstros seguem principalmente procedurais. Nao ha promessa de equivalencia artistica comercial.

Proxima prioridade tecnica: concluir a etapa 2 (poses exclusivas e magias restantes com testes de colisao/mana), validar a campanha com ambas as classes e depois padronizar os NPCs principais. A hospedaria sera o primeiro interior quando essa etapa for iniciada.
