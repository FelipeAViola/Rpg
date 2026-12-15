# Validação da consolidação — 15/12/2026

## Java principal: versão da pasta do computador

Os 65 fontes de produção e 17 fontes de teste compilaram com OpenJDK **21.0.13.1**, usando o módulo `jdk.compiler` porque o launcher `javac` não está no PATH deste ambiente. Essa execução valida compilação e testes no alvo Java 21; não comprova compilação com `--release 17` neste runtime.

As dez suítes principais terminaram com código de saída zero em modo sem janela:

| Suíte | Resultado observado |
| --- | --- |
| `ItensInventarioTeste` | 42 verificações aprovadas. |
| `AcaoTeste` | 50 verificações de física, combate, campanha e save. |
| `CasaLiaTeste` | Casa, colisões, cama, três receitas, inventário e save nas duas classes. |
| `ApresentacaoTeste` | 24 verificações aprovadas. |
| `MagoVisualTeste` | 85 verificações aprovadas. |
| `VegetaisTeste` | Vegetais, antecipação, espinhos e renderização sem desktop aprovados. |
| `SoldadoVisualTeste` | 121 verificações aprovadas. |
| `GromSoloTeste` | 858 amostras; erro máximo de apoio de 0,638 unidade. |
| `GromCombateTeste` | 6.088 verificações aprovadas. |
| `GromBalanceamentoTeste` | Agentes Guerreiro e Mago venceram; agente sem reação perdeu. |

Os tempos simulados das vitórias foram aproximadamente **97,48 s e 101,53 s**. São resultados de agentes automatizados, não duração de uma campanha humana nem medição de FPS.

Não foram executados os testes com `Robot`, um controle físico, reprodução sonora humana ou um percurso manual completo. As capturas existentes foram preservadas, não produzidas por uma sessão humana nesta organização. O adaptador XInput exige Windows e Java 22+; não foi validado neste Linux/Java 21.

## Java da campanha de três capítulos

A linha preservada em `archive/java-tres-capitulos/` compilou e passou nas cinco suítes executadas: ItensInventario (42), Acao (67), Apresentacao (24), MagoVisual (85) e Jogabilidade (36), totalizando **254 verificações**. Esse total pertence à linha arquivada, não à raiz atual.

## Godot

O port foi importado no **Godot 4.7.2**, com testes sem janela:

- Regras/campanha: **168 verificações aprovadas, zero falhas**.
- Interface: **41 botões conferidos, zero falhas**.
- Campanha clássica: Guerreiro e Mago chegaram à vitória na sala 6, respectivamente em 29 e 22 turnos.

Na primeira execução apareceram erros de decodificação WebP das texturas importadas, apesar da aprovação das regras. Os arquivos fonte de imagem estavam íntegros. A configuração `rendering/textures/lossless_compression/force_png=true` foi aplicada; após regenerar somente o cache de importação, os testes de regras e interface terminaram sem esses erros. O cache não faz parte do Git. [Referência do ProjectSettings](https://docs.godotengine.org/en/stable/classes/class_projectsettings.html).

Não houve exportação Windows, teste com gamepad físico ou comparação visual humana completa do port.

## Documentação e publicação

As instruções, caminhos locais dos links e inventário de arquivos foram verificados. Uma busca por padrões conhecidos de credenciais foi executada antes da publicação. Instaladores, saves pessoais, compilados e caches não entram na árvore publicada; o histórico Git anterior é mantido.

A adaptação Unity não foi compilada. Nenhuma compilação MonoGame foi possível porque não há fonte MonoGame nos materiais recebidos. Esses limites estão indicados na página inicial.
