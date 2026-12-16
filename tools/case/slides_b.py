"""Slides 10 to 18 of the Bardo case: mascot, components and the screens."""

from build_case import *  # noqa: F401,F403
from build_case import slide, chrome, title, pill, note_card


def phones_row(sl, names, x0, y, w, gap, captions=None, dark=True, cap_size=20):
    """A row of portrait phones, with an optional caption under each."""
    for i, n in enumerate(names):
        x = x0 + i * (w + gap)
        g, h = phone(sl, x, y, w, n)
        sl.add(g)
        if captions:
            sl.add(para(x - 10, y + h + 8, w + 20, captions[i], "Onest", cap_size, 600,
                        WHITE if dark else INK, 1.3, align="center")[0])


# ======================================================================= 10 mascote
@slide("mascote-tom", "10 Mascote Tom")
def s10(sl):
    ink, muted = chrome(sl, "Identidade visual · mascote", TEAL_DK, True)
    title(sl, 120, 150, "Tom, o __Pombo Musical__.", 64, WHITE, 900)
    sl.add(para(120, 250, 700, "Um pombo bardo, com alaúde, gola de bufão e uma nota musical no chapéu. "
                "Ele é o professor que escuta: cada expressão responde a um momento da aula.",
                "Onest", 23, 400, MUTED_DK, 1.5)[0])
    sl.add(circle(1440, 520, 330, TEAL_DP))
    g, (w, h) = drawable(sl, "img_mascot_open_arms", 0, 0, h=600, layer="Tom de braços abertos")
    sl.add(group(g, transform=f"translate({1440 - w / 2:.1f},{205:.1f})"))
    for cx, cy, r in [(1130, 250, 18), (1770, 330, 14), (1760, 760, 22)]:
        sl.add(sparkle(cx, cy, r, YEL))
    heads = [("img_tom_head_calm", "Ouvindo", "“Estou te ouvindo, pode começar!”"),
             ("img_tom_head_happy", "Acertou", "“Muito bem! Você fez certo!”"),
             ("img_tom_head_confused", "Errou ou não ouviu", "“Ainda não foi, tente novamente!”")]
    for i, (n, lab, quote) in enumerate(heads):
        x = 120 + i * 300
        sl.add(rect(x, 430, 280, 470, TEAL_DP, r=28))
        g, (w, h) = drawable(sl, n, 0, 0, w=220, layer=f"Tom {lab}")
        sl.add(group(g, transform=f"translate({x + 140 - w / 2:.1f},{455:.1f})"))
        sl.add(text(x + 30, 735, lab.upper(), "Onest", 15, 700, YEL, ls=1.8))
        sl.add(para(x + 30, 752, 230, quote, "Fredoka", 23, 600, WHITE, 1.25)[0])
    sl.add(para(120, 930, 900, "As cabeças vieram do Figma em vetor: o app troca o rosto do Tom conforme o resultado da corda.",
                "Onest", 18, 400, MUTED_DK, 1.4)[0])
    sl.add(text(1440, 900, "“Cadastro confirmado!”", "Fredoka", 26, 600, WHITE, anchor="middle"))


# ======================================================================= 11 componentes
@slide("ilustracao-componentes", "11 Ilustração e componentes")
def s11(sl):
    ink, muted = chrome(sl, "Ilustração e componentes", CREAM, False)
    title(sl, 120, 150, "Ilustrações que ensinam e componentes que se repetem.", 56, INK, 1200)
    sl.add(image(sl, 120, 320, 600, 304, "art-guitar-parts", r=22, layer="partes do violão"))
    sl.add(image(sl, 120, 640, 600, 326, "art-posture", r=22, layer="postura certa e errada"))
    sl.add(group(rect(480, 570, 220, 40, TEAL_DP, r=20) + text(590, 596, "Partes do violão", "Onest", 16, 600, WHITE, anchor="middle"), "etiqueta partes"))
    sl.add(group(rect(450, 916, 250, 34, TEAL_DP, r=17) + text(575, 939, "Postura: certo e errado", "Onest", 15, 600, WHITE, anchor="middle"), "etiqueta postura"))
    x0, y0 = 780, 320
    sl.add(rect(x0, y0, 1020, 646, WHITE, r=28, stroke="#E3E8E4", sw=1.5))
    k = ""
    lab = lambda x, y, s: text(x, y, s.upper(), "Onest", 13, 700, MUTED_LT, ls=1.8)
    # buttons
    k += lab(x0 + 40, y0 + 52, "Botões")
    k += rect(x0 + 40, y0 + 70, 300, 56, YEL, r=28) + text(x0 + 190, y0 + 105, "Entrar", "Onest", 20, 600, "#000000", anchor="middle")
    k += rect(x0 + 360, y0 + 70, 200, 56, GRAY, r=28) + text(x0 + 460, y0 + 105, "Não", "Onest", 20, 600, "#000000", anchor="middle")
    k += rect(x0 + 580, y0 + 70, 200, 56, TEAL_DP, r=28) + text(x0 + 680, y0 + 104, "Iniciante", "Onest", 17, 600, WHITE, anchor="middle")
    # field
    k += lab(x0 + 40, y0 + 172, "Campo")
    k += text(x0 + 40, y0 + 202, "E-mail", "Onest", 15, 650, "#000000")
    k += rect(x0 + 40, y0 + 214, 520, 52, GRAY, r=14) + text(x0 + 60, y0 + 246, "aluno@bardo.app", "Inter", 16, 400, "#3A3A3C")
    # chord chip & finger dots
    k += lab(x0 + 600, y0 + 172, "Acorde e dedos")
    k += rect(x0 + 600, y0 + 204, 84, 56, TEAL, r=10) + text(x0 + 642, y0 + 243, "Em", "Fredoka", 30, 600, WHITE, anchor="middle")
    k += circle(x0 + 722, y0 + 232, 22, TEAL, stroke=YEL, sw=3) + text(x0 + 722, y0 + 241, "2", "Fredoka", 24, 600, WHITE, anchor="middle")
    # string states
    k += lab(x0 + 40, y0 + 322, "Estado de cada corda")
    states = [(ORG, "A tocar", False), (TEAL, "Certa", True), (YEL, "Quase", True), (RED, "Errada", True), ("#C9CED0", "Não ouviu", True)]
    for i, (c, s, filled) in enumerate(states):
        cx = x0 + 60 + i * 190
        k += circle(cx, y0 + 362, 16, c if filled else "none", stroke=c, sw=4)
        k += text(cx + 26, y0 + 368, s, "Onest", 16, 600, INK)
    # stars and progress
    k += lab(x0 + 40, y0 + 432, "Estrelas")
    star = "M12,2 L15,9 L22,9.5 L16.5,14 L18.5,21 L12,17 L5.5,21 L7.5,14 L2,9.5 L9,9Z"
    for i in range(3):
        fill = YEL if i < 2 else "none"
        k += f'<path d="{star}" transform="translate({x0 + 40 + i * 46},{y0 + 448}) scale(1.6)" fill="{fill}" stroke="{YEL if i < 2 else MUTED_LT}" stroke-width="1.6" stroke-linejoin="round"/>'
    k += text(x0 + 200, y0 + 480, "2/3", "Onest", 18, 600, INK)
    k += lab(x0 + 330, y0 + 432, "Etapas da aula")
    for i in range(7):
        k += rect(x0 + 330 + i * 64, y0 + 462, 56, 10, TEAL if i < 3 else "#D8E4E3", r=5)
    k += text(x0 + 330, y0 + 500, "Etapa 3 de 7 · Posição dos dedos", "Onest", 16, 600, INK)
    # card
    k += lab(x0 + 40, y0 + 560, "Mensagem do Tom")
    k += rect(x0 + 40, y0 + 576, 940, 54, TEAL_DK, r=14) + text(x0 + 510, y0 + 610, "Muito bem! Você fez certo!", "Fredoka", 22, 600, WHITE, anchor="middle")
    sl.add(group(k, "componentes"))


# ======================================================================= 12 primeiros passos
@slide("primeiros-passos", "12 Primeiros passos")
def s12(sl):
    ink, muted = chrome(sl, "Telas · primeiros passos", WHITE, False)
    title(sl, 120, 150, "O Tom se apresenta antes de pedir qualquer dado.", 56, INK, 1000)
    names = ["scr-splash", "scr-welcome-1", "scr-welcome-3", "scr-login", "scr-welcome-back"]
    phones_row(sl, names, 150, 330, 250, 82, None, False)
    caps = ["Splash", "Boas-vindas", "“Vamos trabalhar juntinhos”", "Entrar", "Bem vindo de volta"]
    for i, c in enumerate(caps):
        sl.add(para(140 + i * 332, 920, 270, c, "Onest", 18, 600, INK, 1.3, align="center")[0])
    sl.add(group(rect(1540, 130, 260, 150, CREAM, r=20)
                 + para(1560, 146, 220, "Cadastro com código de 6 números no e-mail, e quem já entrou vai direto para a Home.",
                        "Onest", 16, 500, MUTED_LT, 1.4)[0], "nota cadastro"))


# ======================================================================= 13 personalização
@slide("personalizacao", "13 Personalização")
def s13(sl):
    ink, muted = chrome(sl, "Telas · personalizando o Bardo", TEAL_DK, True)
    title(sl, 120, 150, "Cinco perguntas, uma por tela.", 60, WHITE, 900)
    names = ["scr-profile-intro", "scr-q-played", "scr-q-level", "scr-q-goal", "scr-reminder"]
    caps = ["Abertura", "Já tocou?", "Nível", "Objetivo", "Lembrete"]
    for i, n in enumerate(names):
        g, h = phone(sl, 130 + i * 240, 300, 210, n)
        sl.add(g)
        sl.add(para(120 + i * 240, 300 + h + 10, 230, caps[i], "Onest", 18, 600, WHITE, 1.3, align="center")[0])
    notes = [
        ("Toque e avance", "Tocar numa resposta já leva à próxima pergunta. A seta volta uma."),
        ("“Nunca toquei” pula o nível", "Quem nunca tocou vai direto para o objetivo e começa como Iniciante."),
        ("Lembrete na agenda", "“Sim” abre a agenda do aluno já preenchida, às 19h, nos dias que ele escolheu. Sem pedir permissão nova."),
        ("Responde uma vez só", "As respostas ficam no celular e na nuvem: outro aparelho não pergunta de novo."),
    ]
    y = 300
    for h, b in notes:
        y += note_card(sl, 1340, y, 460, h, b, True, size=18) + 26


# ======================================================================= 14 home
@slide("home", "14 Home")
def s14(sl):
    ink, muted = chrome(sl, "Telas · home", CREAM, False)
    title(sl, 120, 150, "A trilha na mão: três módulos, um passo de cada vez.", 56, INK, 1000)
    g, h = phone(sl, 150, 320, 270, "scr-home")
    sl.add(g)
    g, h2 = landscape(sl, 540, 340, 660, "scr-home-land")
    sl.add(g)
    sl.add(text(540, 690, "Deitada, a barra vira uma coluna e os módulos rolam para o lado.", "Onest", 18, 500, MUTED_LT))
    notes = [
        ("Módulos que destrancam", "Os Módulos 2 e 3 ficam cinza, com cadeado, até o aluno ganhar as 3 estrelas de “Partes do violão”."),
        ("Estrelas de verdade", "O card mostra as estrelas e o “2/3” do próprio aluno, não um enfeite."),
        ("Volta sem pedir senha", "Quem já entrou neste celular vai do splash direto para a Home, mesmo sem internet."),
    ]
    y = 740
    for i, (hh, b) in enumerate(notes):
        note_card(sl, 540 + i * 425, y, 395, hh, b, False, size=17)
    g, (w, hh) = drawable(sl, "img_pombo_correct", 0, 0, h=300, layer="Tom")
    sl.add(group(g, transform=f"translate({1540:.1f},{360:.1f})"))


# ======================================================================= 15 partes do violão
@slide("partes-do-violao", "15 Partes do violão")
def s15(sl):
    ink, muted = chrome(sl, "Telas · módulo 1", TEAL_DK, True)
    th = title(sl, 120, 150, "Assistir, praticar, ganhar a estrela.", 60, WHITE, 640)
    sl.add(para(120, 150 + th + 20, 640, "No Módulo 1, cada tutorial em vídeo destrava o seguinte. Logo depois do vídeo, o Tom chama para a vez do aluno.",
                "Onest", 22, 400, MUTED_DK, 1.5)[0])
    names = ["scr-parts-module", "scr-your-turn", "scr-parts-exercise"]
    caps = ["Três tutoriais", "“Sua vez!”", "Exercício"]
    for i, n in enumerate(names):
        g, h = phone(sl, 870 + i * 315, 160, 280, n)
        sl.add(g)
        sl.add(para(865 + i * 315, 160 + h + 4, 290, caps[i], "Onest", 19, 600, WHITE, 1.3, align="center")[0])
    notes = [
        ("Estrela com critério", "O vídeo assistido até o fim e o exercício certo."),
        ("Erro sem bronca", "Resposta errada fica laranja, com “Tentar novamente” ou “Rever o conteúdo”."),
        ("Vídeo na tela toda", "Deitado, com os controles do próprio YouTube, sem nada por cima do player."),
    ]
    y = 470
    for h, b in notes:
        y += note_card(sl, 120, y, 640, h, b, True, size=19) + 28


# ======================================================================= 16 afinador
@slide("afinador", "16 Afinador")
def s16(sl):
    ink, muted = chrome(sl, "Telas · afinador", TEAL_DP, True)
    title(sl, 120, 150, "Um afinador que responde em um segundo.", 56, WHITE, 1600)
    names = ["scr-tuner-idle", "scr-tuner-down", "scr-tuner-up", "scr-tuner-ok"]
    caps = ["Toque a corda", "Descer a afinação", "Subir a afinação", "Isso mesmo!"]
    for i, n in enumerate(names):
        g, h = phone(sl, 135 + i * 296, 285, 266, n)
        sl.add(g)
        col = ORG if i == 3 else WHITE
        sl.add(para(125 + i * 296, 285 + h + 6, 286, caps[i], "Onest", 19, 600, col, 1.3, align="center")[0])
    notes = [
        ("Toque na tarraxa", "A corda é escolhida na própria cabeça do violão: as cores passam de uma corda para a outra."),
        ("Agulha que não treme", "A agulha mostra a mediana do último segundo; a resposta fica 1,5 s depois que o som acaba."),
        ("7 cents de folga", "Afinada até 7 cents da nota: a largura da caixa clara da régua no Figma."),
        ("Desenho por camadas", "A cabeça do violão foi redesenhada em vetor, corda por corda, para o app pintar qualquer uma."),
    ]
    y = 290
    for h, b in notes:
        y += note_card(sl, 1330, y, 470, h, b, True, size=18) + 22


# ======================================================================= 17 decisão corda por corda
@slide("decisao-corda", "17 Decisão corda por corda")
def s17(sl):
    ink, muted = chrome(sl, "Decisão-chave", CREAM, False)
    title(sl, 120, 150, "Ouvir __uma corda de cada vez__.", 60, INK, 1100)
    # Fretboard with Mi menor (Em): strings 6 (top) to 1 (bottom), as in the app (head on the right).
    x0, y0, w, hgt = 120, 350, 980, 380
    fb = rect(x0, y0, w, hgt, WOOD, r=14)
    for f in range(1, 4):
        fx = x0 + f * w / 4
        fb += line(fx, y0, fx, y0 + hgt, WIRE, 4, cap="butt")
    fb += rect(x0 + w - 16, y0, 16, hgt, "#E8DCC8", r=4)
    notes = [("6ª", "Mi", "E2", None), ("5ª", "Si", "B2", 2), ("4ª", "Mi", "E3", 3),
             ("3ª", "Sol", "G3", None), ("2ª", "Si", "B3", None), ("1ª", "Mi", "E4", None)]
    status = [TEAL, TEAL, YEL, TEAL, RED, ORG]
    for i, (n, name, sci, finger) in enumerate(notes):
        sy = y0 + 30 + i * (hgt - 60) / 5
        fb += line(x0, sy, x0 + w, sy, WIRE, 2 + (5 - i) * 0.5, cap="butt")
        fb += text(x0 - 16, sy + 7, n, "Onest", 18, 700, INK, anchor="end")
        if finger:
            fx = x0 + 1.5 * w / 4
            fb += circle(fx, sy, 22, TEAL, stroke=YEL, sw=3) + text(fx, sy + 9, str(finger), "Fredoka", 24, 600, WHITE, anchor="middle")
        cx = x0 + w + 40
        fill = status[i]
        fb += circle(cx, sy, 13, fill if i < 5 else "none", stroke=fill, sw=4)
        fb += text(cx + 28, sy + 7, f"{name} ({sci})", "Onest", 18, 600, INK)
    fb += rect(x0 + w / 2 - 44, y0 - 74, 88, 56, TEAL, r=10) + text(x0 + w / 2, y0 - 35, "Em", "Fredoka", 30, 600, WHITE, anchor="middle")
    sl.add(group(fb, "braço com Mi menor"))
    leg = ""
    for i, (c, s, f) in enumerate([(TEAL, "certa", True), (YEL, "quase (até 80 cents)", True), (RED, "outra nota ou abafada", True), (ORG, "a tocar", False)]):
        lx = 120 + [0, 170, 450, 760][i]
        leg += circle(lx + 12, 785, 11, c if f else "none", stroke=c, sw=4) + text(lx + 32, 792, s, "Onest", 18, 500, INK)
    sl.add(group(leg, "legenda"))
    sl.add(para(120, 830, 980, "O aluno monta o Mi menor e toca da 6ª para a 1ª corda. Para cada corda, o app diz se saiu certa, "
                "quase certa ou errada, e o aluno pode repetir ou pular.", "Onest", 21, 400, MUTED_LT, 1.5)[0])
    why = [
        ("Risco menor no prazo", "Ouvir uma nota por vez já estava testado com violão de verdade. Várias notas juntas era uma aposta."),
        ("Ensina mais", "“Errou a 4ª corda” diz qual dedo corrigir; “errou o acorde” não diz nada."),
        ("O microfone tem limite", "A 6ª corda (82 Hz) é grave demais para o celular: ouvir a mesma nota uma oitava acima conta como acerto."),
    ]
    y = 330
    sl.add(text(1360, y - 12, "POR QUÊ", "Onest", 15, 700, TEAL, ls=2))
    y += 10
    for h, b in why:
        y += note_card(sl, 1360, y, 440, h, b, False, size=18) + 28
    sl.add(group(rect(1360, y + 4, 440, 96, TEAL_DK, r=20)
                 + para(1384, y + 18, 400, "Em dezembro, o acorde inteiro também passou a ser avaliado, no “Tocar junto”.",
                        "Onest", 17, 500, WHITE, 1.4)[0], "revisão"))


# ======================================================================= 18 aula guiada
@slide("aula-guiada", "18 Aula guiada em 7 etapas")
def s18(sl):
    ink, muted = chrome(sl, "A aula de Mi menor", TEAL_DK, True)
    title(sl, 120, 150, "Uma aula em sete etapas curtas.", 60, WHITE, 1100)
    steps = [("Objetivo", False), ("Demonstração", False), ("Posição dos dedos", False), ("Prática guiada", True),
             ("Resultado", False), ("Tocar junto", True), ("Resumo", False)]
    x0, y = 150, 340
    step_w = 1620 / 7
    out = line(x0 + 20, y, x0 + 6 * step_w + 20, y, "#2E7A80", 6)
    for i, (s, mic) in enumerate(steps):
        cx = x0 + 20 + i * step_w
        col = YEL if mic else TEAL
        out += circle(cx, y, 30, col) + text(cx, y + 10, str(i + 1), "Fredoka", 28, 600, TEAL_DP, anchor="middle")
        out += para(cx - step_w / 2 + 8, y + 46, step_w - 16, s, "Fredoka", 22, 600, WHITE, 1.2, align="center")[0]
        if mic:
            out += para(cx - step_w / 2 + 8, y + 104, step_w - 16, "microfone · conta no BKT", "Onest", 15, 600, YEL, 1.3, align="center")[0]
    sl.add(group(out, "etapas"))
    g, h = landscape(sl, 150, 540, 560, "les-video")
    sl.add(g)
    sl.add(text(150, 840, "2 · Demonstração: o vídeo fica numa tela própria", "Onest", 18, 600, WHITE))
    g, h = landscape(sl, 800, 540, 560, "les-focus")
    sl.add(g)
    sl.add(text(800, 840, "4 · Prática guiada: “Estou te ouvindo”", "Onest", 18, 600, WHITE))
    notes = [
        ("O microfone só abre na prática", "Senão ele ouviria o vídeo."),
        ("Afinação antes de tudo", "Um violão desafinado não pode virar “falta de domínio” no modelo do aluno."),
        ("Sempre se sabe onde está", "“Etapa 3 de 7 · Posição dos dedos”, com voltar e avançar."),
    ]
    y = 540
    for hh, b in notes:
        y += note_card(sl, 1440, y, 360, hh, b, True, size=17) + 18
