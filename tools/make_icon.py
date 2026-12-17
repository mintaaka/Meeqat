"""Generates Meeqat's launcher icon (Kashmiri masjid, minimal, light glass) from one geometry.

Outputs:
  * ic_launcher_foreground.xml  - coloured adaptive-icon foreground (vector drawable)
  * ic_launcher_monochrome.xml  - themed-icon silhouette (Android 13+)
  * icon_preview.png            - the icon rendered on its background, in a circle and a
                                  rounded-square mask, at large and small sizes

Pure standard library. Shapes are polygons and quadratic curves in the 108x108 adaptive-icon
viewport; the same data is written to XML and rasterised for the preview.
"""
import math
import struct
import sys
import zlib

AXIS = 54.0


# ---------------------------------------------------------------- geometry helpers
def mirror(points):
    return [(2 * AXIS - x, y) for x, y in reversed(points)]


def arch(x0, x1, base, spring, apex):
    """Pointed (Kashmiri) arch opening: segments as ('M'|'L'|'Q', points)."""
    xm = (x0 + x1) / 2
    return [
        ("M", (x0, base)),
        ("L", (x0, spring)),
        ("Q", (x0, spring - (spring - apex) * 0.62), (xm, apex)),
        ("Q", (x1, spring - (spring - apex) * 0.62), (x1, spring)),
        ("L", (x1, base)),
        ("Z",),
    ]


def poly(points):
    segs = [("M", points[0])] + [("L", p) for p in points[1:]] + [("Z",)]
    return segs


def rect(x0, y0, x1, y1):
    return poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)])


def flatten(segs, steps=10):
    """Polygons (lists of points) for rasterising."""
    out, cur, start = [], [], None
    for s in segs:
        if s[0] == "M":
            if cur:
                out.append(cur)
            cur = [s[1]]
            start = s[1]
        elif s[0] == "L":
            cur.append(s[1])
        elif s[0] == "Q":
            p0 = cur[-1]
            c, p1 = s[1], s[2]
            for k in range(1, steps + 1):
                t = k / steps
                x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * c[0] + t * t * p1[0]
                y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * c[1] + t * t * p1[1]
                cur.append((x, y))
        elif s[0] == "Z":
            if cur:
                out.append(cur)
            cur = []
    if cur:
        out.append(cur)
    return out


def path_data(segs):
    def f(v):
        return ("%.2f" % v).rstrip("0").rstrip(".")
    parts = []
    for s in segs:
        if s[0] in ("M", "L"):
            parts.append("%s%s,%s" % (s[0], f(s[1][0]), f(s[1][1])))
        elif s[0] == "Q":
            parts.append("Q%s,%s %s,%s" % (f(s[1][0]), f(s[1][1]), f(s[2][0]), f(s[2][1])))
        else:
            parts.append("Z")
    return " ".join(parts)


# ---------------------------------------------------------------- the masjid
# Central tower: spire, then three flared tiers (the copper roofs) over lantern storeys.
central_spire = poly([(54, 20.6), (56.3, 31.6), (51.7, 31.6)])
central_roofs = [
    poly([(49.9, 31.6), (58.1, 31.6), (60.3, 34.7), (47.7, 34.7)]),
    poly([(46.4, 38.5), (61.6, 38.5), (64.8, 42.3), (43.2, 42.3)]),
    poly([(41.8, 46.9), (66.2, 46.9), (70.0, 51.0), (38.0, 51.0)]),
]
central_storeys = [rect(49.3, 34.7, 58.7, 38.5), rect(45.0, 42.3, 63.0, 46.9)]

# Left side tower (the right one is its mirror image): lower spire and two tiers.
left_spire = [(36.6, 29.6), (38.3, 37.6), (34.9, 37.6)]
left_roofs = [
    [(33.4, 37.6), (39.8, 37.6), (41.6, 40.5), (31.6, 40.5)],
    [(30.2, 44.7), (43.0, 44.7), (45.0, 48.3), (28.2, 48.3)],
]
left_storey = [(33.2, 40.5), (40.0, 40.5), (40.0, 44.7), (33.2, 44.7)]
left_shaft = [(32.6, 48.3), (40.6, 48.3), (40.6, 60.0), (32.6, 60.0)]

side_spires = [poly(left_spire), poly(mirror(left_spire))]
side_roofs = [poly(r) for r in left_roofs] + [poly(mirror(r)) for r in left_roofs]
side_walls = [poly(left_storey), poly(mirror(left_storey)), poly(left_shaft), poly(mirror(left_shaft))]

# The hall: a broad gable (copper band) over a frosted wall, with a pointed-arch door.
gable = poly([(54, 49.4), (79.0, 61.2), (76.4, 62.8), (54, 52.8), (31.6, 62.8), (29.0, 61.2)])
hall_wall = poly([(31.8, 62.6), (54, 52.6), (76.2, 62.6), (76.2, 77.0), (31.8, 77.0)])
door = arch(49.5, 58.5, 77.0, 69.4, 63.2)
win_left = arch(37.4, 41.6, 74.2, 70.6, 67.4)
win_right = arch(66.4, 70.6, 74.2, 70.6, 67.4)
plinth = poly([(32.2, 77.0), (75.8, 77.0), (76.6, 78.7), (31.4, 78.7)])

# Scale the whole masjid to 95% about its centre, so it sits well inside the safe zone.
def fit(segs, s=0.95, cx=54.0, cy=50.5):
    out = []
    for seg in segs:
        if seg[0] == "Z":
            out.append(seg)
        else:
            out.append((seg[0],) + tuple((cx + (x - cx) * s, cy + (y - cy) * s) for x, y in seg[1:]))
    return out


central_spire = fit(central_spire)
central_roofs = [fit(r) for r in central_roofs]
central_storeys = [fit(r) for r in central_storeys]
side_spires = [fit(r) for r in side_spires]
side_roofs = [fit(r) for r in side_roofs]
side_walls = [fit(r) for r in side_walls]
gable, hall_wall, door, win_left, win_right, plinth = (
    fit(gable), fit(hall_wall), fit(door), fit(win_left), fit(win_right), fit(plinth)
)

roofs = [central_spire] + central_roofs + side_spires + side_roofs + [gable]
walls = side_walls + central_storeys + [hall_wall, plinth]
openings = [door, win_left, win_right]
silhouette = roofs + walls


# ---------------------------------------------------------------- paints
def argb(h):
    h = h.lstrip("#")
    if len(h) == 6:
        h = "FF" + h
    v = int(h, 16)
    return ((v >> 16) & 255) / 255, ((v >> 8) & 255) / 255, (v & 255) / 255, ((v >> 24) & 255) / 255


COPPER = ("linear", (40, 22), (68, 62), [(0.0, "#FFFFDDA8"), (0.45, "#FFF2A45A"), (1.0, "#FFC9682E")])
FROST = ("linear", (34, 44), (74, 80), [(0.0, "#E6FFFFFF"), (0.55, "#B8E6F4F1"), (1.0, "#99BFE3DD")])
DARK_GLASS = ("linear", (54, 63), (54, 78), [(0.0, "#D9123A44"), (1.0, "#F2061C24")])
SHEEN = ("linear", (30, 20), (62, 58), [(0.0, "#73FFFFFF"), (0.55, "#1AFFFFFF"), (0.56, "#00FFFFFF"), (1.0, "#00FFFFFF")])
GLOW = ("radial", (54, 54), 33, [(0.0, "#38CFFAF2"), (0.65, "#14CFFAF2"), (1.0, "#00CFFAF2")])
EDGE = "#B3FFFFFF"  # thin light edge along roof tops (glass catching light)


def gradient_xml(paint, indent):
    pad = " " * indent
    if paint[0] == "linear":
        (sx, sy), (ex, ey), stops = paint[1], paint[2], paint[3]
        head = ('%s<gradient\n%s    android:type="linear"\n%s    android:startX="%g"\n%s    android:startY="%g"\n'
                '%s    android:endX="%g"\n%s    android:endY="%g">\n') % (pad, pad, pad, sx, pad, sy, pad, ex, pad, ey)
    else:
        (cx, cy), r, stops = paint[1], paint[2], paint[3]
        head = ('%s<gradient\n%s    android:type="radial"\n%s    android:centerX="%g"\n%s    android:centerY="%g"\n'
                '%s    android:gradientRadius="%g">\n') % (pad, pad, pad, cx, pad, cy, pad, r)
    items = "".join('%s    <item android:color="%s" android:offset="%g" />\n' % (pad, c, o) for o, c in stops)
    return head + items + "%s</gradient>\n" % pad


def filled_path(segs, paint, comment=None, fill_type=None, indent=4):
    pad = " " * indent
    out = ""
    if comment:
        out += "%s<!-- %s -->\n" % (pad, comment)
    ft = '\n%s    android:fillType="%s"' % (pad, fill_type) if fill_type else ""
    if isinstance(paint, str):
        return out + '%s<path\n%s    android:fillColor="%s"%s\n%s    android:pathData="%s" />\n' % (
            pad, pad, paint, ft, pad, path_data(segs))
    out += '%s<path%s\n%s    android:pathData="%s">\n' % (pad, ft, pad, path_data(segs))
    out += '%s    <aapt:attr name="android:fillColor">\n' % pad
    out += gradient_xml(paint, indent + 8)
    out += "%s    </aapt:attr>\n%s</path>\n" % (pad, pad)
    return out


def combine(shapes):
    segs = []
    for s in shapes:
        segs += s
    return segs


def roof_top_edges():
    """Short light strokes along the upper edge of each flared roof (glass edge highlight)."""
    edges = []
    for r in central_roofs + side_roofs:
        pts = [s[1] for s in r if s[0] in ("M", "L")]
        (x0, y0), (x1, y1) = pts[0], pts[1]
        edges.append([("M", (x0 + 0.6, y0 + 0.35)), ("L", (x1 - 0.6, y1 + 0.35))])
    return edges


def foreground_xml():
    x = ('<?xml version="1.0" encoding="utf-8"?>\n'
         '<!-- Meeqat launcher icon: a minimal Kashmiri masjid (tiered spires, gabled hall,\n'
         '     pointed-arch door) in frosted glass with copper roofs. Generated by tools/make_icon.py. -->\n'
         '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
         '    xmlns:aapt="http://schemas.android.com/aapt"\n'
         '    android:width="108dp"\n    android:height="108dp"\n'
         '    android:viewportWidth="108"\n    android:viewportHeight="108">\n\n')
    x += filled_path(poly([(18, 18), (90, 18), (90, 90), (18, 90)]), GLOW, "Soft light behind the masjid") + "\n"
    x += filled_path(combine(walls), FROST, "Frosted glass walls: side towers, central storeys, hall and plinth") + "\n"
    x += filled_path(combine(roofs), COPPER, "Copper spires, tiered roofs and the hall's gable") + "\n"
    x += filled_path(combine(openings), DARK_GLASS, "Pointed-arch door and windows, dark glass") + "\n"
    # Glass sheen, clipped to the silhouette
    x += "    <!-- Diagonal glass sheen across the whole masjid -->\n    <group>\n"
    x += '        <clip-path android:pathData="%s" />\n' % path_data(combine(silhouette))
    x += filled_path(poly([(18, 18), (90, 18), (90, 90), (18, 90)]), SHEEN, indent=8)
    x += "    </group>\n\n"
    x += "    <!-- Light catching the top edge of each roof -->\n"
    for e in roof_top_edges():
        x += ('    <path\n        android:fillColor="#00000000"\n        android:pathData="%s"\n'
              '        android:strokeColor="%s"\n        android:strokeLineCap="round"\n'
              '        android:strokeWidth="0.55" />\n') % (path_data(e), EDGE)
    x += "</vector>\n"
    return x


def monochrome_xml():
    x = ('<?xml version="1.0" encoding="utf-8"?>\n'
         '<!-- Themed-icon silhouette of the Kashmiri masjid. Generated by tools/make_icon.py. -->\n'
         '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
         '    android:width="108dp"\n    android:height="108dp"\n'
         '    android:viewportWidth="108"\n    android:viewportHeight="108">\n\n')
    others = [s for s in silhouette if s is not hall_wall]
    x += filled_path(combine(others), "#FF000000", "Spires, roofs, towers and plinth") + "\n"
    x += filled_path(combine([hall_wall] + openings), "#FF000000", "Hall wall with the door and windows cut out",
                     fill_type="evenOdd")
    x += "</vector>\n"
    return x


# ---------------------------------------------------------------- rasteriser (preview)
def paint_at(paint, x, y):
    if isinstance(paint, str):
        return argb(paint)
    if paint[0] == "linear":
        (sx, sy), (ex, ey), stops = paint[1], paint[2], paint[3]
        dx, dy = ex - sx, ey - sy
        t = ((x - sx) * dx + (y - sy) * dy) / (dx * dx + dy * dy)
    else:
        (cx, cy), r, stops = paint[1], paint[2], paint[3]
        t = math.hypot(x - cx, y - cy) / r
    t = min(max(t, 0.0), 1.0)
    cols = [(o, argb(c)) for o, c in stops]
    for (o0, c0), (o1, c1) in zip(cols, cols[1:]):
        if t <= o1:
            u = 0 if o1 == o0 else (t - o0) / (o1 - o0)
            return tuple(c0[i] + (c1[i] - c0[i]) * u for i in range(4))
    return cols[-1][1]


def spans(polygons, y, even_odd=False):
    """Inside intervals of the row at height y (non-zero or even-odd)."""
    xs = []
    for pts in polygons:
        n = len(pts)
        for i in range(n):
            (x0, y0), (x1, y1) = pts[i], pts[(i + 1) % n]
            if (y0 <= y < y1) or (y1 <= y < y0):
                x = x0 + (y - y0) * (x1 - x0) / (y1 - y0)
                xs.append((x, 1 if y1 > y0 else -1))
    xs.sort()
    out, wind = [], 0
    for i, (x, d) in enumerate(xs):
        before = (wind % 2 == 1) if even_odd else (wind != 0)
        wind += d
        after = (wind % 2 == 1) if even_odd else (wind != 0)
        if not before and after:
            start = x
        elif before and not after:
            out.append((start, x))
    return out


def render(size, scale_ss=3):
    """Composites the icon (background + foreground) into a size x size RGB float buffer."""
    hi = size * scale_ss
    k = 108.0 / hi
    buf = [[0.0, 0.0, 0.0] for _ in range(hi * hi)]
    bg_lin = ("linear", (10, 8), (98, 102), [(0.0, "#FF0E4451"), (0.52, "#FF072934"), (1.0, "#FF03151D")])
    bg_rad = ("radial", (34, 28), 62, [(0.0, "#5522B8A6"), (1.0, "#00147A75")])

    def blend(idx, col, cov=1.0):
        a = col[3] * cov
        p = buf[idx]
        p[0] += (col[0] - p[0]) * a
        p[1] += (col[1] - p[1]) * a
        p[2] += (col[2] - p[2]) * a

    for py in range(hi):
        vy = (py + 0.5) * k
        for px in range(hi):
            vx = (px + 0.5) * k
            idx = py * hi + px
            blend(idx, paint_at(bg_lin, vx, vy))
            blend(idx, paint_at(bg_rad, vx, vy))

    def fill(polys, paint, even_odd=False, clip=None):
        for py in range(hi):
            vy = (py + 0.5) * k
            for a, b in spans(polys, vy, even_odd):
                for px in range(max(0, int(a / k)), min(hi, int(b / k) + 1)):
                    vx = (px + 0.5) * k
                    if a <= vx < b:
                        if clip is not None and not any(c0 <= vx < c1 for c0, c1 in clip.get(py, ())):
                            continue
                        blend(py * hi + px, paint_at(paint, vx, vy))

    fill(flatten(poly([(18, 18), (90, 18), (90, 90), (18, 90)])), GLOW)
    fill(flatten(combine(walls)), FROST)
    fill(flatten(combine(roofs)), COPPER)
    fill(flatten(combine(openings)), DARK_GLASS)
    sil = flatten(combine(silhouette))
    clip = {py: spans(sil, (py + 0.5) * k) for py in range(hi)}
    fill(flatten(poly([(18, 18), (90, 18), (90, 90), (18, 90)])), SHEEN, clip=clip)
    # roof edges as thin quads
    for e in roof_top_edges():
        (x0, y0), (x1, y1) = e[0][1], e[1][1]
        fill([[(x0, y0 - 0.27), (x1, y1 - 0.27), (x1, y1 + 0.27), (x0, y0 + 0.27)]], EDGE)

    # downsample
    out = []
    for y in range(size):
        row = []
        for x in range(size):
            acc = [0.0, 0.0, 0.0]
            for sy in range(scale_ss):
                for sx in range(scale_ss):
                    p = buf[(y * scale_ss + sy) * hi + (x * scale_ss + sx)]
                    acc[0] += p[0]
                    acc[1] += p[1]
                    acc[2] += p[2]
            n = scale_ss * scale_ss
            row.append((acc[0] / n, acc[1] / n, acc[2] / n))
        out.append(row)
    return out


def masked(img, shape):
    """Crops to the visible 72/108 of an adaptive icon and applies a launcher mask."""
    size = len(img)
    lo, hi = int(size * 18 / 108), int(size * 90 / 108)
    w = hi - lo
    res = []
    for y in range(w):
        row = []
        for x in range(w):
            u, v = (x + 0.5) / w * 2 - 1, (y + 0.5) / w * 2 - 1
            if shape == "circle":
                inside = 1.0 - min(max((math.hypot(u, v) - 1) * w / 2 + 0.5, 0), 1)
            else:  # squircle-ish rounded square
                d = (abs(u) ** 4 + abs(v) ** 4) ** 0.25
                inside = 1.0 - min(max((d - 1) * w / 2 + 0.5, 0), 1)
            p = img[lo + y][lo + x]
            bg = (1.0, 1.0, 1.0)
            row.append(tuple(bg[i] + (p[i] - bg[i]) * inside for i in range(3)))
        res.append(row)
    return res


def write_png(path, rows):
    h, w = len(rows), len(rows[0])
    raw = bytearray()
    for row in rows:
        raw.append(0)
        for p in row:
            raw += bytes(int(min(max(c, 0), 1) * 255 + 0.5) for c in p)

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


def main(out_dir, res_dir):
    # Everything must sit inside the adaptive icon's 66 dp safe circle.
    worst = 0.0
    for shape in silhouette:
        for pts in flatten(shape):
            for x, y in pts:
                worst = max(worst, math.hypot(x - 54, y - 54))
    print("furthest point from centre: %.1f (safe zone radius 33)" % worst)

    with open(res_dir + "/ic_launcher_foreground.xml", "w", encoding="utf-8", newline="\n") as f:
        f.write(foreground_xml())
    with open(res_dir + "/ic_launcher_monochrome.xml", "w", encoding="utf-8", newline="\n") as f:
        f.write(monochrome_xml())

    big = render(324)
    small = render(108, scale_ss=4)
    circle, square = masked(big, "circle"), masked(big, "square")
    tiny = masked(small, "circle")
    gap = 24
    w = len(circle) * 2 + len(tiny) + gap * 4
    h = len(circle) + gap * 2
    canvas = [[(1.0, 1.0, 1.0) for _ in range(w)] for _ in range(h)]

    def paste(img, ox, oy):
        for y, row in enumerate(img):
            for x, p in enumerate(row):
                canvas[oy + y][ox + x] = p

    paste(circle, gap, gap)
    paste(square, gap * 2 + len(circle), gap)
    paste(tiny, gap * 3 + len(circle) * 2, gap + (len(circle) - len(tiny)) // 2)
    write_png(out_dir + "/icon_preview.png", canvas)
    print("wrote", res_dir, "XML and", out_dir + "/icon_preview.png")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
