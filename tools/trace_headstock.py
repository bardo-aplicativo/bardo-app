"""Traces the tuner headstock picture (Figma "image 41", 348 x 522) into vector layers.

Every opaque pixel gets the nearest palette colour; each colour becomes one smooth path. The pegs and
strings are split one by one so the app can colour the selected one. Output: VectorDrawable XMLs.

Use (needs Python with numpy, opencv and Pillow):
    python3 tools/trace_headstock.py picture.png app/src/main/res/drawable
where picture.png is the Figma node 518:161 exported at 1x (348 x 522, transparent background).
The Bardo logo on the head (Figma group 524:377) is appended to img_tuner_headstock.xml by hand.
"""
import json, sys
import numpy as np, cv2
from PIL import Image

SRC, OUT = sys.argv[1], sys.argv[2]
im = np.array(Image.open(SRC).convert("RGBA")).astype(int)
H, W = im.shape[:2]
pal = {
    "outline": (0x2a, 0x0c, 0x06), "body": (0xfe, 0x94, 0x58), "side": (0xbd, 0x71, 0x4a),
    "peg": (0xf6, 0xb8, 0x10), "teal": (0x00, 0xa1, 0xa1), "cream": (0xff, 0xee, 0xd8),
    "rod": (0xf6, 0x93, 0x06), "rod2": (0xe7, 0x89, 0x06), "rod3": (0xc0, 0x6f, 0x06),
    "light": (0xd9, 0xd9, 0xd9), "black": (0, 0, 0), "dteal": (0x18, 0x60, 0x66),
}
names = list(pal)
P = np.array([pal[n] for n in names])
opaque = im[:, :, 3] > 128
cls = ((im[:, :, None, :3] - P[None, None]) ** 2).sum(3).argmin(2)
cls[~opaque] = -1
C = lambda *ns: np.isin(cls, [names.index(n) for n in ns])
yy, xx = np.mgrid[0:H, 0:W]
peg_zone = (xx < 72) | (xx > 276)

# Strings, low E to high E: (top x, top y) at the post, (bottom x) at y = 521.
STRINGS = [((121, 330), 117), ((123, 237), 138), ((122, 143), 162), ((226, 143), 184), ((224, 237), 205), ((226, 330), 230)]
string_px = C("cream", "teal", "light") & ~peg_zone
d = []
for (tx, ty), bx in STRINGS:
    ax, ay, bxx, byy = tx, ty, bx, H - 1
    vx, vy = bxx - ax, byy - ay
    t = np.clip(((xx - ax) * vx + (yy - ay) * vy) / (vx * vx + vy * vy), 0, 1)
    d.append(np.hypot(xx - (ax + t * vx), yy - (ay + t * vy)))
owner = np.argmin(np.stack(d), 0)
# The coils around each post belong to that post's string, even where another string passes close by.
for i, ((tx, ty), _) in enumerate(STRINGS):
    x0, x1 = (110, 129) if tx < 174 else (218, 238)
    box = (xx >= x0) & (xx <= x1) & (yy >= ty - 14) & (yy <= ty + 14)
    owner[box] = i

peg_px = C("peg", "teal", "light", "black", "dteal") & peg_zone
# Pegs, same order as the strings: left column bottom to top is E6, A, D; right top to bottom is G, B, E1.
PEG_CENTERS = [(36, 330), (36, 237), (36, 143), (312, 143), (312, 237), (312, 330)]
ncomp, lab, stats, cent = cv2.connectedComponentsWithStats(peg_px.astype(np.uint8))
peg_masks = []
for (cx, cy) in PEG_CENTERS:
    k = lab[cy, cx]
    assert k > 0, (cx, cy)
    m = (lab == k).astype(np.uint8)
    cs, _ = cv2.findContours(m, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    filled = np.zeros_like(m); cv2.drawContours(filled, cs, -1, 1, -1)  # letters filled in
    peg_masks.append(filled.astype(bool))
    x, y, w, h = cv2.boundingRect(cs[0])
    print("peg", (cx, cy), "bbox", x, y, w, h)

S = 8
def smooth(c, sigma):
    # Moves every contour point towards its neighbours (closed curve): removes the pixel stairs.
    pts = c[:, 0, :].astype(float)
    n = len(pts)
    if n < 8:
        return pts
    r = int(3 * sigma)
    k = np.exp(-0.5 * (np.arange(-r, r + 1) / sigma) ** 2); k /= k.sum()
    ext = np.concatenate([pts[-r:], pts, pts[:r]])
    return np.stack([np.convolve(ext[:, j], k, mode="valid") for j in (0, 1)], 1)

def trace(mask, thresh=0.42, eps=1.2, sigma=7.0):
    m = cv2.GaussianBlur(mask.astype(np.float32), (0, 0), 0.55)
    big = cv2.resize(m, (W * S, H * S), interpolation=cv2.INTER_CUBIC)
    b = (big > thresh).astype(np.uint8)
    cs, _ = cv2.findContours(b, cv2.RETR_CCOMP, cv2.CHAIN_APPROX_NONE)
    parts = []
    for c in cs:
        if cv2.contourArea(c) < S * S * 0.8:
            continue
        sm = smooth(c, min(sigma, len(c) / 12))
        ap = cv2.approxPolyDP(sm.astype(np.float32).reshape(-1, 1, 2), eps, True)[:, 0, :].astype(float)
        pts = (ap + 0.5) / S - 0.5 + 0.5  # pixel centres -> picture coordinates
        r = lambda v: ("%.2f" % v).rstrip("0").rstrip(".")
        parts.append("M" + "L".join(f"{r(x)},{r(y)}" for x, y in pts) + "Z")
    return "".join(parts)

def vector(paths, comment):
    body = "\n".join(f'<path android:fillColor="{col}" android:fillType="evenOdd" android:pathData="{d}"/>' for col, d in paths if d)
    return (f'<?xml version="1.0" encoding="utf-8"?>\n<!-- {comment} -->\n'
            f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{W}dp" android:height="{H}dp" '
            f'android:viewportWidth="{W}" android:viewportHeight="{H}">\n{body}\n</vector>\n')

hexc = lambda n: "#FF%02X%02X%02X" % pal[n]
pegs_all = np.any(peg_masks, 0)
strings_all = string_px
base = [
    (hexc("outline"), trace(opaque, 0.5)),
    (hexc("side"), trace(C("side"))),
    (hexc("body"), trace(C("body"))),
    (hexc("rod"), trace(C("rod") | (C("dteal") & ~pegs_all))),
    (hexc("rod2"), trace(C("rod2"))),
    (hexc("rod3"), trace(C("rod3"))),
]
note = "Traced from the Figma tuner picture (node 518:161) by tools/trace_headstock.py."
open(f"{OUT}/img_tuner_headstock.xml", "w").write(vector(base, note + " Body, slots and posts; strings and pegs are separate."))
for i in range(6):
    s = trace(strings_all & (owner == i), 0.40)
    open(f"{OUT}/img_tuner_string_{6 - i}.xml", "w").write(vector([(hexc("cream"), s)], note + f" String {6 - i} (tinted by the app)."))
    p = trace(peg_masks[i])
    open(f"{OUT}/img_tuner_peg_{6 - i}.xml", "w").write(vector([(hexc("peg"), p)], note + f" Peg of string {6 - i} (tinted by the app)."))
