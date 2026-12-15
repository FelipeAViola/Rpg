# Arte do Soldado das Raízes

Recursos originais gerados com a skill `imagegen`, usando a ferramenta integrada. Nenhum sprite de jogo comercial foi baixado. Referências locais: `ecos-v2/mago-atlas.png` para acabamento, iluminação e proporções; `ecos-v5/soldado.png` para continuidade do conceito. Os arquivos anteriores permanecem preservados.

## Arquivos usados

- `atlas.png`: grade proporcional 8 × 4. Repouso, alerta, dano, recuo, preparação das duas garras, contato e seguimento dos golpes, recuperação e seis estágios de desintegração. A linha 1 contém o primeiro estudo de caminhada e corrida, substituído na reprodução pelo atlas dedicado abaixo.
- `locomocao.png`: grade proporcional 8 × 2. Oito poses consecutivas de caminhada e oito de corrida, com flexão dos joelhos, balanço dos braços e inclinação do tronco.

São **40 poses utilizadas**. Os oito estudos de locomoção do primeiro arquivo não são carregados no cache de quadros normalizados. O jogo mantém o corpo físico original e normaliza uma vez os pés e a escala visual (76 unidades de altura na pose de referência). O alinhamento horizontal usa o centro fixo da célula para não oscilar com o pé que avança. Nenhuma ampliação de sprite de baixa resolução é usada para criar detalhes.

O renderizador reduz e guarda os quadros em 128 × 104, com margem transparente para braços e efeitos. As imagens de origem são lidas pelo `AssetManager` existente, uma vez. A ferramenta de geração não oferece garantia de anatomia perfeita em todos os intermediários: a aprovação artística é feita pelas capturas em jogo, e o atlas pode receber retoques mantendo estas grades.

## Fontes de geração

1. Atlas inicial: `exec-cb5c698c-7eb2-498d-b3ce-b4ff190b9a22.png`.
2. Limpeza de transparência selecionada como `atlas.png`: `exec-8669c745-57c1-4b61-a90f-bd23ade8743d.png`.
3. Locomoção dedicada: `exec-cb7a0c77-608d-4070-90e6-21c9515fec5e.png`.

Originais em `[pasta-local]/.codex/generated_images/01a1ebdd-2e14-7b93-9d9c-30718b199a0b/`, sem dependência dessa pasta na execução do jogo.

## Direção aplicada

Humanoide orgânico de madeira, pernas de raízes entrelaçadas, braços de casca e tendões de cipó, garras, ombros de musgo, cabeça monstruosa e pequenos olhos verdes. Madeira castanha, fendas escuras, folhas oliva, luz superior esquerda e sombras frias; pintura digital de fantasia medieval compatível com os atlas dos protagonistas. Corpo inteiro em vista lateral de três quartos voltado à direita; o jogo espelha a direção quando necessário. Sem roupas de cavaleiro, armas, chão ou fundo embutido.

O primeiro pedido exigiu 32 poses em grade 8 × 4 com ações distintas, escala constante e pés na mesma linha. Uma segunda passagem removeu resíduos de matte e halos. O último pedido produziu os 16 intermediários dedicados de locomoção mantendo o mesmo desenho. A transparência e a diferença de pixels entre todas as células são verificadas por `SoldadoVisualTeste`.
