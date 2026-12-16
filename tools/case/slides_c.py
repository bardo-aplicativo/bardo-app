"""Slides 19 to 27 of the Bardo case: feedback, rhythm, mastery, engineering and closing."""

from build_case import *  # noqa: F401,F403
from build_case import slide, chrome, title, pill, note_card


# ======================================================================= 19 feedback
@slide("feedback", "19 Feedback na prática")
def s19(sl):
    ink, muted = chrome(sl, "A prática guiada", TEAL_DP, True)
    title(sl, 120, 150, "Cor, texto e o rosto do Tom: o retorno nunca depende só da cor.", 54, WHITE, 1300)
    shots = [("les-focus", "Ouvindo", ORG), ("les-right", "Certo", TEAL), ("les-wrong", "Errado", RED), ("les-muted", "Não ouviu (abafada)", "#C9CED0")]
    for i, (n, cap, col) in enumerate(shots):
        x = 150 + (i % 2) * 640
        y = 330 + (i // 2) * 330
        g, h = landscape(sl, x, y, 560, n)
        sl.add(g)
        sl.add(group(circle(x + 8, y + h + 14, 8, col) + text(x + 26, y + h + 21, cap, "Onest", 19, 600, WHITE), f"legenda {cap}"))
    notes = [
        ("A corda da vez brilha", "A bolinha pulsa mais forte quanto mais alto o som: o aluno vê que está sendo ouvido."),
        ("Repetir ou pular", "Cada corda pode ser repetida ou pulada; o resumo mostra quantas saíram certas."),
        ("Ajuda depois de 3 erros", "“Poxa, parece que você errou muitas vezes.” O Tom oferece rever a posição dos dedos, sem mexer no domínio do aluno."),
    ]
    y = 330
    for h, b in notes:
        y += note_card(sl, 1440, y, 360, h, b, True, size=17) + 24


# ======================================================================= 20 tocar junto
@slide("tocar-junto", "20 Tocar junto")
def s20(sl):
    ink, muted = chrome(sl, "Tocar junto", CREAM, False)
    title(sl, 120, 150, "No fim da aula, o acorde inteiro __no tempo__.", 58, INK, 1300)
    sl.add(para(120, 250, 1050, "Inspirado nos jogos de ritmo: os acordes vêm da direita pelo braço do violão deitado "
                "até a linha amarela. Um compasso para se preparar e quatro para tocar, a 60 batidas por minuto.",
                "Onest", 22, 400, MUTED_LT, 1.5)[0])
    x0, y0, w, h = 120, 420, 1160, 300
    out = rect(x0, y0, w, h, TEAL_DK, r=26)
    out += rect(x0 + 20, y0 + 60, w - 40, 190, WOOD, r=10)
    for i in range(6):
        sy = y0 + 80 + i * 30
        out += line(x0 + 20, sy, x0 + w - 20, sy, WIRE, 1.5 + (5 - i) * 0.4, cap="butt", opacity=0.9)
    hit = x0 + 260
    out += rect(hit - 45, y0 + 50, 90, 210, YEL, r=12, opacity=0.22)
    out += line(hit, y0 + 40, hit, y0 + 270, YEL, 6)
    out += text(hit, y0 + 30, "±0,15 s", "Onest", 16, 700, YEL, anchor="middle")
    blocks = [(hit - 200, YEL, "cedo"), (hit - 100, TEAL, ""), (hit, TEAL, ""), (hit + 160, WHITE, ""),
              (hit + 320, WHITE, ""), (hit + 480, WHITE, ""), (hit + 640, WHITE, ""), (hit + 800, WHITE, "")]
    for i, (bx, col, tag) in enumerate(blocks):
        if bx < x0 + 40:
            continue
        fill = col
        tc = TEAL_DP if col in (WHITE, YEL) else WHITE
        out += rect(bx - 32, y0 + 125, 64, 60, fill, r=12, opacity=0.55 if bx < hit else 1)
        out += text(bx, y0 + 165, "Em", "Fredoka", 24, 600, tc, anchor="middle")
    out += text(x0 + 30, y0 + 40, "1  2  3  4", "Fredoka", 22, 600, WHITE)
    out += text(x0 + w - 30, y0 + 40, "60 bpm", "Onest", 18, 700, YEL, anchor="end")
    out += arrow(x0 + w - 90, y0 + 285, x0 + w - 200, y0 + 285, WHITE, 2, 8)
    out += text(x0 + w - 210, y0 + 291, "os acordes andam para a esquerda", "Onest", 15, 500, MUTED_DK, anchor="end")
    sl.add(group(out, "ilustração tocar junto"))
    leg = ""
    for i, (c, s) in enumerate([(TEAL, "acorde certo e no tempo"), (YEL, "cedo ou atrasado"), (RED, "acorde errado ou perdido")]):
        lx = 120 + i * 360
        leg += rect(lx, 760, 30, 26, c, r=6) + text(lx + 44, 780, s, "Onest", 18, 500, INK)
    sl.add(group(leg, "legenda"))
    sl.add(para(120, 820, 1150, "O app sabe qual acorde espera: ele não reconhece acordes, só confere este. Uma nota fora do "
                "acorde ou uma corda que não soou deixam a batida errada, e a subida do volume diz o instante do toque.",
                "Onest", 19, 400, MUTED_LT, 1.5)[0])
    rules = [("1 passada = 1 tentativa", "Os 16 tempos inteiros contam como uma única tentativa no modelo do aluno."),
             ("80% para acertar", "A passada conta como acerto com pelo menos 80% das batidas certas e no tempo."),
             ("0,15 s de tolerância", "A batida vale até 0,15 s antes ou depois do tempo."),
             ("Parar não pune", "“Parar” encerra sem contar a tentativa.")]
    y = 420
    for hh, b in rules:
        y += note_card(sl, 1360, y, 440, hh, b, False, size=17) + 22


# ======================================================================= 21 faixa
def gauge(cx, cy, r, filled, labels=True, sw=34):
    import math
    out = ""
    segs = 3
    for i in range(segs):
        a0 = math.pi + i * math.pi / segs + 0.025
        a1 = math.pi + (i + 1) * math.pi / segs - 0.025
        x0, y0 = cx + r * math.cos(a0), cy + r * math.sin(a0)
        x1, y1 = cx + r * math.cos(a1), cy + r * math.sin(a1)
        col = YEL if i < filled else "#2E7A80"
        out += path(f"M{x0:.1f},{y0:.1f} A{r},{r} 0 0 1 {x1:.1f},{y1:.1f}", stroke=col, sw=sw, cap="butt")
    return out


@slide("faixa-nao-numero", "21 Faixa, não número")
def s21(sl):
    ink, muted = chrome(sl, "Resultado da aula", TEAL_DK, True)
    title(sl, 120, 150, "Mostrar a __faixa__, não o número.", 60, WHITE, 1200)
    g, h = landscape(sl, 150, 330, 720, "les-done")
    sl.add(g)
    sl.add(group(rect(150, 330 + h + 14, 310, 40, TEAL_DP, r=20) + text(172, 330 + h + 41, "No Figma: “84% de evolução”", "Onest", 16, 600, WHITE), "rótulo figma"))
    sl.add(arrow(925, 490, 1005, 490, YEL, 4, 16))
    cx, cy, r = 1415, 600, 200
    out = rect(1040, 320, 760, 360, TEAL_DP, r=28)
    out += gauge(cx, cy, r, 2, sw=30)
    out += text(cx, cy - 60, "Está aprendendo", "Fredoka", 34, 600, WHITE, anchor="middle")
    out += text(cx, cy - 20, "Mi menor", "Onest", 20, 500, MUTED_DK, anchor="middle")
    out += text(cx - r, cy + 46, "Não domina", "Onest", 16, 600, MUTED_DK, anchor="middle")
    out += text(cx + r, cy + 46, "Domina", "Onest", 16, 600, MUTED_DK, anchor="middle")
    sl.add(group(out, "meio círculo da faixa"))
    sl.add(group(rect(1040, 694, 150, 40, YEL, r=20) + text(1115, 721, "No app", "Onest", 16, 700, TEAL_DP, anchor="middle"), "rótulo app"))
    notes = [("Um número parece nota de prova", "E muda a cada tentativa, mesmo quando o aluno não mudou de nível."),
             ("Três faixas, três tamanhos", "Um terço para “Não domina”, dois terços para “Está aprendendo”, cheio para “Domina”."),
             ("Só o que existe", "“Próximo acorde” e “Tocar em uma música” saíram: a primeira versão só tem o Mi menor.")]
    for i, (hh, b) in enumerate(notes):
        note_card(sl, 120 + i * 570, 800, 520, hh, b, True, size=18)


# ======================================================================= 22 BKT
@slide("bkt", "22 Modelo do aluno BKT")
def s22(sl):
    ink, muted = chrome(sl, "Modelo do aluno", CREAM, False)
    title(sl, 120, 150, "Por trás da faixa: __Bayesian Knowledge Tracing__.", 56, INK, 1300)
    sl.add(para(120, 250, 760, "Cada acorde tem uma probabilidade de o aluno já dominá-lo, P(L). Cada tentativa, certa "
                "ou errada, atualiza esse número com quatro parâmetros.", "Onest", 21, 400, MUTED_LT, 1.5)[0])
    params = [("P(L₀)", "0,10", "já sabe antes de praticar"), ("P(T)", "0,10", "aprende a cada tentativa"),
              ("P(G)", "0,25", "acerta no chute"), ("P(S)", "0,10", "erra mesmo sabendo")]
    for i, (p, v, d) in enumerate(params):
        x = 120 + (i % 2) * 380
        y = 380 + (i // 2) * 170
        sl.add(group(rect(x, y, 360, 150, WHITE, r=22, stroke="#E3E8E4", sw=1.5)
                     + text(x + 28, y + 52, p, "Inter", 22, 600, TEAL)
                     + text(x + 332, y + 58, v, "Fredoka", 44, 600, INK, anchor="end")
                     + para(x + 28, y + 80, 300, d, "Onest", 18, 500, MUTED_LT, 1.35)[0], f"parâmetro {p}"))
    code = [("se acertou:", "P(L|obs) = P(L)(1−S) / [P(L)(1−S) + (1−P(L))G]"),
            ("se errou:", "P(L|obs) = P(L)S / [P(L)S + (1−P(L))(1−G)]"),
            ("depois:", "P(L)ₙ₊₁ = P(L|obs) + (1 − P(L|obs)) · T")]
    out = rect(120, 740, 740, 220, TEAL_DP, r=22)
    for i, (a, b) in enumerate(code):
        out += text(150, 800 + i * 58, a, "Onest", 16, 700, YEL)
        out += text(150, 824 + i * 58, b, "Inter", 17, 500, WHITE)
    sl.add(group(out, "fórmula"))
    # Chart: P(L) after consecutive correct attempts, from zero.
    G, S, T = 0.25, 0.10, 0.10

    def up(p, c):
        q = p * (1 - S) / (p * (1 - S) + (1 - p) * G) if c else p * S / (p * S + (1 - p) * (1 - G))
        return q + (1 - q) * T
    pts = [0.10]
    for _ in range(6):
        pts.append(up(pts[-1], True))
    err = up(pts[4], False)
    cx0, cy0, cw, ch = 1010, 340, 760, 520
    X = lambda i: cx0 + 60 + i * (cw - 90) / 6
    Y = lambda v: cy0 + ch - 40 - v * (ch - 70)
    out = rect(cx0, cy0, cw, ch + 40, WHITE, r=24, stroke="#E3E8E4", sw=1.5)
    bands = [(0, 0.40, "#F3E2DF", "Não domina"), (0.40, 0.95, "#FDF3D4", "Está aprendendo"), (0.95, 1.0, "#D7EFEF", "Domina")]
    for a, b, col, lab in bands:
        out += rect(X(0), Y(b), X(6) - X(0), Y(a) - Y(b), col)
        out += text(X(6) - 10, Y(b) + (22 if b - a > 0.1 else 15), lab, "Onest", 14 if b - a > 0.1 else 12, 700, MUTED_LT, anchor="end")
    for v in (0, 0.4, 0.95):
        out += text(X(0) - 12, Y(v) + 5, f"{v:.2f}".replace(".", ","), "Inter", 13, 500, MUTED_LT, anchor="end")
    for i in range(7):
        out += text(X(i), Y(0) + 26, str(i), "Inter", 14, 500, MUTED_LT, anchor="middle")
    out += text((X(0) + X(6)) / 2, Y(0) + 52, "acertos seguidos", "Onest", 15, 600, MUTED_LT, anchor="middle")
    d = " ".join(f"{'M' if i == 0 else 'L'}{X(i):.1f},{Y(v):.1f}" for i, v in enumerate(pts))
    out += path(d, stroke=TEAL_DK, sw=3)
    out += path(f"M{X(4):.1f},{Y(pts[4]):.1f} L{X(5):.1f},{Y(err):.1f}", stroke=RED, sw=3, )
    out = out.replace(f'<path d="M{X(4):.1f},{Y(pts[4]):.1f} L{X(5):.1f},{Y(err):.1f}" fill="none" stroke="{RED}"',
                      f'<path d="M{X(4):.1f},{Y(pts[4]):.1f} L{X(5):.1f},{Y(err):.1f}" fill="none" stroke-dasharray="8 6" stroke="{RED}"')
    for i, v in enumerate(pts):
        out += circle(X(i), Y(v), 6, TEAL_DK, stroke=WHITE, sw=2)
    out += circle(X(5), Y(err), 6, RED, stroke=WHITE, sw=2)
    out += text(X(0) + 14, Y(pts[0]) + 22, "0,10", "Inter", 15, 700, INK)
    out += text(X(4), Y(pts[4]) + 40, f"{pts[4]:.2f}".replace(".", ",") + " · Domina", "Inter", 15, 700, INK, anchor="middle")
    out += text(X(5) + 12, Y(err) + 26, f"1 erro: {err:.2f}".replace(".", ","), "Inter", 15, 700, RED)
    sl.add(group(out, "gráfico BKT"))
    sl.add(para(1010, 920, 760, "Do zero, 4 acertos seguidos levam a “Domina”. Um erro logo depois devolve a “Está aprendendo”.",
                "Onest", 17, 500, MUTED_LT, 1.4)[0])


# ======================================================================= 23 engenharia
@slide("engenharia", "23 Engenharia")
def s23(sl):
    ink, muted = chrome(sl, "Engenharia", TEAL_DP, True)
    title(sl, 120, 150, "Um código, as mesmas telas, mais de uma plataforma.", 56, WHITE, 1300)
    out = rect(120, 320, 900, 150, TEAL_DK, r=24)
    out += text(150, 364, "shared · Kotlin Multiplatform", "Fredoka", 26, 600, WHITE)
    x = 150
    for t in ["Domínio", "Tutoria", "BKT", "Contas", "Sincronização", "Detecção YIN"]:
        p, w = pill(x, 392, t, TEAL_DP, WHITE, 16, 600, 16, 38)
        out += p
        x += w + 10
    out += arrow(570, 474, 570, 506, YEL, 3, 9)
    out += rect(120, 510, 900, 100, TEAL_DK, r=24)
    out += text(150, 552, "ui · Compose Multiplatform", "Fredoka", 26, 600, WHITE)
    out += text(150, 584, "As mesmas telas no Android e no navegador", "Onest", 18, 400, MUTED_DK)
    plats = [("Android", "TarsosDSP e o microfone sem filtro de voz", TEAL), ("Navegador", "WebAssembly, YIN em Kotlin e Web Audio", YEL),
             ("iPhone", "em preparação, sobre o mesmo código", "#5E9EA3")]
    for i, (n, d, col) in enumerate(plats):
        px = 120 + i * 307
        out += arrow(px + 143, 614, px + 143, 646, YEL, 3, 9)
        out += rect(px, 650, 286, 140, "none", r=22, stroke=col, sw=2.5)
        out += text(px + 24, 694, n, "Fredoka", 26, 600, WHITE)
        out += para(px + 24, 708, 240, d, "Onest", 16, 400, MUTED_DK, 1.35)[0]
    sl.add(group(out, "módulos"))
    pipe = [("Microfone", WHITE), ("YIN: nota + confiança ≥ 0,85", TEAL), ("Até 30 cents: certa", YEL), ("Até 80 cents: quase", ORG)]
    x = 120
    out = text(120, 846, "DO SOM AO RESULTADO", "Onest", 14, 700, MUTED_DK, ls=2)
    for i, (t, col) in enumerate(pipe):
        w = measure(t, "Onest", 17, 600) + 36
        out += rect(x, 866, w, 48, "none", r=24, stroke=col, sw=2) + text(x + w / 2, 896, t, "Onest", 17, 600, WHITE, anchor="middle")
        if i < len(pipe) - 1:
            out += arrow(x + w + 6, 890, x + w + 26, 890, YEL, 2, 7)
        x += w + 32
    sl.add(group(out, "do som ao resultado"))
    code = [
        ("// learner/bkt/BktUpdater.kt", MUTED_DK),
        ("fun update(pKnown: Double, correct: Boolean): Double {", WHITE),
        ("    val s = params.pSlip", WHITE),
        ("    val g = params.pGuess", WHITE),
        ("    val posterior = if (correct) {", WHITE),
        ("        pKnown * (1 - s) /", YEL),
        ("            (pKnown * (1 - s) + (1 - pKnown) * g)", YEL),
        ("    } else {", WHITE),
        ("        pKnown * s /", YEL),
        ("            (pKnown * s + (1 - pKnown) * (1 - g))", YEL),
        ("    }", WHITE),
        ("    return posterior +", WHITE),
        ("        (1 - posterior) * params.pTransit", WHITE),
        ("}", WHITE),
    ]
    out = rect(1080, 320, 720, 600, "#0A2F33", r=24)
    for i, c in enumerate([RED, YEL, TEAL]):
        out += circle(1112 + i * 26, 350, 7, c)
    for i, (ln, col) in enumerate(code):
        out += f'<text x="1112" y="{400 + i * 36}" font-family="{MONO}" font-size="18" fill="{col}" xml:space="preserve">{esc(ln)}</text>'
    sl.add(group(out, "código"))
    sl.add(text(1080, 956, "A fórmula do slide anterior, igual no código e testada.", "Onest", 16, 500, MUTED_DK))


# ======================================================================= 24 qualidade
@slide("processo", "24 Processo e qualidade")
def s24(sl):
    ink, muted = chrome(sl, "Processo e qualidade", CREAM, False)
    title(sl, 120, 150, "Design e código no mesmo ritmo, decisão por decisão.", 56, INK, 1200)
    nums = [("57", "pull requests revisados"), ("47", "versões de teste publicadas"), ("388", "testes automatizados"),
            ("22 mil", "linhas de Kotlin"), ("27", "telas em código"), ("3", "esteiras de CI: Android, iPhone e web")]
    for i, (n, l) in enumerate(nums):
        x = 120 + (i % 3) * 300
        y = 330 + (i // 3) * 300
        sl.add(group(rect(x, y, 280, 270, [TEAL_DK, TEAL, YEL, TEAL_DP, WOOD, ORG][i], r=26)
                     + text(x + 28, y + 120, n, "Fredoka", 64, 600, TEAL_DP if i in (2, 5) else WHITE)
                     + para(x + 28, y + 150, 230, l, "Onest", 19, 600, TEAL_DP if i in (2, 5) else WHITE, 1.35)[0], f"número {l}"))
    practices = [
        ("Decisões por escrito", "Um documento vivo registra o que foi decidido, por quê e a alternativa descartada. Ninguém reabre uma decisão no código."),
        ("Zonas protegidas", "Escuta do áudio, modelo do aluno e integração só mudam com aviso e aprovação."),
        ("O tema manda", "Textos em um só arquivo; cores e fontes só pelo tema. Trocar a paleta muda um arquivo."),
        ("Uma versão por semana, ou mais", "Cada mudança aprovada vira um APK de teste e uma prévia do site."),
    ]
    y = 330
    for h, b in practices:
        y += note_card(sl, 1060, y, 740, h, b, False, size=18) + 30


# ======================================================================= 25 cuidados de UX
@slide("cuidados-ux", "25 Cuidados de UX")
def s25(sl):
    ink, muted = chrome(sl, "Cuidados de UX", TEAL_DK, True)
    title(sl, 120, 150, "Os detalhes que fazem o iniciante voltar no dia seguinte.", 56, WHITE, 1300)
    cards = [
        ("Nunca culpa o aluno", "Sem internet, a tela diz “Não deu para falar com o servidor”, e não “senha errada”."),
        ("Afinação antes da avaliação", "Uma corda desafinada é problema do violão, não falta de domínio."),
        ("Funciona sem internet", "Cada tentativa fica primeiro no celular e vai para a nuvem depois, sem se perder."),
        ("Aula deitada, resto em pé", "As aulas abrem na horizontal, onde o braço do violão cabe inteiro."),
        ("Linguagem de gente", "Textos curtos, em português, com o Tom falando como um professor paciente."),
        ("Avaliar só o que é avaliado", "A prática livre do acorde não ganha nota: o app não finge que escuta."),
    ]
    for i, (h, b) in enumerate(cards):
        x = 120 + (i % 3) * 560
        y = 330 + (i // 3) * 320
        sl.add(group(rect(x, y, 530, 290, TEAL_DP, r=26) + sparkle(x + 52, y + 62, 22, YEL)
                     + para(x + 40, y + 108, 450, h, "Fredoka", 32, 600, WHITE, 1.15)[0]
                     + para(x + 40, y + 160, 450, b, "Onest", 21, 400, MUTED_DK, 1.45)[0], f"cuidado {h}"))


# ======================================================================= 26 próximos passos
@slide("proximos-passos", "26 Próximos passos e aprendizados")
def s26(sl):
    ink, muted = chrome(sl, "Próximos passos", CREAM, False)
    title(sl, 120, 150, "O que vem agora, e o que fica de aprendizado.", 56, INK, 1300)
    sl.add(text(120, 340, "PRÓXIMOS PASSOS", "Onest", 15, 700, TEAL, ls=2))
    nxt = ["Medir as tolerâncias com violões de verdade, em vários celulares",
           "Levar o Bardo ao iPhone",
           "Usar o questionário para escolher o ponto de partida no curso",
           "Desenhos e textos espelhados para alunos canhotos",
           "Mais acordes, troca de acordes e as primeiras músicas"]
    bullets(sl, 120, 364, 760, nxt, 22, INK, TEAL, 18)
    sl.add(text(1000, 340, "APRENDIZADOS", "Onest", 15, 700, TEAL, ls=2))
    learn = [("Uma fatia pequena e completa", "Três aulas e um acorde, funcionando de ponta a ponta, ensinaram mais do que um app grande pela metade."),
             ("UX também mora nas regras", "Tolerância em cents, tempo de resposta e o que conta como acerto são decisões de experiência."),
             ("Escrever a decisão poupa retrabalho", "Quando o Figma e o código discordavam, o registro dizia qual dos dois corrigir.")]
    y = 370
    for h, b in learn:
        y += note_card(sl, 1000, y, 800, h, b, False, size=19) + 32
    g, (w, hh) = drawable(sl, "img_pombo_your_turn", 0, 0, h=260, layer="Tom")
    sl.add(group(g, transform=f"translate({150:.1f},{700:.1f})"))


# ======================================================================= 27 obrigado
@slide("obrigado", "27 Obrigado")
def s27(sl):
    sl.add(rect(0, 0, 1920, 1080, TEAL_DK))
    sl.add(circle(1400, 560, 420, TEAL_DP))
    for cx, cy, r in [(980, 200, 20), (1830, 300, 16), (1100, 880, 14), (1800, 860, 26)]:
        sl.add(sparkle(cx, cy, r, YEL))
    g, (w, h) = drawable(sl, "img_mascot_open_arms", 0, 0, h=700, layer="Tom")
    sl.add(group(g, transform=f"translate({1400 - w / 2:.1f},{200:.1f})"))
    lg, (lw, lh) = drawable(sl, "img_logo_white", 120, 180, w=300, layer="logotipo")
    sl.add(lg)
    sl.add(text(120, 420, "Obrigado!", "Fredoka", 120, 600, WHITE))
    sl.add(para(120, 460, 800, "Pegue seu violão: o Tom está ouvindo.", "Onest", 30, 500, YEL, 1.4)[0])
    sl.add(group(rect(120, 560, 720, 64, TEAL_DP, r=32)
                 + text(152, 601, "tourmaline-narwhal-8d28f3.netlify.app", "Inter", 22, 600, WHITE), "site"))
    sl.add(text(120, 700, "CRÉDITOS", "Onest", 15, 700, MUTED_DK, ls=2))
    for i, t in enumerate(["Nome Sobrenome · Identidade visual", "Nome Sobrenome · Interface e protótipo",
                           "Nome Sobrenome · Pesquisa e conteúdo", "Claude · liderança técnica e desenvolvimento"]):
        sl.add(text(120, 744 + i * 40, t, "Onest", 21, 500, WHITE))
    sl.add(group(sparkle(128, 1018, 9, YEL) + text(146, 1024, "Projeto da disciplina de Design Digital · 2026", "Onest", 16, 500, MUTED_DK), "rodapé"))
