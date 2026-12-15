# Prompts de desenvolvimento — C# + MonoGame

Use um prompt por vez, no projeto que contém os arquivos mais recentes. Anexe o ZIP correspondente e as imagens de referência quando necessário. Os pedidos abaixo registram a direção discutida; não afirmam que a migração já existe.

## Contexto comum

> Estamos desenvolvendo **Ecos do Véu**, um soulslike 2D lateral de fantasia sombria. A versão principal recuperada usa Java2D/Swing, com Guerreiro, Mago, primeiro capítulo, Casa de Lia, Grom 7.0 e save Properties. Existe outra linha Java de três capítulos, além de ports históricos Godot/GDScript e Unity/C#. O destino escolhido é **C# + MonoGame WindowsDX + DirectX 11**, no **Visual Studio Community 2026**, Windows. Preserve os originais e não confunda o port Unity com um projeto MonoGame. Analise os arquivos reais antes de concluir. Pesquise informações técnicas atuais em fontes oficiais, cite os links e separe implementado, testado e planejado. Trabalhe com alterações concretas, instruções reproduzíveis e limitações explícitas.

## Parte 1 — Base técnica e jogabilidade

### 1. Diagnóstico e ambiente

> Inventarie o projeto anexado: pontos de entrada, regras, mapas, arte, animação, áudio, dependências, testes e persistência. Descubra no código como o save funciona e se há banco de dados; não suponha SQLite. Compare as linhas de desenvolvimento sem descartar funcionalidades. Verifique SDK .NET, templates MonoGame WindowsDX, DirectX e ferramentas de conteúdo compatíveis. Explique a configuração do Visual Studio Community 2026 e opções atuais de IA compatíveis com ele, com vantagens, limites e fontes oficiais. Entregue diagnóstico, estrutura proposta, decisões e um roteiro executável; não reescreva o jogo inteiro nesta etapa.

### 2. Migração incremental para C#

> Com o diagnóstico anterior, crie uma implementação separada em C# + MonoGame WindowsDX. Primeiro entregue uma janela que compile e rode no Windows; depois porte modelo, mapas e regras por etapas. Separe atualização, renderização, entrada e save. Preserve o Java e documente cada funcionalidade portada e ainda ausente. Use o pipeline de conteúdo adequado e os recursos existentes com origem conhecida. Entregue arquivos completos, comandos, dependências e resultado real da compilação; não substitua código por pseudocódigo nem anuncie uma migração concluída sem execução.

### 3. Movimento e câmera

> Implemente movimento lateral responsivo: andar, correr, pular, salto variável, tolerância de borda, antecipação de salto, esquiva e colisão com chão, paredes e plataformas. Use atualização consistente com o tempo, evitando atravessar objetos e depender da taxa de desenho. Faça câmera, enquadramento e animação acompanharem a física sem personagem flutuando ou deslizando. Centralize parâmetros para ajustar o peso do movimento. Entregue uma área de testes, controles e verificações reproduzíveis para quedas, bordas e mudanças de taxa de quadros.

### 4. Combate com peso e stamina

> Implemente ataques mais lentos e legíveis, divididos em preparação, janela ativa e recuperação. Sincronize arma, animação, som e hitbox; impeça dano repetido indevido e comandos infinitos durante ações comprometidas. Adicione stamina a ataques, corrida, defesa e esquiva, com custos, regeneração e atraso após gasto. Defina claramente a consequência de ficar sem energia e preserve a resposta dos comandos. Faça inimigos respeitarem janelas de ação e sinais visuais; porte um chefe por completo com fases, vulnerabilidade e morte/recompensa únicas. Entregue parâmetros, exemplos jogáveis e testes de regressão.

### 5. Controle, save e checkpoint

> Crie uma camada de ações para teclado, mouse e gamepad no MonoGame WindowsDX. Implemente zonas mortas, navegação de menus, conexão/desconexão e remapeamento quando viável; vibração deve ser opcional. Identifique o que exige teste com hardware real. Analise o save Properties existente e proponha um contrato C# versionado com validação, escrita segura, backup, carga, morte e checkpoint. Decida a persistência com base nas necessidades reais; não adicione banco por preferência. Se houver importação de saves, mapeie campos e diferenças entre versões, preserve o original e teste compatibilidade, corrupção e interrupção de gravação.

## Parte 2 — História, arte e campanha

### 6. História original e escopo

> Desenvolva uma história original mais extensa para Ecos do Véu, inspirada no tom trágico, ruínas, mistério e narrativa ambiental dos soulslikes. Crie cosmologia, conflito, passado do protagonista, facções, regiões, NPCs, chefes, missões, escolhas e finais com consequências. Use as ideias existentes do Véu, memórias e selos quando fizer sentido. Não reproduza personagens, locais, acontecimentos ou uma sequência apenas renomeada de Dark Souls; o resumo de referência não é uma fonte canônica a copiar. Defina escopo viável, ordem de produção e uma primeira região completa. Separe duração estimada de duração medida em teste.

### 7. Personagens e animações

> Analise as imagens anexadas como referências de atmosfera, materiais, silhuetas e escala. Proponha identidade visual própria: armaduras gastas, criaturas antigas e fantasia sombria em arte 2D lateral detalhada; não adote pixel art automaticamente. Defina herói, equipamentos, inimigos e chefes, com folhas de referência e dimensões consistentes. Planeje atlas ou rig 2D e animações de repouso, caminhada, corrida, salto, esquiva, preparação, ataque, recuperação, defesa, dano e morte. Produza primeiro um personagem completo utilizável no pipeline MonoGame, com pivôs e timings alinhados ao combate. Registre origem e licença dos recursos e diferencie conceitos de sprites finais.

### 8. Interface, cenários e ferramentas

> Proponha ferramentas compatíveis com MonoGame para mapas, sprites, animação, interface, áudio e efeitos; compare integração, custo e dificuldade com documentação oficial atual. Implemente HUD legível com vida, stamina, recurso e vida de chefe; inventário, equipamentos, pausa, opções e prompts de controle. Desenvolva cenário em camadas, parallax, iluminação e efeitos que preservem leitura e desempenho. Use a imagem de referência como direção visual, sem prometer reproduzir um concept art inteiro automaticamente. Entregue uma tela funcional, fluxo de menus e instruções de edição de conteúdo.

### 9. Primeira região e expansão

> Integre a primeira região planejada em conteúdo realmente jogável: entrada, caminhos alternativos, inimigos, NPCs, objetivos, checkpoint, atalho, chefe, recompensa e consequência narrativa. Implemente diálogos, itens e estados de missão com IDs estáveis. Reaproveite os sistemas da Parte 1 e use dados para evitar cópias de lógica por região. Verifique o percurso completo com ambas as classes antes de expandir. Entregue o mapa, roteiro de teste, escolhas e limitações; não substitua regiões jogáveis por documentação de futuras áreas.

### 10. Integração e entrega Windows

> Revise os sistemas integrados, regressões, controles, save, transições, animações, áudio e menus. Meça desempenho, carregamento e memória em condições descritas; não invente métricas. Teste morte, nova partida, continuar, dados inválidos, perda de foco e gamepad desconectado. Prepare um pacote Windows reproduzível com requisitos e instruções para Visual Studio Community 2026 e execução fora da IDE. Confira autoria/licenças de recursos antes da distribuição. Entregue changelog, resultados dos testes, pendências priorizadas e um roteiro curto de demonstração.
