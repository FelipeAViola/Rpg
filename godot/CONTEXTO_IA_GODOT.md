# Contexto do projeto Ecos do Véu

Este arquivo descreve o projeto para o assistente de código. Consulte os arquivos atuais antes de editar, porque o usuário pode ter feito alterações após a entrega inicial.

## Objetivo e tecnologia

RPG 2D de ação lateral, **Ecos do Véu — A Guerra dos Treze Selos**, adaptado de um projeto Java/Swing para Godot 4.6+. Existe também um modo clássico por turnos. A versão vista no computador do usuário é Godot 4.7.2; a versão disponível na validação original foi 4.6.3.

O projeto atual usa **GDScript** (`.gd`). A referência do projeto é `project.godot`, e a cena inicial é `scenes/main.tscn`. Edite esta versão Godot. O Java e a adaptação anterior de Unity são projetos separados.

## Estrutura inicial

- `scripts/main.gd`: entrada, interface com Controls nativos, desenho 2D em Node2D, câmera e efeitos sonoros.
- `scripts/body.gd`: física lateral com coordenadas em pixels e eixo Y para baixo; porta a lógica de CorpoPlataforma.java.
- `scripts/campaign.gd`: combate, IA, interações, missões, escolhas e progressão.
- `scripts/classic.gd`: sete salas e batalhas por turnos.
- `scripts/save_store.gd`: validação de dados, save Godot e importação opcional de properties Java.
- `data/maps.json`: oito mapas com IDs estáveis, blocos, pontos e encontros.
- `data/atlases.json`: recortes e âncoras das animações.
- `assets/`: artes reaproveitadas do ZIP original e seus documentos de origem.
- `tests/run_tests.gd`: testes de regras e integração.
- `tests/ui_layout.gd`: montagem, limites e sinais dos controles da interface.
- `tests/classic_campaign.gd`: dois roteiros clássicos determinísticos.

O cenário é gerado/desenhado por código durante a execução. Uma cena principal simples no editor é esperada nesta arquitetura.

## Dados e funcionalidades a preservar nas alterações

- Guerreiro e Mago; XP e níveis 1–4; campanha com oito mapas e três capítulos.
- Missões, itens e recompensas únicas; estados de chefe, decisões e finais.
- IDs dos pontos/encontros e os requisitos de desbloqueio.
- Save em `user://campanha.json`, separado do Java; backup do último documento válido.
- Documentos inválidos devem ser recusados antes de substituir a sessão/progresso.
- Testes de persistência devem usar arquivos temporários, sem tocar no save principal.

Na entrega inicial, as 36 imagens foram copiadas sem alteração de bytes. A trilha original e a iluminação detalhada do Java ainda não foram reproduzidas integralmente. Não presumir equivalência visual completa.

## Verificação

Use a versão do Godot realmente disponível no computador e registre o que conseguiu executar.

```text
godot --headless --path . --editor --import --quit
godot --headless --path . --script res://tests/run_tests.gd
godot --headless --path . --script res://tests/ui_layout.gd
godot --headless --path . --script res://tests/classic_campaign.gd
```

No Windows, substitua `godot` pelo caminho configurado do executável se ele não estiver no PATH. O workspace inclui tarefas usando `godotTools.editorPath.godot4`.

A referência inicial passou em 168 verificações de regras/integração, 41 botões dentro da janela e duas campanhas clássicas completas. Isso não é evidência de testes posteriores: execute novamente quando a alteração justificar. Os roteiros laterais posicionam o jogador e aplicam golpes controlados; não substituem uma campanha humana completa, revisão visual ou teste de gamepad físico.

Sempre informe as alterações, os testes realmente executados e qualquer limitação material. O próximo trabalho deve ser orientado pelo pedido atual do usuário.
