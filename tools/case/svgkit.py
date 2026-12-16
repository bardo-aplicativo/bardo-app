"""Small SVG toolkit for the Bardo case study (docs/case).

Everything is plain SVG that Figma imports as editable layers: text stays text (measured here with
the project's own fonts, so wrapping and centring are computed, not guessed), shapes stay shapes,
the mascot and the logo come from the app's vector drawables, and screens are embedded images.
"""

import base64
import html
import io
import os
import re
import xml.etree.ElementTree as ET

from PIL import Image, ImageFont

REPO = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(REPO, "app", "src", "main", "res")
ASSETS = os.path.join(REPO, "docs", "case", "assets")

FONT_FILES = {
    "Fredoka": os.path.join(RES, "font", "fredoka.ttf"),
    "Onest": os.path.join(RES, "font", "onest.ttf"),
    "Inter": os.path.join(RES, "font", "inter.ttf"),
}
MONO = "Roboto Mono"

# Palette, from ui/theme/Color.kt (Figma "Bardo").
TEAL = "#00A1A1"
TEAL_DK = "#186066"
TEAL_DP = "#0E4247"
YEL = "#FABE0D"
ORG = "#FE975C"
WOOD = "#95613A"
WIRE = "#F1ECE4"
GRAY = "#F2F2F7"
RED = "#B3261E"
CREAM = "#FFF8EE"
WHITE = "#FFFFFF"
INK = "#0E4247"
MUTED_DK = "#A9CFD0"   # secondary text on dark teal
MUTED_LT = "#4F6F72"   # secondary text on cream

_fonts = {}


def _font(family, size, weight):
    key = (family, size, weight)
    if key not in _fonts:
        if family == MONO:
            family = "Inter"
        ft = ImageFont.truetype(FONT_FILES[family], int(round(size * 10)))
        if family == "Fredoka":
            ft.set_variation_by_axes([weight, 100])
        elif family == "Inter":
            ft.set_variation_by_axes([max(14, min(32, size)), weight])
        else:
            ft.set_variation_by_axes([weight])
        _fonts[key] = ft
    return _fonts[key]


def measure(s, family, size, weight):
    w = _font(family, size, weight).getlength(s) / 10.0
    if family == MONO:
        w = len(s) * size * 0.6
    return w


def metrics(family, size, weight):
    asc, desc = _font(family, size, weight).getmetrics()
    return asc / 10.0, desc / 10.0


def esc(s):
    return html.escape(s, quote=False)


def attr_esc(s):
    return html.escape(s, quote=True)


class Slide:
    W, H = 1920, 1080

    def __init__(self, num, slug, name):
        self.num = num
        self.slug = slug
        self.name = name
        self.parts = []
        self.defs = []
        self._n = 0

    def uid(self, prefix):
        self._n += 1
        return f"s{self.num:02d}-{prefix}{self._n}"

    def add(self, svg):
        self.parts.append(svg)
        return svg

    def body(self):
        defs = f"<defs>{''.join(self.defs)}</defs>" if self.defs else ""
        return defs + "".join(self.parts)

    def standalone(self):
        return (
            f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" '
            f'width="{self.W}" height="{self.H}" viewBox="0 0 {self.W} {self.H}">'
            f'<g id="{attr_esc(self.name)}">{self.body()}</g></svg>'
        )


# ---------- primitives ----------

def rect(x, y, w, h, fill, r=0, stroke=None, sw=1, opacity=None, dash=None):
    a = f'<rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}"'
    if r:
        a += f' rx="{r}" ry="{r}"'
    a += f' fill="{fill}"'
    if stroke:
        a += f' stroke="{stroke}" stroke-width="{sw}"'
    if dash:
        a += f' stroke-dasharray="{dash}"'
    if opacity is not None:
        a += f' opacity="{opacity}"'
    return a + "/>"


def circle(cx, cy, r, fill, stroke=None, sw=1, opacity=None):
    a = f'<circle cx="{cx:.1f}" cy="{cy:.1f}" r="{r:.1f}" fill="{fill}"'
    if stroke:
        a += f' stroke="{stroke}" stroke-width="{sw}"'
    if opacity is not None:
        a += f' opacity="{opacity}"'
    return a + "/>"


def line(x1, y1, x2, y2, stroke, sw=2, dash=None, cap="round", opacity=None):
    a = f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{stroke}" stroke-width="{sw}" stroke-linecap="{cap}"'
    if dash:
        a += f' stroke-dasharray="{dash}"'
    if opacity is not None:
        a += f' opacity="{opacity}"'
    return a + "/>"


def path(d, fill="none", stroke=None, sw=2, opacity=None, join="round", cap="round"):
    a = f'<path d="{d}" fill="{fill}"'
    if stroke:
        a += f' stroke="{stroke}" stroke-width="{sw}" stroke-linejoin="{join}" stroke-linecap="{cap}"'
    if opacity is not None:
        a += f' opacity="{opacity}"'
    return a + "/>"


def sparkle(cx, cy, r, fill, opacity=None):
    """The four-point Bardo sparkle (the star next to the logo)."""
    k = r * 0.18
    d = (f"M{cx:.1f},{cy - r:.1f} Q{cx + k:.1f},{cy - k:.1f} {cx + r:.1f},{cy:.1f} "
         f"Q{cx + k:.1f},{cy + k:.1f} {cx:.1f},{cy + r:.1f} Q{cx - k:.1f},{cy + k:.1f} {cx - r:.1f},{cy:.1f} "
         f"Q{cx - k:.1f},{cy - k:.1f} {cx:.1f},{cy - r:.1f}Z")
    return path(d, fill=fill, opacity=opacity)


def arrow(x1, y1, x2, y2, stroke, sw=2.5, head=10, dash=None):
    import math
    ang = math.atan2(y2 - y1, x2 - x1)
    hx1 = x2 - head * math.cos(ang - 0.45)
    hy1 = y2 - head * math.sin(ang - 0.45)
    hx2 = x2 - head * math.cos(ang + 0.45)
    hy2 = y2 - head * math.sin(ang + 0.45)
    return (line(x1, y1, x2, y2, stroke, sw, dash=dash)
            + path(f"M{hx1:.1f},{hy1:.1f} L{x2:.1f},{y2:.1f} L{hx2:.1f},{hy2:.1f}", stroke=stroke, sw=sw))


def group(content, name=None, transform=None, opacity=None):
    a = "<g"
    if name:
        a += f' id="{attr_esc(name)}"'
    if transform:
        a += f' transform="{transform}"'
    if opacity is not None:
        a += f' opacity="{opacity}"'
    return a + ">" + content + "</g>"


# ---------- text ----------

def text(x, y, s, family="Onest", size=20, weight=400, fill=INK, anchor="start", ls=None, name=None):
    """One line; y is the baseline. Centring is computed here so Figma imports it exactly."""
    w = measure(s, family, size, weight) + (len(s) * ls if ls else 0)
    if anchor == "middle":
        x -= w / 2
    elif anchor == "end":
        x -= w
    a = f'<text x="{x:.1f}" y="{y:.1f}" font-family="{family}" font-size="{size}" font-weight="{weight}" fill="{fill}"'
    if ls:
        a += f' letter-spacing="{ls}"'
    if name:
        a += f' id="{attr_esc(name)}"'
    return a + f">{esc(s)}</text>"


def para(x, y_top, width, s, family="Onest", size=20, weight=400, fill=INK, lh=1.35,
         align="left", bold=None, accent=YEL, name=None, max_lines=None):
    """Wrapped paragraph. Returns (svg, height). Supports **bold** and __accent__ runs and \\n."""
    bold = bold or (700 if family == "Fredoka" else 650)
    asc, desc = metrics(family, size, weight)
    L = size * lh
    lines = []
    for raw in s.split("\n"):
        toks = _tokens_fixed(raw, weight, bold, fill, accent)
        cur, cur_w = [], 0.0
        space_w = measure(" ", family, size, weight)
        for word, w, f, sp in toks:
            ww = measure(word, family, size, w)
            add = ww + (space_w if (cur and sp) else 0)
            if cur and cur_w + add > width:
                lines.append(cur)
                cur, cur_w = [(word, w, f, False)], ww
            else:
                cur.append((word, w, f, sp if cur else False))
                cur_w += add
        lines.append(cur)
    if max_lines and len(lines) > max_lines:
        raise ValueError(f"paragraph too long ({len(lines)} lines): {s[:60]}")
    out = []
    for i, ln in enumerate(lines):
        base = y_top + i * L + (L - (asc + desc)) / 2 + asc
        lw = sum(measure(wd, family, size, w) for wd, w, f, sp in ln) + \
            sum(measure(" ", family, size, weight) for wd, w, f, sp in ln if sp)
        lx = x
        if align == "center":
            lx = x + (width - lw) / 2
        elif align == "right":
            lx = x + width - lw
        if not ln:
            continue
        # Merge runs with the same style into tspans.
        runs = []
        for wd, w, f, sp in ln:
            piece = (" " if sp else "") + wd
            if runs and runs[-1][1] == w and runs[-1][2] == f:
                runs[-1][0] += piece
            else:
                runs.append([piece, w, f])
        if len(runs) == 1:
            out.append(f'<text x="{lx:.1f}" y="{base:.1f}" font-family="{family}" font-size="{size}" '
                       f'font-weight="{runs[0][1]}" fill="{runs[0][2]}" xml:space="preserve">{esc(runs[0][0])}</text>')
        else:
            spans = "".join(f'<tspan font-weight="{w}" fill="{f}">{esc(t)}</tspan>' for t, w, f in runs)
            out.append(f'<text x="{lx:.1f}" y="{base:.1f}" font-family="{family}" font-size="{size}" '
                       f'font-weight="{weight}" fill="{fill}" xml:space="preserve">{spans}</text>')
    svg = "".join(out)
    if name:
        svg = group(svg, name)
    return svg, len(lines) * L


def _tokens_fixed(raw, weight, bold, fill, accent):
    """Tokenise keeping track of spaces between words across style runs."""
    toks = []
    pending_space = False
    for m in re.finditer(r"\*\*(.+?)\*\*|__(.+?)__|([^*_]+|[*_])", raw):
        if m.group(1) is not None:
            chunk, w, f = m.group(1), bold, fill
        elif m.group(2) is not None:
            chunk, w, f = m.group(2), bold, accent
        else:
            chunk, w, f = m.group(3), weight, fill
        for p in re.split(r"( +)", chunk):
            if p == "":
                continue
            if p.strip() == "":
                pending_space = True
                continue
            if toks and not pending_space:
                # glued to the previous token (e.g. "**dedo 2**,"): same word, different style
                toks.append((p, w, f, False))
            else:
                toks.append((p, w, f, pending_space and bool(toks)))
            pending_space = False
    # Glue tokens without a space between them into one wrapping unit is not needed for layout
    # precision here; they are measured separately and stay on the same line in practice.
    return toks


def bullets(sl, x, y, width, items, size=20, fill=INK, dot=TEAL, gap=14, lh=1.35, family="Onest", weight=400):
    yy = y
    for it in items:
        L = size * lh
        sl.add(circle(x + 6, yy + L / 2, 5, dot))
        svg, h = para(x + 26, yy, width - 26, it, family, size, weight, fill, lh)
        sl.add(svg)
        yy += h + gap
    return yy - y


# ---------- images ----------

def _encode(img_path, w, h, cover):
    """PNG or JPEG (whichever is lighter), at most 2x the drawn size."""
    im = Image.open(img_path).convert("RGB")
    f = (max if cover else min)(2 * w / im.width, 2 * h / im.height)
    if f < 1:
        im = im.resize((max(1, round(im.width * f)), max(1, round(im.height * f))), Image.LANCZOS)
    png = io.BytesIO()
    im.save(png, "PNG", optimize=True)
    jpg = io.BytesIO()
    im.save(jpg, "JPEG", quality=90, optimize=True)
    if png.tell() <= 1.35 * jpg.tell():
        return "image/png", base64.b64encode(png.getvalue()).decode()
    return "image/jpeg", base64.b64encode(jpg.getvalue()).decode()


_img_cache = {}


def image(sl, x, y, w, h, name, r=0, fit="slice", crop_top=False, layer=None):
    """Embeds docs/case/assets/<name>.png, clipped to a (rounded) rectangle."""
    p = os.path.join(ASSETS, name + ".png")
    key = (p, round(w), round(h), fit)
    if key not in _img_cache:
        _img_cache[key] = _encode(p, w, h, fit == "slice")
    mime, data = _img_cache[key]
    par = "xMidYMin slice" if crop_top else ("xMidYMid slice" if fit == "slice" else "xMidYMid meet")
    img = (f'<image x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}" preserveAspectRatio="{par}" '
           f'xlink:href="data:{mime};base64,{data}"/>')
    cid = sl.uid("clip")
    sl.defs.append(f'<clipPath id="{cid}"><rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}" rx="{r}" ry="{r}"/></clipPath>')
    return group(f'<g clip-path="url(#{cid})">{img}</g>', layer or name)


def phone(sl, x, y, w, name, layer=None, bezel="#101415"):
    """Portrait phone with a Figma screen (412 x 917) inside. Returns (svg, height)."""
    sw = w
    sh = sw * 917 / 412
    pad = sw * 0.035
    body_r = sw * 0.13
    scr_r = sw * 0.10
    out = rect(x - pad, y - pad, sw + 2 * pad, sh + 2 * pad, bezel, r=body_r)
    out += image(sl, x, y, sw, sh, name, r=scr_r, crop_top=True, layer="tela")
    out += rect(x + sw / 2 - sw * 0.04, y + sw * 0.03, sw * 0.08, sw * 0.08 * 0.32 + 4, "#000000", r=6, opacity=0.85)
    return group(out, layer or f"celular {name}"), sh + 2 * pad


def landscape(sl, x, y, w, name, layer=None, bezel="#101415"):
    """Landscape phone with a Figma lesson screen (918 x 412) inside. Returns (svg, height)."""
    sw = w
    sh = sw * 412 / 918
    pad = sh * 0.05
    out = rect(x - pad * 1.6, y - pad, sw + 3.2 * pad, sh + 2 * pad, bezel, r=sh * 0.13)
    out += image(sl, x, y, sw, sh, name, r=sh * 0.08, layer="tela")
    return group(out, layer or f"celular deitado {name}"), sh + 2 * pad


def shadow_card(x, y, w, h, fill, r=24, stroke=None):
    return rect(x, y + 6, w, h, "#000000", r=r, opacity=0.08) + rect(x, y, w, h, fill, r=r, stroke=stroke, sw=1.5)


# ---------- Android vector drawables ----------

def _color(c):
    c = c.strip()
    if len(c) == 9:  # #AARRGGBB
        a = int(c[1:3], 16) / 255.0
        return "#" + c[3:], a
    return c, 1.0


AN = "{http://schemas.android.com/apk/res/android}"


def drawable(sl, name, x, y, w=None, h=None, layer=None):
    """Converts app/src/main/res/drawable/<name>.xml into an SVG group placed at (x, y)."""
    tree = ET.parse(os.path.join(RES, "drawable", name + ".xml"))
    root = tree.getroot()
    vw = float(root.get(AN + "viewportWidth"))
    vh = float(root.get(AN + "viewportHeight"))
    if w is None and h is None:
        w = vw
    s = (w / vw) if w is not None else (h / vh)

    def walk(node):
        out = []
        children = list(node)
        i = 0
        while i < len(children):
            ch = children[i]
            tag = ch.tag
            if tag == "path":
                d = ch.get(AN + "pathData")
                fc = ch.get(AN + "fillColor")
                sc = ch.get(AN + "strokeColor")
                a = f'<path d="{d}"'
                if fc:
                    col, al = _color(fc)
                    a += f' fill="{col}"'
                    if al < 1:
                        a += f' fill-opacity="{al:.3f}"'
                else:
                    a += ' fill="none"'
                if ch.get(AN + "fillType") == "evenOdd":
                    a += ' fill-rule="evenodd"'
                if sc:
                    col, al = _color(sc)
                    a += f' stroke="{col}" stroke-width="{ch.get(AN + "strokeWidth", "1")}"'
                    if ch.get(AN + "strokeLineCap"):
                        a += f' stroke-linecap="{ch.get(AN + "strokeLineCap")}"'
                out.append(a + "/>")
            elif tag == "group":
                tx = float(ch.get(AN + "translateX", 0))
                ty = float(ch.get(AN + "translateY", 0))
                sx = float(ch.get(AN + "scaleX", 1))
                sy = float(ch.get(AN + "scaleY", 1))
                px = float(ch.get(AN + "pivotX", 0))
                py = float(ch.get(AN + "pivotY", 0))
                rot = float(ch.get(AN + "rotation", 0))
                tr = f"translate({tx + px},{ty + py}) rotate({rot}) scale({sx},{sy}) translate({-px},{-py})"
                out.append(f'<g transform="{tr}">{walk(ch)}</g>')
            elif tag == "clip-path":
                cid = sl.uid("vclip")
                sl.defs.append(f'<clipPath id="{cid}"><path d="{ch.get(AN + "pathData")}"/></clipPath>')
                rest = ET.Element("group")
                for later in children[i + 1:]:
                    rest.append(later)
                out.append(f'<g clip-path="url(#{cid})">{walk(rest)}</g>')
                break
            i += 1
        return "".join(out)

    inner = walk(root)
    return group(inner, layer or name, transform=f"translate({x:.1f},{y:.1f}) scale({s:.5f})"), (vw * s, vh * s)


# ---------- WCAG ----------

def _lin(c):
    c = c / 255.0
    return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4


def contrast(a, b):
    def L(h):
        h = h.lstrip("#")
        r, g, bb = (int(h[i:i + 2], 16) for i in (0, 2, 4))
        return 0.2126 * _lin(r) + 0.7152 * _lin(g) + 0.0722 * _lin(bb)
    l1, l2 = sorted((L(a), L(b)), reverse=True)
    return (l1 + 0.05) / (l2 + 0.05)
