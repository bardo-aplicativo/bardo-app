"""Traces a flat-colour illustration (a PNG with few colours) into one Android VectorDrawable.

Each opaque pixel is grouped into one of K colours; every colour becomes one smooth path. The
largest colour is drawn first over the whole silhouette, the others on top, from the largest to
the smallest, so no gaps show between them.

A flat background colour that is really a separate shape in Figma (like the dark circle behind the
lute) can be left out with --drop RRGGBB: its pixels inside the drawing take the closest other colour,
so the thin lines over it do not get dark specks. Draw that shape again with --circle cx,cy,r,RRGGBB.

Use (needs Python with numpy, opencv and Pillow):
    python3 tools/trace_flat_image.py picture.png out.xml K "comment" [--drop RRGGBB] [--circle cx,cy,r,RRGGBB]
The lute of the "O corpo do violão" exercise (Figma node 843:933, exported at 1x) was made with:
    python3 tools/trace_flat_image.py lute.png img_exercise_lute.xml 7 "..." --drop 0E4247 --circle 161,146,137,0E4247
"""
import sys
import numpy as np, cv2
from PIL import Image

args = sys.argv[1:]
opt = lambda name: args[args.index(name) + 1] if name in args else None
DROP, CIRCLE = opt("--drop"), opt("--circle")
SRC, OUT, K = args[0], args[1], int(args[2])
NOTE = args[3] if len(args) > 3 and not args[3].startswith("--") else ""
im = np.array(Image.open(SRC).convert("RGBA")).astype(np.float32)
H, W = im.shape[:2]
opaque = im[:, :, 3] > 128
pixels = im[:, :, :3][opaque]
crit = (cv2.TERM_CRITERIA_EPS + cv2.TERM_CRITERIA_MAX_ITER, 50, 0.5)
_, labels, centers = cv2.kmeans(pixels, K, None, crit, 5, cv2.KMEANS_PP_CENTERS)
lab = np.full((H, W), -1, np.int32)
lab[opaque] = labels[:, 0]

S = 8
def smooth(c, sigma):
    pts = c[:, 0, :].astype(float)
    if len(pts) < 8:
        return pts
    r = int(3 * sigma)
    k = np.exp(-0.5 * (np.arange(-r, r + 1) / sigma) ** 2); k /= k.sum()
    ext = np.concatenate([pts[-r:], pts, pts[:r]])
    return np.stack([np.convolve(ext[:, j], k, mode="valid") for j in (0, 1)], 1)

def trace(mask, thresh=0.42):
    m = cv2.GaussianBlur(mask.astype(np.float32), (0, 0), 0.55)
    big = cv2.resize(m, (W * S, H * S), interpolation=cv2.INTER_CUBIC)
    cs, _ = cv2.findContours((big > thresh).astype(np.uint8), cv2.RETR_CCOMP, cv2.CHAIN_APPROX_NONE)
    parts = []
    for c in cs:
        if cv2.contourArea(c) < S * S * 0.8:
            continue
        sm = smooth(c, min(7.0, len(c) / 12))
        ap = cv2.approxPolyDP(sm.astype(np.float32).reshape(-1, 1, 2), 1.2, True)[:, 0, :].astype(float)
        pts = ap / S
        r = lambda v: ("%.1f" % v).rstrip("0").rstrip(".")
        parts.append("M" + "L".join(f"{r(x)},{r(y)}" for x, y in pts) + "Z")
    return "".join(parts)

hexc = lambda c: "#FF%02X%02X%02X" % tuple(int(round(v)) for v in c)
silhouette = opaque
keep = list(range(K))
if DROP:
    target = np.array([int(DROP[i:i + 2], 16) for i in (0, 2, 4)], np.float32)
    dropped = int(np.argmin(((centers - target) ** 2).sum(1)))
    keep.remove(dropped)
    shape = (opaque & (lab != dropped)).astype(np.uint8)
    shape = cv2.morphologyEx(shape, cv2.MORPH_CLOSE, np.ones((5, 5), np.uint8))
    cs, _ = cv2.findContours(shape, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    filled = np.zeros_like(shape); cv2.drawContours(filled, cs, -1, 1, -1)
    silhouette = filled.astype(bool)
    inside = silhouette & (lab == dropped)
    others = centers[keep]
    near = np.argmin(((im[:, :, :3][inside][:, None, :] - others[None]) ** 2).sum(2), 1)
    lab[inside] = np.array(keep)[near]
    lab[~silhouette] = -1
order = sorted(keep, key=lambda i: -(lab == i).sum())
paths = []
if CIRCLE:
    cx, cy, r, col = CIRCLE.split(",")
    cx, cy, r = float(cx), float(cy), float(r)
    paths.append(("#FF" + col.upper(), f"M{cx - r},{cy}A{r},{r} 0 1,0 {cx + r},{cy}A{r},{r} 0 1,0 {cx - r},{cy}Z"))
paths.append((hexc(centers[order[0]]), trace(silhouette, 0.5)))
paths += [(hexc(centers[i]), trace(lab == i)) for i in order[1:]]
body = "\n".join(f'<path android:fillColor="{c}" android:fillType="evenOdd" android:pathData="{d}"/>' for c, d in paths if d)
open(OUT, "w").write(
    f'<?xml version="1.0" encoding="utf-8"?>\n<!-- {NOTE} Traced by tools/trace_flat_image.py. -->\n'
    f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{W}dp" android:height="{H}dp" '
    f'android:viewportWidth="{W}" android:viewportHeight="{H}">\n{body}\n</vector>\n')
print([hexc(centers[i]) for i in order], len(body))
