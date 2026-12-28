#!/usr/bin/env python3
"""Draws docs/bench-*.svg from results.json, each for GitHub's light and dark theme."""
import json
from pathlib import Path
from xml.sax.saxutils import escape

HERE = Path(__file__).resolve().parent
DOCS = HERE.parent.parent / "docs"
THEMES = {
    "light": {"ink": "#1f2328", "soft": "#59636e", "axis": "#c2c2c2", "lintel": "#257de0", "detekt": "#a3a9b1"},
    "dark": {"ink": "#f0f6fc", "soft": "#9198a1", "axis": "#474747", "lintel": "#338ced", "detekt": "#6e7681"},
}
WIDTH, LEFT, RIGHT, BAR, ROW, GROUP = 760, 150, 80, 16, 18, 52


def number(v, unit):
    if unit == "MB":
        return f"{v / 1000:.1f} GB" if v >= 1000 else f"{v:.0f} MB"
    return f"{v:.0f} s" if v >= 10 else f"{v:.1f} s" if v >= 1 else f"{v:.2f} s"


def bar(x, y, w, colour):
    w = max(w, 2)
    r = min(4, w / 2)
    return f'<path d="M{x} {y}h{w - r:.1f}a{r} {r} 0 0 1 {r} {r}v{BAR - 2 * r}a{r} {r} 0 0 1 -{r} {r}h-{w - r:.1f}z" fill="{colour}"/>'


def chart(name, panels):
    """panels: (title, unit, [(label, note, lintel, detekt)]); each panel has a scale of its own."""
    for theme, c in THEMES.items():
        out, y = [], 12
        x = LEFT
        for tool, text in (("lintel", "Lintel"), ("detekt", "detekt 1.23.4")):
            out.append(f'<rect x="{x}" y="{y - 9}" width="10" height="10" rx="2" fill="{c[tool]}"/>'
                       f'<text x="{x + 16}" y="{y}" fill="{c["soft"]}">{text}</text>')
            x += 80
        for title, unit, rows in panels:
            y += 34
            out.append(f'<text x="{LEFT}" y="{y}" fill="{c["ink"]}" font-weight="600">{escape(title)}</text>')
            y += 12
            top = max(max(r[2:]) for r in rows)
            out.append(f'<path d="M{LEFT - .5} {y}v{GROUP * len(rows) - 8}" stroke="{c["axis"]}"/>')
            for label, note, *values in rows:
                out.append(f'<text x="{LEFT - 12}" y="{y + 17}" text-anchor="end" fill="{c["ink"]}">{escape(label)}</text>'
                           f'<text x="{LEFT - 12}" y="{y + 33}" text-anchor="end" fill="{c["soft"]}" font-size="11">{escape(note)}</text>')
                for i, (tool, v) in enumerate(zip(("lintel", "detekt"), values)):
                    w = v / top * (WIDTH - LEFT - RIGHT)
                    by = y + 4 + i * ROW
                    weight = ' font-weight="600"' if tool == "lintel" else ""
                    out.append(bar(LEFT, by, w, c[tool]))
                    out.append(f'<text x="{LEFT + max(w, 2) + 8:.1f}" y="{by + 12}" fill="{c["ink"]}"{weight}>{number(v, unit)}</text>')
                y += GROUP
        alt = "; ".join(f"{t}: " + ", ".join(f"{r[0]} {number(r[2], u)} against {number(r[3], u)}" for r in rows) for t, u, rows in panels)
        (DOCS / f"bench-{name}-{theme}.svg").write_text(
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {y + 4}" width="{WIDTH}" height="{y + 4}" role="img" '
            f'font-family="-apple-system,BlinkMacSystemFont,Segoe UI,Helvetica,Arial,sans-serif" font-size="13">\n'
            f'<title>Lintel against detekt. {escape(alt)}</title>\n' + "\n".join(out) + "\n</svg>\n")


def main():
    r = json.loads((HERE / "results.json").read_text())
    DOCS.mkdir(exist_ok=True)

    def rows(metric):
        return [("detekt's code" if n == "detekt" else n, f"{c['lines'] / 1e6:.1f}M lines" if c["lines"] >= 1e6 else f"{c['lines'] / 1e3:.0f}K lines",
                 c["lintel"][metric]["median"], c["detekt"][metric]["median"]) for n, c in r["cli"].items()]

    chart("time", [("Wall-clock time", "s", rows("wall"))])
    chart("resources", [("Peak memory", "MB", rows("rss")), ("CPU time, all cores", "s", rows("cpu"))])
    g = r["gradle"]
    chart("gradle", [("Gradle build with one task, ktor", "s", [
        (label, note, g[k]["lintel"]["wall"]["median"], g[k]["detekt"]["wall"]["median"])
        for k, label, note in (("warm", "warm daemon", "local work"), ("cold", "no daemon", "as on CI"))])])


main()
