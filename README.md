<div align="center">

# Ecos do Véu
### A Guerra dos Treze Selos

**Um RPG 2D de fantasia sombria — exploração, memória e escolhas em um mundo marcado por selos.**

[Começar a jogar](#executar-a-versão-principal) · [Como o save funciona](docs/SALVAMENTO.md) · [Versões](#qual-versão-está-aqui) · [Próximos passos](docs/ROADMAP.md)

![Java](https://img.shields.io/badge/Principal-Java%202D-9b6b37?style=flat-square)
![Estado](https://img.shields.io/badge/Estado-em%20desenvolvimento-476650?style=flat-square)
![Godot](https://img.shields.io/badge/Port-Godot%204-478cbf?style=flat-square)
![Planejado](https://img.shields.io/badge/Planejado-C%23%20%2B%20MonoGame-7d527f?style=flat-square)

</div>

![Grom, Guardião das Raízes: captura real do laboratório de combate](docs/capturas/grom-7-garra-execucao.png)

> Captura real de um ensaio controlado do jogo Java. O laboratório permite observar ataques e fases; a imagem não representa uma campanha inteira percorrida manualmente.

## O jogo

Assuma o papel de **Guerreiro ou Mago**, explore Eldoria, ajude seus habitantes e enfrente **Grom, Guardião das Raízes**. Entre a vila, a floresta, a caverna, as ruínas e o santuário, encontre missões, atalhos, equipamentos e decisões sobre o destino do primeiro selo.

O projeto nasceu como um trabalho de programação orientada a objetos em Java. O modo clássico por turnos continua disponível, ao lado da aventura lateral em tempo real. Esta organização reúne as linhas de desenvolvimento recuperadas sem misturar suas implementações.

## O que já funciona na versão principal

- **Duas classes jogáveis:** espada, defesa e fúria do Guerreiro; conjurações, mana, fogo e gelo do Mago.
- **Exploração lateral:** pulo variável, corrida, esquiva, plataformas, combate temporal e checkpoints.
- **Grom 7.0:** rig articulado, 11 ataques, três fases, sinais de preparação, núcleo vulnerável e laboratório de combate.
- **Casa de Lia:** ambiente interno, cama, despensa, receitas, ingredientes e refeições no inventário.
- **Progressão:** missões de NPCs, armas, poções, moedas e duas conclusões para o primeiro capítulo.
- **Persistência local:** continuar a jornada, validação de dados e cópia de segurança do último save válido.

A campanha principal ainda **não contém treze chefes concluídos**. Balanceamento humano, acabamento final e a migração futura continuam em desenvolvimento.

<table>
<tr><td><img src="docs/capturas/casa-lia-receitas.png" alt="Receitas na Casa de Lia" width="620"></td><td><img src="docs/capturas/selecao-v3.png" alt="Seleção de Guerreiro e Mago" width="620"></td></tr>
<tr><td>Casa de Lia: cozinhar e descansar.</td><td>Guerreiro ou Mago: estilos distintos de combate.</td></tr>
</table>

## Qual versão está aqui?

| Local | Tecnologia | Conteúdo e situação |
| --- | --- | --- |
| **Raiz deste repositório** | **Java2D / Swing** | **Versão principal recebida da pasta do computador:** primeiro capítulo, Casa de Lia e Grom 7.0. |
| [`archive/java-tres-capitulos/`](archive/java-tres-capitulos/) | Java2D / Swing | Outra linha da campanha: três capítulos, Grom, Véspera e Arquivista. Preservada separadamente. |
| [`godot/`](godot/) | Godot 4 / GDScript | Adaptação da campanha de três capítulos, com instruções e integração VS Code. Não inclui automaticamente o novo Grom/Casa de Lia da raiz. |
| [`archive/unity/`](archive/unity/) | Unity / C# | Adaptação histórica; mantida para consulta, sem validação atual no Unity. |
| [`docs/ROADMAP.md`](docs/ROADMAP.md) | C# / MonoGame WindowsDX / DirectX 11 | **Planejamento da próxima etapa.** Não foi encontrado projeto MonoGame compilável nos arquivos recebidos. IDE escolhida: Visual Studio Community 2026. |

Os saves dessas linhas não devem ser tratados como intercambiáveis. Veja a [origem dos arquivos](docs/ORIGEM_DAS_VERSOES.md) e a [documentação do salvamento](docs/SALVAMENTO.md).

## Executar a versão principal

Instale um **JDK 17 ou superior**. Para o adaptador de controle Xbox/XInput no Windows, use **JDK 22 ou superior**. O jogo Java não exige Unity, Godot, MonoGame ou banco de dados instalado.

No PowerShell, dentro da pasta do repositório:

```powershell
.\executar.ps1
```

Para apenas compilar, testar ou gerar o JAR:

```powershell
.\executar.ps1 -SomenteCompilar
.\executar.ps1 -Testar
.\executar.ps1 -Testar -Empacotar
java --enable-native-access=ALL-UNNAMED -jar out/EcosDoVeu-demo.jar
```

Se a política do PowerShell bloquear o script, revise a política local antes de executá-lo. O script usa `JAVA_HOME`, o JDK disponível no PATH ou um JDK em `%USERPROFILE%/.jdks`.

Também é possível abrir `src/Main.java` em uma IDE Java, incluindo `resources` no classpath e usando a raiz como diretório de trabalho. Para Linux/macOS, o [script de verificação](scripts/verificar-java.sh) compila e roda os testes sem interface.

**Para o port Godot:** importe [`godot/project.godot`](godot/project.godot) no Godot 4 e execute o projeto. Veja os detalhes no [guia do port](godot/README.md).

## Controles essenciais

| Tecla | Ação |
| --- | --- |
| A / D ou ← / → | Andar |
| Espaço | Pular |
| Shift | Esquivar ao pressionar; correr ao manter |
| J / K / L | Ataque / especial / defesa |
| U / R | Gelo / meditação do Mago |
| E | Interagir, conversar e descansar |
| H / I | Poção / inventário |
| O / M | Diário / mapa |
| Esc / F11 | Pausa / tela cheia |

A Casa de Lia usa **E**, setas e **Enter** para suas interações. O adaptador XInput está implementado para Windows/Java 22+, mas o hardware não foi testado nesta consolidação. Controles completos e particularidades estão no [guia Java](docs/JAVA.md).

## Organização do código

| Pasta | Responsabilidade |
| --- | --- |
| `src/model/` | Personagens, itens, mapas, física e poses. |
| `src/controller/` | Campanha, combate, IA, regras e laboratório de Grom. |
| `src/view/` | Telas, entrada, desenho e interface Swing/Java2D. |
| `src/persistence/` | Leitura, validação e gravação do save local. |
| `resources/` | Imagens, atlas e documentos de origem dos recursos. |
| `tests/` | Verificações automatizadas de sistemas e apresentação. |
| `docs/` | Relatórios, capturas, créditos e planos de desenvolvimento. |
| `archive/` | Linhas anteriores preservadas. |

## Documentação e colaboração

- [Save: formato, backup, morte e diferenças entre versões](docs/SALVAMENTO.md)
- [Grom 7.0: combate, fases, testes e limites](docs/GROM_7_0_COMBATE.md)
- [Validação desta consolidação](docs/VALIDACAO.md)
- [Plano em duas etapas e prompts para desenvolvimento com IA](docs/PROMPTS_DESENVOLVIMENTO.md)
- [Como contribuir](CONTRIBUTING.md) · [Histórico desta organização](CHANGELOG.md)
- [Créditos, imagens de referência e licenças](docs/RECURSOS_E_CREDITOS.md)

O projeto é acadêmico e experimental. Tornar o código público não atribui automaticamente uma licença de software ou de arte: consulte os créditos antes de reutilizar materiais.
