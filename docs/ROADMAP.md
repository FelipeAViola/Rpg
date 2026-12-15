# Próximos passos: duas partes

A base publicável atual é Java. A direção escolhida para uma próxima implementação é **C# + MonoGame WindowsDX + DirectX 11**, com **Visual Studio Community 2026** no Windows. Nenhum `.csproj` MonoGame ou solução equivalente foi encontrado nos pacotes recebidos; a adaptação C# existente é histórica e pertence ao Unity.

## Parte 1 — Fundação e primeira fatia jogável

- Inventariar as diferenças entre Grom/Casa de Lia e a campanha de três capítulos antes de escolher o conteúdo a portar.
- Verificar SDK, templates MonoGame e ferramentas de conteúdo em suas documentações oficiais; registrar as versões efetivamente usadas.
- Criar o projeto WindowsDX em pasta/branch separada e executar uma janela mínima sem alterar o Java.
- Portar regras e dados gradualmente; separar domínio, desenho, entrada, áudio e persistência.
- Implementar uma área com movimento, câmera, colisão, combate com preparação/execução/recuperação e stamina.
- Entregar teclado e controle através de ações; incluir save versionado, carga, checkpoint e tratamento de erro.

**Critério de conclusão:** uma área e um chefe jogáveis do início ao fim, compilação reproduzível no Windows e preservação dos arquivos e saves anteriores.

## Parte 2 — Identidade, campanha e acabamento

- Criar história original de fantasia sombria, usando decadência, memória e consequências como temas, com identidade própria.
- Estabelecer direção artística 2D lateral a partir das referências; produzir personagens, cenários e animações consistentes.
- Expandir mapa conectado, atalhos, NPCs, missões, chefes e escolhas com conteúdo jogável em cada etapa.
- Refinar HUD, inventário, menus, leitura dos ataques, áudio e efeitos sem encobrir a ação.
- Validar ritmo, duração real, acessibilidade, controle físico, desempenho e pacote Windows em outra máquina.

**Critério de conclusão:** campanha com objetivos e finais verificáveis, arte com origem documentada e instruções que correspondam ao pacote realmente entregue.

O aumento da qualidade depende de arquitetura, ferramentas, conteúdo e iteração; a troca de linguagem sozinha não garante melhoria de gráficos ou movimento. Os [prompts por tarefa](PROMPTS_DESENVOLVIMENTO.md) transformam esse plano em entregas menores.
