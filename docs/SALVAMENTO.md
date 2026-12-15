# Como funciona o save

## Versão principal: Java

**Não existe banco de dados SQL identificado nesta implementação.** A persistência da campanha usa `java.util.Properties`, em um arquivo local de texto: `saves/ecos-do-veu.properties`.

Os responsáveis são [`MundoAcao.dadosSave/salvar/carregar`](../src/controller/MundoAcao.java) e [`GerenciadorSave`](../src/persistence/GerenciadorSave.java). O modo clássico é separado e não ganhou esse salvamento de campanha.

| Dados | Exemplos |
| --- | --- |
| Identidade e evolução | Versão do formato (`1`), classe, nome, XP e vida. |
| Recursos | Mana ou fúria, moedas e mortes. |
| Localização | Mapa e posição atual, mapa e posição do checkpoint. |
| Progresso | Fatos de missões, objetos recolhidos, inimigos derrotados e escolhas do selo. |
| Inventário | Armas, poções, ingredientes, receitas preparadas e índice da arma equipada. |
| Configuração da campanha | Dificuldade. |

A Casa de Lia participa da validação: suas posições não podem atravessar móveis ou sair da área permitida; a despensa inicial não pode ser recompensada repetidamente. O fluxo também registra uma derrota de Grom ainda em resolução quando necessário.

### Da memória até o arquivo

1. Uma transição, descanso, entrega/decisão ou comando de salvar solicita a gravação.
2. `MundoAcao` transforma o estado em propriedades, sem serializar objetos Java executáveis.
3. `GerenciadorSave` valida versão, limites, IDs, inventário, coordenadas e consistência do progresso.
4. Os dados são escritos em um arquivo temporário na mesma pasta.
5. Se o save anterior for válido, ele é copiado para `.bak`. Um save já corrompido não deve substituir o último backup válido.
6. O temporário substitui o arquivo principal por movimento atômico quando suportado pelo sistema de arquivos. Existe fallback para substituição normal.

Na leitura, o arquivo precisa existir, ter até 64 KiB e passar pela validação. Um erro é informado; o jogo não restaura o backup silenciosamente. Para recuperação manual, feche o jogo, preserve uma cópia do arquivo com erro e copie `ecos-do-veu.properties.bak` para `ecos-do-veu.properties`.

### Morte e checkpoint

A morte desconta 15% das moedas e permite voltar ao último descanso com recursos restaurados. Itens, missões e recompensas obtidas permanecem. Inimigos derrotados continuam registrados para impedir repetição das recompensas.

O save não é criptografado, assinado nem sincronizado na nuvem. A validação protege a consistência básica dos dados; não constitui um sistema antitrapaça. Não há login, serviço remoto ou multiplayer persistente implementado aqui.

## Cada linha possui seu próprio contrato

| Versão | Persistência |
| --- | --- |
| Java principal | Properties v1; inclui Casa de Lia, ingredientes e alimentos. |
| Java de três capítulos | Properties da outra linha, com mapas e fatos próprios. Não trocar arquivos cegamente com a raiz. |
| Godot | `user://campanha.json` e backup, no diretório próprio `EcosDoVeuGodot`. Possui importador do Properties da campanha que originou o port. |
| Unity histórica | Implementação C# preservada em `archive/unity/EcosDoVeuUnity/Runtime/EcosSaveStore.cs`; não validada nesta sessão. |
| MonoGame futuro | Ainda não implementado nos arquivos recebidos. Formato/migração devem ser definidos e testados antes de trocar a versão principal. |

**O importador Godot não foi validado com os novos campos da Casa de Lia e do Grom 7.0.** Faça backup e não presuma compatibilidade só porque o campo `versao` é igual.

## Evidências

`AcaoTeste`, `CasaLiaTeste` e `GromCombateTeste` exercitam gravação/carga, validação e regressões de progresso em arquivos temporários. Veja os resultados atuais em [VALIDACAO.md](VALIDACAO.md). Saves pessoais foram mantidos fora do Git.
