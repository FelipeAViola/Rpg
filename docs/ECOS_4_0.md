# Ecos 4.0 — incremento inicial, ainda incompleto

## Implementado

- Vegetal reutiliza Monstro, Personagem, dano, defesa e recompensas existentes. Esqueleto e o modo classico foram preservados.
- Soldado, Arqueiro, Guardiao de Casca, Predador, Flor e Xama possuem nomes e atributos proprios. IDs dos encontros anteriores foram mantidos para compatibilidade com saves.
- Desenho original por partes com textura linear de casca, galhos, folhas, olhos, arco vegetal, cajado e placa de casca. Pernas seguem velocidade e tempo da simulacao; bracos acompanham preparacao e golpe. Conjuracao tem carga visual; morte dispersa folhas. Ancora dos pes e corpo fisico permanecem estaveis.
- Flor alterna espinhos e perigo sinalizado no terreno. Xama alterna espinhos e raizes sinalizadas. Guardiao acrescenta onda de choque a cada terceiro ataque. Projeteis usam colisoes, bloqueio e esquiva existentes.
- Arqueiro, Flor e Xama recuam a curta distancia. Verificacao de apoio agora considera o sentido real do recuo.
- Flor adicionada ao trecho intermediario; Xama nas ruinas antes do checkpoint. Sem inimigos novos junto a entrada da arena.
- Espinhos possuem forma pontiaguda propria na renderizacao.

## Validacao executada

Compilacao com --release 17. Passaram 42 verificacoes de inventario, 51 de acao/fisica/save, 24 de apresentacao e 85 do Mago. VegetaisTeste confirmou encontros, preparacao sem disparo instantaneo, espinho hostil apos preparacao e desenho sem desktop. Foi incluido no comando executar.ps1 -Testar.

Previa inspecionada em out/vegetais-previa.png. Ela confirma que a arte procedural ainda e simples demais para ser considerada equivalente aos atlas dos protagonistas. E **provisoria**, nao arte final aprovada. Nao foram utilizadas imagens de outros jogos.

## Pendente

Este incremento nao conclui as animacoes e comportamentos pedidos: falta alerta dedicado, corrida diferenciada, investida e salto do Predador, dois golpes distintos do Soldado, defesa temporaria e recuperacao pesada do Guardiao, fortalecimento e invocacao limitada do Xama. Esporos ainda usam a apresentacao e dano generico do perigo de raizes; nao ha veneno persistente. As silhuetas precisam de mais diferenciacao e acabamento.

Grom permanece na implementacao anterior. Reformulacao artistica, sete poderes, tres fases, cinematica ampliada, arena e HUD de fases ainda pendentes. Casas exploraveis, curva de XP, novos itens funcionais e apresentacao de baus tambem pendentes. Nao houve alteracao na curva de nivel ou no formato de save.

Nao foram medidos FPS, memoria ou equilibrio completo contra Grom para ambas as classes. Nao foi validado controle fisico. Os testes automatizados nao substituem esses ensaios. Nenhum push, merge ou exclusao de codigo anterior foi realizado.
