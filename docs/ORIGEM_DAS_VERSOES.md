# Origem e preservação das versões

A consolidação de 15/12/2026 reuniu os arquivos efetivamente recebidos nesta conversa e os pacotes recuperados do projeto. Não houve acesso remoto ao Windows: a pasta do computador chegou pelo anexo `Ecos Do Vel.zip`.

| Material | Destino |
| --- | --- |
| `Ecos Do Vel.zip` → `Trabalho_Rpg.zip` | Java principal na raiz, com Grom 7.0 e Casa de Lia. Datas internas dos arquivos chegam a 26/11/2026. |
| `Trabalho_Rpg_Java.zip` | `archive/java-tres-capitulos/`, linha alternativa com campanha ampliada. |
| `EcosDoVeu_Godot_Corrigido.zip` | `godot/`, port de três capítulos em GDScript. |
| `EcosDoVeu_Integracao_VSCode_IA.zip` | Instruções/contexto e workspace dentro de `godot/`. |
| `EcosDoVeu_Migracao_Unity.zip` | `archive/unity/`, adaptação C# anterior. |
| Referências de dragões da pasta recebida | `referencias/dragoes/`, identificadas como referências externas. |
| Direção discutida na conversa | `ROADMAP.md` e `PROMPTS_DESENVOLVIMENTO.md`, com C# + MonoGame WindowsDX. |

Os hashes SHA-256 e tamanhos dos pacotes de origem estão em [ORIGEM_ARQUIVOS.json](ORIGEM_ARQUIVOS.json). Os nomes “Vel” e “Véu” foram mantidos no inventário conforme recebidos, sem criar jogos diferentes por erro de grafia.

O histórico existente do repositório foi preservado; esta organização foi preparada como uma nova atualização. Não se importou o diretório `.git` aninhado do ZIP. Normalização de quebras de linha e documentação não alteram a intenção dos códigos de origem.

Ficaram fora do Git: instalador `VisualStudioSetup.exe`, arquivos compilados/JARs, logs, caches de IDE/engines, saves pessoais, backups e ZIPs de origem. São materiais locais ou geráveis, e não necessários à compreensão e compilação do fonte. As capturas e os recursos do jogo foram preservados.

**Linhas divergentes:** a versão do computador tem os novos sistemas de Grom e da casa, enquanto outra linha tem mais capítulos. Elas não foram fundidas automaticamente. Portar ambos exige conciliar mapas, estados, regras e formatos de save.

**Limite da recuperação:** não foi encontrado fonte MonoGame, solução Visual Studio ou projeto `.csproj` MonoGame nos arquivos recebidos. Planejamento da conversa foi documentado como planejamento. Imagens exibidas apenas no chat não foram reconstruídas nem atribuídas como arquivos que não recebemos.

Duas sequências GIF grandes são preservadas em partes sem perda de bytes; [reconstrução e verificação](capturas/originais/README.md).

Caminhos pessoais do Windows encontrados em relatórios e documentos de origem foram removidos ou substituídos por marcadores na cópia pública; os resultados e a atribuição dos recursos foram preservados.
