"""Writes docs/case/slides/*.svg (one Figma frame per slide), docs/case/bardo-case-completo.svg (every
slide stacked, for one long Behance page) and, with --png, preview images in docs/case/png.

    python3 tools/case/make.py [--png] [--only 3,5]
"""

import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import build_case  # noqa: E402
import slides_b  # noqa: E402,F401
import slides_c  # noqa: E402,F401
from build_case import SLIDES, OUT  # noqa: E402
from svgkit import Slide  # noqa: E402


def main():
    only = None
    if "--only" in sys.argv:
        only = {int(n) for n in sys.argv[sys.argv.index("--only") + 1].split(",")}
    os.makedirs(os.path.join(OUT, "slides"), exist_ok=True)
    built = []
    for i, (slug, name, fn) in enumerate(SLIDES, start=1):
        sl = Slide(i, slug, name)
        fn(sl)
        built.append(sl)
        if only and i not in only:
            continue
        p = os.path.join(OUT, "slides", f"{i:02d}-{slug}.svg")
        with open(p, "w", encoding="utf-8") as f:
            f.write(sl.standalone())
        print(f"{p}  {os.path.getsize(p) / 1e6:.2f} MB")
    assert len(built) == build_case.TOTAL, f"TOTAL is {build_case.TOTAL}, built {len(built)}"
    if not only:
        h = 1080 * len(built)
        body = "".join(
            f'<g id="{sl.name}" transform="translate(0,{(sl.num - 1) * 1080})">{sl.body()}</g>' for sl in built)
        p = os.path.join(OUT, "bardo-case-completo.svg")
        with open(p, "w", encoding="utf-8") as f:
            f.write(f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" '
                    f'width="1920" height="{h}" viewBox="0 0 1920 {h}">{body}</svg>')
        print(f"{p}  {os.path.getsize(p) / 1e6:.2f} MB")


if __name__ == "__main__":
    main()
