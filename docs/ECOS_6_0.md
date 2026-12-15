# Ecos 6.0 — correcoes iniciais

Nao houve video anexado nesta rodada; diagnostico realizado no codigo e nas referencias anteriores.

Confirmado: camera seguia somente o jogador; vulnerabilidade abrangia toda a recuperacao; poder era recalculado pela vida na execucao. Corrigido: enquadramento considera extremos do jogador e sprite do chefe, zoom entre 0,64 e 0,9 com suavizacao exponencial e limites do mapa, HUD independente. Escala vertical ancorada ao solo. Zoom minimo e conservador para extremos da arena, requer validacao manual de legibilidade.

Poder fica fixo quando preparado. Transicao de fase dura 1,4 s com pose de bracos abertos, pausa de movimento e protecao contra dano; nao cancela golpe ja preparado. Vulnerabilidade adicional limitada aos ultimos 0,9 s de recuperacao. Sem aumento de vida do chefe.

Compilacao Java 17 e suite passaram: 42 inventario, 53 acao/campanha/save, 24 apresentacao, 85 Mago e teste de vegetais. Dois novos asserts verificam estabilidade do poder e pausa de transicao. Sem medicao de FPS ou duracao manual de batalha. Camera ainda nao foi validada graficamente.

Pendente: novos atlas das cinco especies que ainda usam arte procedural, casas e NPCs, animacoes intermediarias de Grom, hurtboxes por membro, teste manual de equilibrio e composicao da camera. A versao 6.0 completa nao esta pronta. Formato de save, classes anteriores e controles preservados. Sem operacoes destrutivas no Git.
