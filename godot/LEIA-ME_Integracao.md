# Conectar VS Code, IA e Godot

Este pacote adiciona apenas um workspace, este guia e um contexto para a IA. Não contém outra cópia do jogo, não substitui scripts nem configurações existentes em `.vscode` e não altera o Godot instalado.

## 1. Abrir a pasta correta

1. Extraia este ZIP.
2. Copie os três arquivos para a pasta do jogo, **junto de `project.godot`**, onde também estão `scripts`, `assets`, `scenes` e `data`.
3. No VS Code, use **Arquivo → Abrir Workspace do Arquivo** e selecione **EcosDoVeu.code-workspace**. Também pode abrir esse arquivo diretamente pelo Windows, se houver associação.
4. Na lateral de arquivos do VS Code devem aparecer `project.godot`, `scripts`, `assets`, `data` e `scenes`.

Não abra apenas `scripts`, o ZIP compactado ou a pasta do jogo Java. O workspace usa o diretório em que foi copiado como raiz do projeto.

## 2. Instalar Godot Tools

Abra as extensões com **Ctrl + Shift + X** e procure **Godot Tools**.

- ID: **geequlim.godot-tools**.
- Projeto oficial: https://github.com/godotengine/godot-vscode-plugin .
- Marketplace: https://marketplace.visualstudio.com/items?itemName=geequlim.godot-tools .

O workspace já recomenda essa extensão. Ela fornece recursos de GDScript e depuração, mas não é o assistente de IA.

## 3. Informar onde está o Godot

No VS Code, abra **Configurações** com **Ctrl + ,** e pesquise exatamente:

```text
godotTools.editorPath.godot4
```

No campo correspondente, coloque o caminho completo do executável Godot que você baixou. Use **o caminho real**, incluindo o `.exe`, sem acrescentar aspas no campo da interface. Não há um caminho universal: a edição portátil pode estar em Downloads, Área de Trabalho ou outra pasta escolhida por você.

Para descobrir: localize o `.exe` no Explorador do Windows e use **Copiar como caminho**. Se o Windows copiar com aspas externas, remova essas aspas ao colar no campo de configuração.

O caminho configurado será usado pelo depurador e pelas tarefas deste workspace. O pacote não adivinha nem altera o caminho do editor no seu computador.

## 4. Conectar o projeto aberto no Godot

Mantenha o mesmo projeto aberto no Godot. No Godot:

1. Vá a **Editor → Configurações do Editor → Editor de Texto → Externo**. Os rótulos podem aparecer em inglês: **Text Editor → External**.
2. Ative **Usar Editor Externo / Use External Editor**.
3. Em **Exec Path**, selecione o **`code.cmd`** do VS Code no Windows. Normalmente fica na pasta `bin` da instalação do VS Code; escolha o arquivo real da sua instalação.
4. Em **Exec Flags**, use:

```text
{project} --goto {file}:{line}:{col}
```

O Godot 4.5+ pode detectar esses argumentos automaticamente. Se já estiverem preenchidos corretamente, mantenha-os.

5. Pesquise **Auto Reload Scripts on External Change**, em **Editor de Texto → Comportamento** e habilite a recarga dos scripts alterados externamente.

Com isso, abrir um script no Godot deve levá-lo ao VS Code; salvar no VS Code permite ao Godot recarregar a alteração.

O workspace usa o servidor de linguagem em `127.0.0.1:6005`, conforme a documentação do Godot. Se não houver sugestões, confira no Godot **Rede / Network → Language Server** a porta configurada e use a mesma em `godotTools.lsp.serverPort` no workspace. O padrão da extensão pode diferir da porta do seu editor.

Este workspace não ativa o LSP headless: mantenha o projeto aberto no Godot para os serviços de linguagem. O suporte da extensão a um servidor sem janela é opcional e não é necessário para começar.

## 5. Conectar a IA

Se você já usa o Codex no VS Code, abra o painel dele com este workspace ativo. Se ainda não usa, siga a instalação pela documentação oficial da OpenAI:

https://developers.openai.com/codex/ide/

O Codex deve ser a extensão/integração da OpenAI. Instale/ative e faça login quando solicitado no próprio aplicativo. Não é preciso colocar chave ou senha em nenhum arquivo do jogo para seguir este fluxo.

O assistente da IDE trabalha com os arquivos e as permissões disponíveis na sessão local. Esta conversa do navegador não ganha acesso à sua Área de Trabalho ao configurar o VS Code, e o histórico desta conversa não é transferido automaticamente.

Copie no painel do Codex:

```text
Este é o projeto Godot do Ecos do Véu. Leia CONTEXTO_IA_GODOT.md, README.md e project.godot antes de editar. Identifique os scripts da campanha lateral e do modo clássico. Confira a versão do Godot disponível e explique os testes existentes. Por enquanto, apenas confirme o entendimento, sem alterar o jogo.
```

Depois, você pode pedir mudanças concretas no mesmo painel, por exemplo:

```text
Ajuste o HUD da campanha para que vida, mana/fúria e objetivo fiquem legíveis. Preserve as regras e o formato do save. Faça a alteração nos scripts, execute as verificações pertinentes que estiverem disponíveis e informe o que mudou e como validar no Godot.
```

## 6. Executar e testar

Com Godot Tools instalado e o executável configurado:

- **F5 no VS Code:** use o perfil **Ecos do Veu - executar e depurar**.
- **Ctrl + Shift + P → Tarefas: Executar Tarefa:** escolha uma das tarefas Godot incluídas.
- **F5 no Godot:** continua executando a cena inicial como antes.

As seis tarefas disponíveis abrem o editor, executam o jogo, conferem a importação dos scripts e executam as três suítes de testes do projeto.

Não é necessário executar o jogo simultaneamente pelos dois editores. Para sugestões de código, basta manter o editor Godot aberto no projeto.

## Como conferir a conexão

1. Abra `scripts/main.gd` no VS Code.
2. Confira se o arquivo é reconhecido como **GDScript**.
3. Verifique se Godot Tools se conecta ao servidor de linguagem.
4. Coloque um breakpoint numa função chamada ao iniciar a jornada e execute o perfil de depuração.
5. Faça uma pequena alteração autorizada, salve e confirme o comportamento no jogo.

Se não conectar, confira: pasta correta com `project.godot`, Godot aberto no mesmo projeto, caminho do executável, extensão habilitada e porta LSP correspondente. Envie um print do aviso se precisar de ajuda.

## Validação deste pacote

O JSON do workspace e os caminhos das tarefas foram conferidos. Um editor Godot 4.6.3 foi iniciado sem janela neste ambiente e respondeu corretamente ao pedido LSP initialize em 127.0.0.1:6005, a porta configurada no workspace. Os argumentos das tarefas correspondem às suítes já existentes e anteriormente executadas no Godot 4.6.3. Não havia VS Code nem instalação Windows neste ambiente para validar a conexão de ponta a ponta. Instalar as extensões, escolher o executável e configurar o editor externo precisam ser concluídos no seu computador.

## Fontes oficiais consultadas

- Godot, editor externo: https://docs.godotengine.org/en/stable/tutorials/editor/external_editor.html
- Godot Tools, configuração e depuração: https://github.com/godotengine/godot-vscode-plugin/blob/master/README.md
- Godot Tools, nomes das configurações: https://github.com/godotengine/godot-vscode-plugin/blob/master/package.json
- Documentação oficial da OpenAI, Codex na IDE: https://developers.openai.com/codex/ide/
