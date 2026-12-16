"""Builds the Bardo case study as SVG (docs/case): one file per slide (1920 x 1080, one Figma frame
each) and one tall file with every slide stacked, for a single Behance-style page.

    python3 tools/case/build_case.py
"""

import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from svgkit import *  # noqa: E402,F401,F403

OUT = os.path.join(REPO, "docs", "case")
SLIDES = []
TOTAL = 27


def slide(slug, name):
    def deco(fn):
        SLIDES.append((slug, name, fn))
        return fn
    return deco


def chrome(sl, section, bg, dark):
    """Background, section label and footer shared by every slide."""
    sl.add(rect(0, 0, 1920, 1080, bg))
    ink = WHITE if dark else INK
    muted = MUTED_DK if dark else MUTED_LT
    lab = f"{sl.num:02d}"
    sl.add(group(
        text(120, 112, lab, "Fredoka", 22, 600, YEL if dark else TEAL)
        + text(160, 112, section.upper(), "Onest", 18, 600, muted, ls=2.2),
        "rótulo da seção"))
    sl.add(group(
        sparkle(128, 1018, 9, YEL)
        + text(146, 1024, "Bardo · case de produto", "Onest", 16, 500, muted)
        + text(1800, 1024, f"{sl.num:02d} / {TOTAL}", "Onest", 16, 500, muted, anchor="end"),
        "rodapé"))
    return ink, muted


def title(sl, x, y, s, size=60, fill=INK, width=1500, lh=1.12, name="título"):
    svg, h = para(x, y, width, s, "Fredoka", size, 600, fill, lh, accent=TEAL if fill == INK else YEL)
    sl.add(group(svg, name))
    return h


def pill(x, y, label, fill, ink, size=18, weight=600, pad=20, h=40, stroke=None):
    w = measure(label, "Onest", size, weight) + 2 * pad
    return (rect(x, y, w, h, fill, r=h / 2, stroke=stroke, sw=1.5)
            + text(x + w / 2, y + h / 2 + size * 0.36, label, "Onest", size, weight, ink, anchor="middle")), w


def note_card(sl, x, y, w, head, body, dark, num=None, size=19, accent=None):
    """Small decision card: a heading in Fredoka and a paragraph."""
    ink = WHITE if dark else INK
    muted = MUTED_DK if dark else MUTED_LT
    acc = accent or (YEL if dark else TEAL)
    yy = y
    out = ""
    if num:
        out += circle(x + 18, yy + 18, 18, acc) + text(x + 18, yy + 25, str(num), "Fredoka", 18, 600, TEAL_DP, anchor="middle")
        hx = x + 48
    else:
        out += rect(x, yy + 4, 6, 26, acc, r=3)
        hx = x + 20
    hs, hh = para(hx, yy, w - (hx - x), head, "Fredoka", 24, 600, ink, 1.2)
    out += hs
    yy += max(hh, 36) + 6
    bs, bh = para(hx, yy, w - (hx - x), body, "Onest", size, 400, muted, 1.4)
    out += bs
    sl.add(group(out, head[:40]))
    return yy + bh - y


# ======================================================================= 01 capa
@slide("capa", "01 Capa")
def s01(sl):
    sl.add(rect(0, 0, 1920, 1080, TEAL_DK))
    sl.add(circle(1430, 560, 430, TEAL_DP))
    sl.add(circle(1430, 560, 520, TEAL_DP, opacity=0.35))
    for cx, cy, r, o in [(980, 170, 22, 1), (1830, 250, 16, 1), (1065, 860, 14, 0.9), (1790, 900, 26, 1),
                         (210, 930, 12, 0.7), (870, 470, 10, 0.6)]:
        sl.add(sparkle(cx, cy, r, YEL, opacity=o))
    g, (w, h) = drawable(sl, "img_mascot_lute", 0, 0, h=760, layer="Tom com alaúde")
    sl.add(group(g, transform=f"translate({1430 - w / 2:.1f},{185:.1f})"))
    lg, (lw, lh) = drawable(sl, "img_logo_white", 120, 200, w=430, layer="logotipo")
    sl.add(lg)
    title(sl, 120, 200 + lh + 70, "O violão que __escuta__ você tocar.", 84, WHITE, 820, 1.05)
    s, _ = para(120, 600, 760, "Case de UX/UI e desenvolvimento de um tutor inteligente de violão para iniciantes: "
                "da pesquisa e da identidade visual até o app rodando no Android e no navegador.",
                "Onest", 26, 400, MUTED_DK, 1.45)
    sl.add(group(s, "subtítulo"))
    x = 120
    tags = ""
    for t in ["UX/UI", "Design de produto", "Ilustração", "Android · Web", "2026"]:
        p, w = pill(x, 800, t, "none", WHITE, 18, 600, 20, 42, stroke="#5E9EA3")
        tags += p
        x += w + 12
    sl.add(group(tags, "etiquetas"))
    sl.add(group(sparkle(128, 1018, 9, YEL) + text(146, 1024, "Projeto da disciplina de Design Digital", "Onest", 16, 500, MUTED_DK), "rodapé"))


# ======================================================================= 02 visão geral
@slide("visao-geral", "02 Visão geral")
def s02(sl):
    ink, muted = chrome(sl, "Visão geral", CREAM, False)
    title(sl, 120, 150, "Um professor de violão que __ouve__ o aluno e decide o próximo passo.", 60, INK, 820)
    s, h = para(120, 400, 760,
                "O Bardo ensina violão para quem nunca tocou. O aluno monta o acorde, toca e o app confere, "
                "pelo microfone, se cada corda saiu certa. Como um **sistema tutor inteligente**, ele guarda o que o "
                "aluno já domina e escolhe o exercício seguinte a partir disso.",
                "Onest", 24, 400, INK, 1.5)
    sl.add(group(s, "resumo"))
    s, h2 = para(120, 400 + h + 26, 760,
                 "Projeto da disciplina de Design Digital, feito por equipes de estudantes de Design "
                 "(identidade, interface, conteúdo e pesquisa), com o Claude como líder técnico.",
                 "Onest", 20, 400, MUTED_LT, 1.5)
    sl.add(group(s, "contexto"))
    sl.add(text(120, 862, "FERRAMENTAS E STACK", "Onest", 15, 700, MUTED_LT, ls=2))
    x, y = 120, 884
    chips = ""
    for t in ["Figma", "Kotlin", "Jetpack Compose", "Compose Multiplatform", "Supabase", "TarsosDSP", "GitHub Actions"]:
        p, w = pill(x, y, t, WHITE, INK, 16, 600, 16, 36, stroke="#D8E4E3")
        if x + w > 900:
            x, y = 120, y + 46
            p, w = pill(x, y, t, WHITE, INK, 16, 600, 16, 36, stroke="#D8E4E3")
        chips += p
        x += w + 10
    sl.add(group(chips, "ferramentas"))
    cards = [
        ("6 semanas", "de 27 de outubro a 9 de dezembro de 2026", TEAL_DK),
        ("3 aulas", "na primeira versão, com um acorde avaliado: o Mi menor", TEAL),
        ("Android + Web", "o mesmo código nos dois; a versão para iPhone está em preparação", TEAL_DP),
        ("Código aberto", "GPL-3.0, sem bibliotecas fechadas", WOOD),
    ]
    for i, (big, small, col) in enumerate(cards):
        cx = 1010 + (i % 2) * 400
        cy = 170 + (i // 2) * 330
        sl.add(group(
            rect(cx, cy, 370, 300, col, r=28)
            + sparkle(cx + 320, cy + 52, 16, YEL)
            + para(cx + 36, cy + 120, 300, big, "Fredoka", 44, 600, WHITE, 1.05)[0]
            + para(cx + 36, cy + 182, 300, small, "Onest", 19, 400, "#E3F1F1", 1.4)[0],
            f"número {big}"))
    sl.add(group(rect(1010, 840, 770, 110, WHITE, r=24, stroke="#D8E4E3", sw=1.5)
                 + text(1046, 884, "ENTREGAS", "Onest", 15, 700, MUTED_LT, ls=2)
                 + text(1046, 922, "Pesquisa · identidade · mascote · protótipo · app publicado", "Onest", 21, 600, INK),
                 "entregas"))


# ======================================================================= 03 problema
@slide("problema", "03 O problema")
def s03(sl):
    ink, muted = chrome(sl, "O problema", TEAL_DK, True)
    title(sl, 120, 150, "Quem aprende sozinho __não sabe__ se está tocando certo.", 64, WHITE, 1100)
    pains = [
        ("Ninguém escuta", "Vídeos e cifras mostram o que fazer, mas não conferem o som que saiu do violão."),
        ("Falta caminho", "O iniciante não sabe o que estudar em seguida, nem quando já pode avançar."),
        ("A culpa parece do aluno", "O acorde não soa e ele acha que o problema é ele, quando pode ser só o violão desafinado."),
    ]
    for i, (h, b) in enumerate(pains):
        x = 120 + i * 560
        sl.add(group(
            rect(x, 420, 520, 300, TEAL_DP, r=28)
            + text(x + 40, 492, f"0{i + 1}", "Fredoka", 40, 600, YEL)
            + para(x + 40, 520, 440, h, "Fredoka", 32, 600, WHITE, 1.15)[0]
            + para(x + 40, 580, 440, b, "Onest", 21, 400, MUTED_DK, 1.45)[0],
            f"dor {i + 1}"))
    sl.add(group(
        rect(120, 780, 1640, 170, YEL, r=28)
        + text(170, 840, "PERGUNTA DE DESIGN", "Onest", 16, 700, TEAL_DP, ls=2)
        + para(170, 856, 1540, "Como dar a um iniciante, sozinho em casa, o retorno de um professor que escuta?",
               "Fredoka", 40, 600, TEAL_DP, 1.15)[0],
        "pergunta de design"))
    g, (w, h) = drawable(sl, "img_tom_head_confused", 0, 0, h=250, layer="Tom confuso")
    sl.add(group(g, transform="translate(1500,110)"))


# ======================================================================= 04 benchmarking
@slide("benchmarking", "04 Benchmarking")
def s04(sl):
    ink, muted = chrome(sl, "Pesquisa · benchmarking", CREAM, False)
    title(sl, 120, 150, "O que as referências fazem bem, e o que __deixam de fora__.", 56, INK, 1000)
    sl.add(image(sl, 120, 330, 900, 322, "ref-board", r=20, layer="painel de referências"))
    sl.add(text(120, 690, "Painel de referências: apps de música, idiomas, hábitos e afinadores.", "Onest", 17, 500, MUTED_LT))
    sl.add(image(sl, 120, 720, 900, 267, "ref-benchmark", r=20, layer="análise de exercícios"))
    good = ["Passo a passo curto, como nos apps de idiomas", "Redundância que reforça o que está sendo ensinado",
            "Indicador dos dedos no braço do violão", "Progresso sempre visível", "Pausa fácil de achar"]
    bad = ["Pouca ou nenhuma teoria", "Nenhum retorno sobre o que o aluno tocou", "Afinador sem explicação"]
    x = 1100
    sl.add(text(x, 360, "O QUE LEVAMOS", "Onest", 16, 700, TEAL, ls=2))
    y = 384
    for t in good:
        sl.add(group(circle(x + 14, y + 16, 14, TEAL) + path(f"M{x + 7},{y + 16} l5,5 l9,-10", stroke=WHITE, sw=3)
                     + para(x + 42, y, 640, t, "Onest", 21, 500, INK, 1.4)[0], "acerto " + t[:20]))
        y += 48
    y += 26
    sl.add(text(x, y, "O QUE FALTAVA", "Onest", 16, 700, RED, ls=2))
    y += 24
    for t in bad:
        sl.add(group(circle(x + 14, y + 16, 14, RED) + path(f"M{x + 9},{y + 11} l10,10 M{x + 19},{y + 11} l-10,10", stroke=WHITE, sw=3)
                     + para(x + 42, y, 640, t, "Onest", 21, 500, INK, 1.4)[0], "falta " + t[:20]))
        y += 48
    sl.add(group(rect(x, 820, 680, 160, TEAL_DK, r=24)
                 + text(x + 32, 862, "OPORTUNIDADE", "Onest", 15, 700, YEL, ls=2)
                 + para(x + 32, 878, 620, "Juntar a clareza visual das referências com um retorno de verdade, corda por corda.",
                        "Fredoka", 27, 600, WHITE, 1.2)[0], "oportunidade"))


# ======================================================================= 05 arquitetura
@slide("arquitetura", "05 Arquitetura e fluxos")
def s05(sl):
    ink, muted = chrome(sl, "Arquitetura da informação", CREAM, False)
    title(sl, 120, 150, "Uma trilha clara: do primeiro acesso ao resultado da aula.", 56, INK, 1100)
    steps = ["Splash", "Boas-vindas", "Conta", "Personalização", "Home", "Trilha", "Aula", "Exercício", "Resultado"]
    x0, y0, bw, gap = 120, 330, 164, 20
    flow = ""
    for i, s in enumerate(steps):
        x = x0 + i * (bw + gap)
        col = TEAL_DK if i < 4 else (TEAL if i < 6 else YEL)
        tc = WHITE if i < 6 else TEAL_DP
        flow += rect(x, y0, bw, 76, col, r=38) + text(x + bw / 2, y0 + 45, s, "Onest", 18, 650, tc, anchor="middle")
        if i < len(steps) - 1:
            flow += arrow(x + bw + 3, y0 + 38, x + bw + gap - 3, y0 + 38, TEAL_DP, 2, 7)
    lx = x0 + 5 * (bw + gap) + bw / 2
    rx = x0 + 8 * (bw + gap) + bw / 2
    flow += path(f"M{rx},{y0 + 80} C{rx},{y0 + 150} {lx},{y0 + 150} {lx},{y0 + 86}", stroke=TEAL_DP, sw=2, )
    flow += path(f"M{lx - 7},{y0 + 96} L{lx},{y0 + 84} L{lx + 7},{y0 + 96}", stroke=TEAL_DP, sw=2)
    flow += text((lx + rx) / 2, y0 + 150, "próxima recomendação", "Onest", 16, 500, MUTED_LT, anchor="middle")
    flow += text(x0, y0 - 18, "PRIMEIRO ACESSO", "Onest", 14, 700, MUTED_LT, ls=2)
    flow += text(x0 + 4 * (bw + gap), y0 - 18, "ÁREA DE APRENDIZADO", "Onest", 14, 700, MUTED_LT, ls=2)
    sl.add(group(flow, "fluxo principal"))
    cols = [
        ("Conteúdos", ["Aulas, do básico ao avançado", "Tutoriais em vídeo", "Fundamentos: partes, postura, afinação",
                       "Acordes com diagramas", "Ritmos e músicas", "Exercícios práticos"]),
        ("Funcionalidades", ["Trilha de aprendizado", "Reconhecer acertos e erros do toque", "Progresso e estrelas",
                             "Perfil e personalização", "Lembretes de prática", "Tamanho da fonte e contraste"]),
    ]
    for i, (h, items) in enumerate(cols):
        x = 120 + i * 440
        sl.add(text(x, 560, h, "Fredoka", 30, 600, INK))
        bullets(sl, x, 586, 400, items, 20, INK, TEAL if i == 0 else YEL, 10)
    sl.add(image(sl, 1030, 540, 750, 440, "flow-diagram", r=20, crop_top=True, layer="fluxogramas do Figma"))
    sl.add(group(rect(1030, 924, 750, 56, TEAL_DP, opacity=0.88) +
                 text(1056, 960, "Fluxogramas no Figma: entrada, primeiro acesso, home e lição", "Onest", 18, 500, WHITE),
                 "legenda fluxogramas"))
    sl.defs.append("")


# ======================================================================= 06 wireframes
@slide("wireframes", "06 Wireframes e telas")
def s06(sl):
    ink, muted = chrome(sl, "Wireframes → alta fidelidade", TEAL_DP, True)
    title(sl, 120, 150, "Do rabisco em cinza às telas finais, em pé e deitadas.", 56, WHITE, 1100)
    sl.add(image(sl, 120, 320, 560, 589, "wireframes", r=22, layer="wireframes"))
    sl.add(text(120, 950, "Wireframes em escala de cinza, com grade de 4 px", "Onest", 18, 500, MUTED_DK))
    sl.add(arrow(712, 614, 772, 614, YEL, 4, 16))
    mosaic = ["scr-splash", "scr-welcome-1", "scr-login", "scr-q-played", "scr-home", "scr-tuner-ok",
              "scr-parts-module", "scr-your-turn", "scr-parts-exercise", "scr-q-week"]
    for i, n in enumerate(mosaic):
        x = 800 + (i % 5) * 202
        y = 320 + (i // 5) * 300 - (20 if i % 2 else 0)
        sl.add(image(sl, x, y, 182, 280, n, r=16, crop_top=True, layer=n))
    sl.add(text(800, 950, "Alta fidelidade: boas-vindas, conta, personalização, home, afinador e Módulo 1", "Onest", 18, 500, MUTED_DK))


# ======================================================================= 07 conceito
@slide("conceito", "07 Sistema tutor inteligente")
def s07(sl):
    ink, muted = chrome(sl, "O conceito", TEAL_DK, True)
    title(sl, 120, 150, "Um __sistema tutor inteligente__ em quatro camadas.", 60, WHITE, 1300)
    layers = [
        ("Domínio", "O violão", "Notas, cordas, acordes e a escuta do microfone, uma corda por vez.", TEAL),
        ("Aluno", "O que ele já sabe", "O domínio de cada acorde (BKT) e o histórico de tentativas.", ORG),
        ("Tutoria", "A pedagogia", "Qual exercício vem depois, quando dar dica, quando avançar.", YEL),
        ("Interface", "As telas", "Mostra o que a Tutoria decidiu, e nunca decide sozinha.", WHITE),
    ]
    for i, (h, sub, b, col) in enumerate(layers):
        x = 120 + i * 420
        sl.add(group(
            rect(x, 330, 390, 330, TEAL_DP, r=28)
            + rect(x, 330, 390, 12, col, r=6)
            + text(x + 36, 410, sub.upper(), "Onest", 15, 700, MUTED_DK, ls=2)
            + text(x + 36, 462, h, "Fredoka", 44, 600, WHITE)
            + para(x + 36, 492, 320, b, "Onest", 21, 400, MUTED_DK, 1.45)[0],
            f"camada {h}"))
    flow = [("Microfone", WHITE), ("Detecção da nota", TEAL), ("Atualiza o domínio", ORG),
            ("Decide o próximo passo", YEL), ("Feedback na tela", WHITE)]
    x = 120
    y = 740
    out = text(120, 722, "UMA TENTATIVA, DE PONTA A PONTA", "Onest", 15, 700, MUTED_DK, ls=2)
    ws = [measure(t, "Onest", 20, 600) + 48 for t, _ in flow]
    gap = (1680 - sum(ws)) / (len(flow) - 1)
    for i, ((t, col), w) in enumerate(zip(flow, ws)):
        out += rect(x, y, w, 56, "none", r=28, stroke=col, sw=2) + text(x + w / 2, y + 35, t, "Onest", 20, 600, WHITE, anchor="middle")
        if i < len(flow) - 1:
            out += arrow(x + w + 10, y + 28, x + w + gap - 10, y + 28, YEL, 2.5, 9)
        x += w + gap
    sl.add(group(out, "fluxo de uma tentativa"))
    sl.add(group(rect(120, 860, 1680, 100, TEAL_DP, r=24)
                 + para(160, 891, 1600, "**Por que importa para o design:** cada tela tem um dono. A interface só mostra; "
                        "decidir é da pedagogia. Isso manteve as telas simples e as regras testáveis.",
                        "Onest", 22, 400, WHITE, 1.45, accent=YEL)[0], "por que importa"))


# ======================================================================= 08 logotipo
@slide("logotipo", "08 Logotipo")
def s08(sl):
    ink, muted = chrome(sl, "Identidade visual · marca", CREAM, False)
    title(sl, 120, 150, "Bardo: o músico que acompanha a jornada.", 56, INK, 900)
    sl.add(rect(120, 320, 860, 420, WHITE, r=32, stroke="#E3E8E4", sw=1.5))
    g, (w, h) = drawable(sl, "img_logo_color", 0, 0, w=560, layer="logotipo colorido")
    sl.add(group(g, transform=f"translate({550 - w / 2:.1f},{530 - h / 2:.1f})"))
    sl.add(rect(120, 770, 420, 210, TEAL, r=32))
    g, (w, h) = drawable(sl, "img_logo_white", 0, 0, w=270, layer="logotipo branco")
    sl.add(group(g, transform=f"translate({330 - w / 2:.1f},{875 - h / 2:.1f})"))
    sl.add(rect(560, 770, 420, 210, TEAL_DK, r=32))
    g, (w, h) = drawable(sl, "ic_launcher_foreground", 0, 0, w=230, layer="ícone do app")
    sl.add(group(rect(0, 0, 150, 150, TEAL_DK, r=38) + group(g, transform=f"translate({75 - w / 2:.1f},{75 - h / 2:.1f})"),
                 "ícone", transform="translate(612,800)"))
    sl.add(text(790, 860, "Ícone do app", "Fredoka", 24, 600, WHITE))
    sl.add(para(790, 872, 170, "A cabeça do Tom, adaptável a qualquer celular", "Onest", 16, 400, MUTED_DK, 1.35)[0])
    x = 1060
    blocks = [
        ("O nome", "Bardo era o poeta-músico que viajava contando histórias. O nome promete companhia na jornada, não uma prova."),
        ("A nota no B", "A primeira letra nasce de uma nota musical: o assunto do app está dentro do nome."),
        ("O brilho", "A estrela de quatro pontas ao lado do nome marca as conquistas e volta em todo o app: no splash, na gola do Tom, nas estrelas das aulas."),
        ("Formas redondas", "Cantos arredondados e a fonte Fredoka deixam a marca leve, para quem tem medo de começar."),
    ]
    y = 330
    for h, b in blocks:
        y += note_card(sl, x, y, 720, h, b, False) + 34


# ======================================================================= 09 cores e tipografia
@slide("cores-tipografia", "09 Cores e tipografia")
def s09(sl):
    ink, muted = chrome(sl, "Identidade visual · cores e tipos", WHITE, False)
    title(sl, 120, 150, "Verde-azulado para estudar, amarelo para agir.", 56, INK, 1200)
    sw = [
        ("Primária", TEAL, "Splash, links e destaques", WHITE),
        ("Primária escura", TEAL_DK, "Fundo das telas e títulos", WHITE),
        ("Profunda", TEAL_DP, "Cartões e respostas", WHITE),
        ("Secundária", YEL, "Botão principal e estrelas", TEAL_DP),
        ("Laranja", ORG, "Afinado e cordas a tocar", TEAL_DP),
        ("Madeira", WOOD, "Braço do violão", WHITE),
        ("Campo", GRAY, "Fundo dos campos", INK),
        ("Erro", RED, "Corda errada", WHITE),
    ]
    for i, (n, hx, use, on) in enumerate(sw):
        x = 120 + (i % 4) * 238
        y = 300 + (i // 4) * 300
        sl.add(group(
            rect(x, y, 218, 160, hx, r=22, stroke="#E3E8E4" if hx == GRAY else None)
            + text(x + 20, y + 140, hx.upper(), "Inter", 17, 600, on)
            + text(x, y + 196, n, "Fredoka", 22, 600, INK)
            + para(x, y + 206, 218, use, "Onest", 16, 400, MUTED_LT, 1.35)[0],
            f"cor {n}"))
    pairs = [("Branco sobre primária escura", WHITE, TEAL_DK), ("Profunda sobre secundária", TEAL_DP, YEL),
             ("Branco sobre primária", WHITE, TEAL), ("Primária sobre branco", TEAL, WHITE)]
    y = 920
    sl.add(text(120, 905, "CONTRASTE (WCAG 2.1)", "Onest", 14, 700, MUTED_LT, ls=2))
    out = ""
    for i, (lab, fg, bg) in enumerate(pairs):
        c = contrast(fg, bg)
        x = 120 + i * 238
        ok = "AA" if c >= 4.5 else ("AA texto grande" if c >= 3 else "não passa")
        out += rect(x, y, 56, 56, bg, r=12, stroke="#D8E4E3", sw=1) + text(x + 28, y + 38, "Aa", "Fredoka", 24, 600, fg, anchor="middle")
        out += text(x + 68, y + 24, f"{c:.1f}:1".replace(".", ","), "Inter", 20, 700, INK)
        out += text(x + 68, y + 48, ok, "Onest", 15, 600, INK if c >= 4.5 else (WOOD if c >= 3 else RED))
    sl.add(group(out, "contraste"))
    x = 1110
    sl.add(rect(1080, 290, 720, 690, CREAM, r=28))
    types = [
        ("Fredoka", 600, "Títulos", "Fredoka SemiBold · 24 a 32", "Bem vindo de volta!"),
        ("Onest", 400, "Texto e botões", "Onest Regular e SemiBold · 14 a 20", "Toque a corda da vez."),
        ("Inter", 700, "Números e dados", "Inter · afinador e resultados", "84% · 440 Hz · 30 cents"),
    ]
    y = 330
    for fam, wt, role, spec, sample in types:
        sl.add(group(
            text(x, y + 22, role.upper(), "Onest", 14, 700, TEAL, ls=2)
            + text(x, y + 98, "Aa", fam, 76, wt, INK)
            + text(x + 150, y + 64, sample, fam, 30 if fam != "Inter" else 26, wt, INK)
            + text(x + 150, y + 98, spec, "Onest", 17, 400, MUTED_LT),
            f"fonte {fam}"))
        y += 160
    sl.add(para(x, 820, 650, "Cores e fontes vivem só no tema do app (BardoTheme): nenhuma tela escreve uma cor "
                "direto. Trocar a paleta mexe em um único arquivo.", "Onest", 18, 400, MUTED_LT, 1.45)[0])
