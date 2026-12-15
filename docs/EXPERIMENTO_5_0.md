# Experimento 5.0 — Grom

Atlas original gerado com imagegen a partir da referencia fornecida pelo usuario, com oito poses e transparencia, salvo em resources/assets/ecos-v5/grom.png. ArteGrom seleciona poses por ataque e ancora os pes. Tamanho visual 360x338; a hurtbox original permanece 120x160, logo extremidades decorativas nao recebem dano. Isso ainda precisa de ajuste visual e de equilibrio.

Tres faixas de vida: 100–65%, 65–30%, abaixo de 30%. Primeira fase: onda, raizes e investida. Segunda acrescenta espinhos e areas de corrupcao. Terceira acrescenta sequencia de raizes com corredores seguros. Preparacao 1,1 s e recuperacao 1,65 s. Durante recuperacao sem investida, dano recebido multiplica por 1,4. HUD indica tres fases. Colapso usa pose propria e desaparecimento gradual durante quatro segundos.

Compilacao Java 17 e suite automatizada passaram; teste de campanha atualizado para os novos indices de ataque. Nao foi comprovado equilibrio manual com ambas as classes nem desempenho em 60 FPS.

Limites: oito poses ainda nao constituem animacao fluida final. Sem transicao cinematografica dedicada entre fases; areas de corrupcao ainda nao sao flores destrutiveis. Morte nao bloqueia outros controles nem posterga recompensa. Casas, interiores e NPCs permanecem pendentes. Nao foi feito push ou merge.
