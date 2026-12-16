# Case do Bardo (apresentação para Behance e portfólio)

27 slides de 1920 × 1080, sobre identidade visual, pesquisa, telas, decisões de UX e programação do Bardo.

| Pasta ou arquivo | O que é | Para quê |
|---|---|---|
| `slides/01-capa.svg` … `slides/27-obrigado.svg` | Um SVG por slide | Abrir no Figma: cada arquivo vira um frame editável |
| `bardo-case-completo.svg` | Os 27 slides empilhados (1920 × 29160) | Um frame único, longo, para montar o projeto no Behance |
| `imagens/*.jpg` | Os slides prontos em imagem (1920 × 1080) | Subir direto no Behance ou usar numa apresentação |
| `assets/` | As telas e ilustrações recortadas do Figma do Bardo | Fonte das imagens que aparecem dentro dos slides |

## Abrir no Figma

1. No Figma, arraste os arquivos de `slides/` para a página (ou **Arquivo → Importar**). Cada SVG vira um frame.
2. Os textos continuam como texto editável. As fontes são **Fredoka**, **Onest**, **Inter** e **Roboto Mono**, todas do Google Fonts, já disponíveis no Figma.
3. Logotipo, Tom, ícones, braço do violão, gráficos e cards são vetores. As telas do app são imagens (recortes do Figma do Bardo), dentro de molduras de celular vetoriais.

## Antes de publicar

- **Créditos (slide 27):** troque os três "Nome Sobrenome" pelos nomes da equipe e pelos papéis de cada um.
- **Fotos dos cards e dos tutoriais:** ainda falta registrar de onde vêm (CLAUDE.md, seções 13 e 15). Confira a licença antes de publicar o case.
- As telas foram exportadas do Figma em 1× (o que o acesso desta sessão permitiu). Para ficarem mais nítidas, substitua a imagem de cada tela no Figma por uma exportação em 2× do frame original.

## Behance

- Suba as imagens de `imagens/` na ordem dos números, uma abaixo da outra; ou exporte o frame de `bardo-case-completo.svg` em PNG 1×.
- Capa do projeto no Behance: use `imagens/01-capa.jpg`.

## Gerar de novo

Os slides são gerados pelos scripts de `tools/case/` (Python 3 com Pillow; as fontes vêm de `app/src/main/res/font`):

```bash
python3 tools/case/make.py
```

Para gerar as imagens de novo (usa o Chromium e o Playwright):

```bash
node tools/case/render.js "$PWD/docs/case/imagens" 1
```

Os números do case (testes, telas, PRs, versões) foram contados em 2026-12-08, na `main`. Os valores do BKT, as faixas e as regras da aula vêm do `CLAUDE.md`.
