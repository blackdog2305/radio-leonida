#!/usr/bin/env python3
"""Generate 22 completely original pure-path SVG logos and Android Vector Drawables."""

import json
import math
from pathlib import Path
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen

ROOT = Path(__file__).resolve().parent.parent
FONT_DIR = ROOT / "app" / "src" / "main" / "res" / "font"
SVG_DIR = ROOT / "svg" / "logos"
DOCS_SVG_DIR = ROOT / "docs" / "assets" / "logos"
RES_DIR = ROOT / "app" / "src" / "main" / "res" / "drawable"

FONT_CACHE = {}


def load_font(filename: str) -> TTFont:
    if filename not in FONT_CACHE:
        FONT_CACHE[filename] = TTFont(str(FONT_DIR / filename))
    return FONT_CACHE[filename]


def text_to_path(
    text: str,
    font_file: str,
    size: float,
    cx: float,
    cy: float,
    letter_spacing: float = 0.0,
    shear_x: float = 0.0,
) -> str:
    """Convert text string into a single SVG path centered around (cx, cy)."""
    font = load_font(font_file)
    cmap = font.getBestCmap()
    glyf = font.getGlyphSet()
    hmtx = font["hmtx"].metrics
    upm = font["head"].unitsPerEm
    scale = size / upm

    advances = []
    for ch in text:
        gname = cmap.get(ord(ch)) or cmap.get(ord(" "))
        adv = hmtx[gname][0] * scale
        advances.append((gname, adv))

    total_w = sum(a for _, a in advances) + letter_spacing * max(0, len(advances) - 1)
    # Approximate cap-height vertical center
    y_base = cy + size * 0.34
    x_cursor = cx - total_w / 2.0

    # We render each glyph via transform pen into SVGPathPen
    from fontTools.pens.transformPen import TransformPen

    parts = []
    for gname, adv in advances:
        pen = SVGPathPen(glyf)
        # Matrix (xx, xy, yx, yy, dx, dy): flip Y, apply shear_x around baseline
        tpen = TransformPen(pen, (scale, 0, shear_x * scale, -scale, x_cursor, y_base))
        glyf[gname].draw(tpen)
        d = pen.getCommands()
        if d:
            parts.append(d)
        x_cursor += adv + letter_spacing
    return " ".join(parts)


def poly(points) -> str:
    coords = " L ".join(f"{x:.1f},{y:.1f}" for x, y in points)
    return f"M {coords} Z"


def regular_poly(cx, cy, r, sides, rot_deg=-90.0) -> str:
    pts = []
    for i in range(sides):
        a = math.radians(rot_deg + i * (360.0 / sides))
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return poly(pts)


def star_poly(cx, cy, r_out, r_in, points, rot_deg=-90.0) -> str:
    pts = []
    for i in range(points * 2):
        r = r_out if i % 2 == 0 else r_in
        a = math.radians(rot_deg + i * (180.0 / points))
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return poly(pts)


def rounded_rect_path(x, y, w, h, r) -> str:
    r = min(r, w / 2, h / 2)
    return (
        f"M {x+r:.1f},{y:.1f} L {x+w-r:.1f},{y:.1f} "
        f"Q {x+w:.1f},{y:.1f} {x+w:.1f},{y+r:.1f} "
        f"L {x+w:.1f},{y+h-r:.1f} Q {x+w:.1f},{y+h:.1f} {x+w-r:.1f},{y+h:.1f} "
        f"L {x+r:.1f},{y+h:.1f} Q {x:.1f},{y+h:.1f} {x:.1f},{y+h-r:.1f} "
        f"L {x:.1f},{y+r:.1f} Q {x:.1f},{y:.1f} {x+r:.1f},{y:.1f} Z"
    )


def circle_path(cx, cy, r) -> str:
    return (
        f"M {cx-r:.1f},{cy:.1f} "
        f"A {r:.1f},{r:.1f} 0 1,0 {cx+r:.1f},{cy:.1f} "
        f"A {r:.1f},{r:.1f} 0 1,0 {cx-r:.1f},{cy:.1f} Z"
    )


def p_el(d, fill=None, stroke=None, sw=0.0, op=None):
    return {"d": d, "fill": fill, "stroke": stroke, "sw": sw, "op": op}


def build_logo(sid: str):
    """Return list of path dicts (viewport 0 0 200 200) with completely distinct shapes & typography."""
    F_CHAKRA_B = "chakra_petch_bold.ttf"
    F_CHAKRA_S = "chakra_petch_semibold.ttf"
    F_COND_B = "barlow_condensed_bold.ttf"
    F_COND_S = "barlow_condensed_semibold.ttf"
    F_MONO_B = "ibm_plex_mono_bold.ttf"
    F_MONO_M = "ibm_plex_mono_medium.ttf"
    F_BARLOW_S = "barlow_semibold.ttf"

    els = []

    if sid == "symphony_fm":
        # Arched concert-hall marquee frame + clean brass staff lines
        els += [
            p_el("M 18,162 L 18,78 Q 18,22 100,22 Q 182,22 182,78 L 182,162 Z", fill="#141821", stroke="#D8DEE9", sw=4),
            p_el("M 26,154 L 26,80 Q 26,32 100,32 Q 174,32 174,80 L 174,154 Z", stroke="#B91C1C", sw=2),
            p_el("M 34,126 L 166,126 M 34,133 L 166,133 M 34,140 L 166,140", stroke="#D8DEE9", sw=1.4, op=0.45),
            p_el("M 74,48 L 126,48", stroke="#B91C1C", sw=3),
            p_el(text_to_path("SYMPHONY", F_COND_B, 34, 100, 88, 2.0), fill="#F5F2EA"),
            p_el(text_to_path("88.1 FM", F_MONO_B, 14, 100, 114, 2.5), fill="#E14B4B"),
            p_el("M 88,162 L 100,176 L 112,162 Z", fill="#B91C1C"),
        ]

    elif sid == "leonida_jazz":
        # Brass saxophone-inspired offset chamfered badge with stacked diagonal stripes
        els += [
            p_el(poly([(28, 34), (178, 22), (168, 166), (22, 174)]), fill="#13223A", stroke="#F2B84B", sw=4),
            p_el(poly([(38, 134), (162, 126), (160, 152), (34, 160)]), fill="#F2B84B"),
            p_el(circle_path(52, 62, 18), fill="#3B82F6", stroke="#F5E6C8", sw=2.5),
            p_el(text_to_path("LJ", F_BARLOW_S, 19, 52, 63, 0.2), fill="#F5E6C8"),
            p_el(text_to_path("LEONIDA", F_COND_S, 24, 114, 58, 2.0), fill="#93C5FD"),
            p_el(text_to_path("JAZZ", F_CHAKRA_B, 46, 100, 102, 1.5, shear_x=-0.16), fill="#F5E6C8"),
            p_el(text_to_path("88.7 · FUSION", F_MONO_B, 13, 98, 144, 1.2), fill="#13223A"),
        ]

    elif sid == "worldwide_fm":
        # Elliptical compass/orbit stamp with meridian arcs
        els += [
            p_el(poly([(14, 100), (36, 40), (164, 40), (186, 100), (164, 160), (36, 160)]), fill="#112438", stroke="#60A5FA", sw=3.5),
            p_el(circle_path(100, 100, 56), stroke="#F5E6C8", sw=1.4, op=0.28),
            p_el("M 44,100 L 156,100 M 100,44 L 100,156", stroke="#60A5FA", sw=1.2, op=0.35),
            p_el("M 100,44 Q 68,100 100,156 M 100,44 Q 132,100 100,156", stroke="#60A5FA", sw=1.6, op=0.45),
            p_el("M 26,76 L 174,76 L 174,124 L 26,124 Z", fill="#0B1927", stroke="#F5E6C8", sw=2),
            p_el(text_to_path("WORLD", F_CHAKRA_B, 29, 100, 91, 2.2), fill="#F5E6C8"),
            p_el(text_to_path("WIDE FM", F_MONO_B, 17, 100, 113, 3.0), fill="#60A5FA"),
            p_el(rounded_rect_path(74, 134, 52, 18, 4), fill="#0B1927", stroke="#60A5FA", sw=1.5),
            p_el(text_to_path("89.5", F_MONO_B, 11.5, 100, 143, 1.5), fill="#F5E6C8"),
        ]

    elif sid == "gloriana_blues":
        # Vintage highway shield sign with brass rivets
        els += [
            p_el("M 24,38 L 100,24 L 176,38 L 170,126 Q 158,162 100,180 Q 42,162 30,126 Z", fill="#102231", stroke="#0EA5E9", sw=4),
            p_el("M 34,46 L 100,34 L 166,46 L 161,122 Q 150,152 100,168 Q 50,152 39,122 Z", stroke="#F5E6C8", sw=1.6, op=0.55),
            p_el("M 42,100 L 158,100 M 42,106 L 158,106 M 42,112 L 158,112", stroke="#0EA5E9", sw=1.6, op=0.55),
            p_el(text_to_path("GLORIANA", F_COND_S, 23, 100, 62, 2.2), fill="#7DD3FC"),
            p_el(text_to_path("BLUES", F_CHAKRA_B, 38, 100, 92, 1.4), fill="#F5E6C8"),
            p_el(text_to_path("90.3 FM", F_MONO_B, 14, 100, 136, 1.8), fill="#0EA5E9"),
        ]

    elif sid == "stockyard_fm":
        # Stencil industrial notched plate with crosshair grid ticks
        els += [
            p_el(poly([(28, 42), (172, 42), (186, 56), (186, 144), (172, 158), (28, 158), (14, 144), (14, 56)]), fill="#0D171A", stroke="#38E8C6", sw=3.5),
            p_el("M 26,58 L 54,58 M 146,142 L 174,142", stroke="#D8DEE9", sw=2.5),
            p_el("M 26,142 L 174,142", stroke="#38E8C6", sw=1.2, op=0.35),
            p_el(text_to_path("STOCK", F_CHAKRA_B, 34, 100, 82, 2.5), fill="#38E8C6"),
            p_el(text_to_path("YARD", F_CHAKRA_B, 34, 100, 114, 4.0), fill="#D8DEE9"),
            p_el(rounded_rect_path(64, 132, 72, 20, 3), fill="#38E8C6"),
            p_el(text_to_path("91.9 FM", F_MONO_B, 11.5, 100, 142, 1.0), fill="#0D171A"),
        ]

    elif sid == "back_country":
        # Wooden saddle/ticket notch plaque with compass star
        els += [
            p_el("M 18,62 Q 32,62 32,48 L 168,48 Q 168,62 182,62 L 182,138 Q 168,138 168,152 L 32,152 Q 32,138 18,138 Z", fill="#261810", stroke="#D97736", sw=4),
            p_el(star_poly(100, 48, 13, 5.5, 5), fill="#F5E6C8"),
            p_el(text_to_path("BACK", F_COND_B, 28, 100, 76, 3.0), fill="#F5E6C8"),
            p_el(text_to_path("COUNTRY", F_COND_B, 36, 100, 109, 1.5), fill="#D97736"),
            p_el(text_to_path("92.5 · OUTLAW", F_MONO_M, 11.5, 100, 136, 1.4), fill="#F5E6C8"),
        ]

    elif sid == "vcrr":
        # Aggressive tilted cassette-tab diamond/parallelogram
        els += [
            p_el(poly([(30, 32), (186, 32), (168, 168), (12, 168)]), fill="#171611", stroke="#FACC15", sw=4.5),
            p_el(poly([(38, 44), (170, 44), (166, 70), (34, 70)]), fill="#FACC15"),
            p_el("M 26,142 L 156,142", stroke="#D8DEE9", sw=3),
            p_el("M 28,152 L 122,152", stroke="#FACC15", sw=2.5),
            p_el(text_to_path("93.5 FM", F_MONO_B, 14, 103, 57, 2.0), fill="#171611"),
            p_el(text_to_path("VCRR", F_CHAKRA_B, 52, 99, 110, 2.0, shear_x=-0.18), fill="#D8DEE9"),
        ]

    elif sid == "dirty_south":
        # Heavy octagonal championship stamp with gold bar accents
        els += [
            p_el(regular_poly(100, 100, 82, 8, rot_deg=22.5), fill="#1C180F", stroke="#F2B84B", sw=4.5),
            p_el(regular_poly(100, 100, 72, 8, rot_deg=22.5), stroke="#D97736", sw=2),
            p_el(poly([(68, 46), (132, 46), (124, 58), (76, 58)]), fill="#F2B84B"),
            p_el(text_to_path("DIRTY", F_COND_B, 34, 100, 80, 2.5), fill="#F5E6C8"),
            p_el(text_to_path("SOUTH", F_COND_B, 34, 100, 112, 2.5), fill="#F2B84B"),
            p_el(text_to_path("95.7 CLASSICS", F_MONO_B, 11, 100, 140, 1.0), fill="#D97736"),
        ]

    elif sid == "afrobank_fm":
        # Geometric diamond crest with rhythmic chevron wedges
        els += [
            p_el(poly([(100, 14), (186, 100), (100, 186), (14, 100)]), fill="#101D16", stroke="#22C55E", sw=4),
            p_el(poly([(100, 28), (170, 100), (100, 172), (30, 100)]), stroke="#F2B84B", sw=2),
            p_el(poly([(66, 62), (100, 40), (134, 62), (100, 52)]), fill="#F2B84B"),
            p_el(poly([(66, 138), (100, 160), (134, 138), (100, 148)]), fill="#22C55E"),
            p_el(rounded_rect_path(28, 76, 144, 48, 4), fill="#0A140F", stroke="#F2B84B", sw=2),
            p_el(text_to_path("AFROBANK", F_COND_B, 29, 100, 96, 1.8), fill="#F5E6C8"),
            p_el(text_to_path("96.3 FM", F_MONO_B, 12, 100, 114, 2.2), fill="#22C55E"),
        ]

    elif sid == "v_rock":
        # Inverted heavy metal pick/chevron triangle with crimson cut
        els += [
            p_el(poly([(16, 30), (184, 30), (160, 120), (100, 182), (40, 120)]), fill="#1A0E0E", stroke="#EF4444", sw=4.5),
            p_el(poly([(28, 40), (172, 40), (150, 108), (100, 164), (50, 108)]), stroke="#F2B84B", sw=2),
            p_el(poly([(108, 44), (88, 76), (104, 76), (92, 114), (118, 68), (100, 68)]), fill="#F2B84B", op=0.28),
            p_el(text_to_path("V-ROCK", F_CHAKRA_B, 28, 100, 82, 1.2, shear_x=-0.14), fill="#F5E6C8"),
            p_el(text_to_path("97.3 FM", F_MONO_B, 14, 100, 116, 1.5), fill="#EF4444"),
        ]

    elif sid == "emotion_98_3":
        # Soft capsule ticket with horizontal horizon lines
        els += [
            p_el(rounded_rect_path(14, 46, 172, 108, 42), fill="#241218", stroke="#FF5F6D", sw=4),
            p_el("M 36,120 L 164,120 M 48,128 L 152,128", stroke="#F5E6C8", sw=1.5, op=0.45),
            p_el(poly([(92, 62), (100, 72), (108, 62), (116, 68), (100, 82), (84, 68)]), fill="#FF5F6D"),
            p_el(text_to_path("EMOTION", F_COND_B, 36, 100, 99, 2.2, shear_x=-0.12), fill="#F5E6C8"),
            p_el(text_to_path("98.3 FM", F_MONO_B, 14, 100, 140, 2.0), fill="#FF5F6D"),
        ]

    elif sid == "vice_city_fm":
        # Sliced Miami sunset disk offset with teal diagonal fin
        els += [
            p_el(poly([(106, 20), (176, 86), (154, 170), (24, 152)]), fill="#0E252A", stroke="#00D1D1", sw=3.5),
            p_el(circle_path(96, 88, 52), fill="#FF6B4A"),
            p_el("M 38,88 L 154,88 M 38,98 L 154,98 M 38,110 L 154,110 M 38,124 L 154,124", stroke="#0E252A", sw=5.5),
            p_el(poly([(18, 90), (178, 80), (172, 128), (12, 138)]), fill="#101820", stroke="#F5E6C8", sw=2.5),
            p_el(text_to_path("VICE CITY", F_CHAKRA_B, 24.5, 95, 109, 1.2, shear_x=-0.14), fill="#F5E6C8"),
            p_el(text_to_path("99.1 FM", F_MONO_B, 14, 100, 150, 2.0), fill="#00D1D1"),
        ]

    elif sid == "radio_on_u":
        # Scalloped vinyl / dub sound-system wheel with tricolor rings
        els += [
            p_el(circle_path(100, 100, 82), fill="#12180E", stroke="#16A34A", sw=6),
            p_el(circle_path(100, 100, 72), stroke="#EAB308", sw=4),
            p_el(circle_path(100, 100, 62), stroke="#DC2626", sw=3),
            p_el(text_to_path("RADIO", F_MONO_B, 12, 100, 62, 3.0), fill="#EAB308"),
            p_el(rounded_rect_path(42, 76, 116, 44, 6), fill="#12180E"),
            p_el(text_to_path("ON-U", F_CHAKRA_B, 40, 100, 98, 2.0), fill="#F5E6C8"),
            p_el(text_to_path("99.9 DUB", F_MONO_B, 12, 100, 138, 1.8), fill="#16A34A"),
        ]

    elif sid == "radio_la_ola":
        # Double-wave crest horizontal badge
        els += [
            p_el("M 18,62 Q 60,38 100,62 T 182,58 L 182,144 Q 140,166 100,144 T 18,146 Z", fill="#0E262E", stroke="#06B6D4", sw=4),
            p_el("M 26,114 Q 65,98 100,114 T 174,112", stroke="#FF6B4A", sw=4),
            p_el("M 26,125 Q 65,109 100,125 T 174,123", stroke="#06B6D4", sw=3),
            p_el(text_to_path("LA OLA", F_CHAKRA_B, 36, 100, 84, 2.0, shear_x=-0.16), fill="#F5E6C8"),
            p_el(text_to_path("100.7 SALSA", F_MONO_B, 11.5, 100, 141, 1.4), fill="#FFD166"),
        ]

    elif sid == "flash_fm":
        # Jagged neon-coral bolt banner across skewed trapezoid
        flash_d = text_to_path("FLASH", F_CHAKRA_B, 42, 98, 92, 1.5, shear_x=-0.18)
        els += [
            p_el(poly([(22, 48), (184, 34), (174, 148), (14, 162)]), fill="#1C1113", stroke="#FF4B3E", sw=4),
            p_el(poly([(118, 20), (84, 98), (112, 98), (82, 180), (134, 86), (104, 86)]), fill="#FFD166", stroke="#1C1113", sw=2.5),
            p_el(flash_d, fill="#1C1113", stroke="#1C1113", sw=6.0),
            p_el(flash_d, fill="#F5E6C8"),
            p_el(rounded_rect_path(62, 120, 76, 24, 4), fill="#FF4B3E"),
            p_el(text_to_path("101.5 FM", F_MONO_B, 12.5, 100, 132, 1.2), fill="#FFFFFF"),
        ]

    elif sid == "kaleidoscope_fm":
        # Geometric 6-sided prism with split teal/orange facets
        els += [
            p_el(regular_poly(100, 100, 82, 6, rot_deg=0), fill="#132222", stroke="#2DD4BF", sw=4),
            p_el(poly([(100, 18), (171, 59), (100, 100)]), fill="#2DD4BF", op=0.22),
            p_el(poly([(100, 100), (171, 141), (100, 182)]), fill="#FF8A2B", op=0.28),
            p_el(poly([(29, 59), (100, 100), (29, 141)]), fill="#FFD166", op=0.18),
            p_el(rounded_rect_path(22, 74, 156, 52, 6), fill="#0D1618", stroke="#FF8A2B", sw=2.5),
            p_el(text_to_path("KALEIDO", F_COND_B, 28, 100, 92, 2.2), fill="#F5E6C8"),
            p_el(text_to_path("SCOPE 102.3", F_MONO_B, 12, 100, 114, 1.6), fill="#2DD4BF"),
        ]

    elif sid == "honey_fm":
        # Twin interlocking honeycomb hexagons
        els += [
            p_el(regular_poly(76, 86, 52, 6, rot_deg=30), fill="#2A1D0E", stroke="#F2B84B", sw=3.5),
            p_el(regular_poly(126, 112, 52, 6, rot_deg=30), fill="#331814", stroke="#E05A47", sw=3.5),
            p_el(rounded_rect_path(28, 72, 144, 54, 10), fill="#1C140C", stroke="#F2B84B", sw=2.5),
            p_el(text_to_path("HONEY", F_BARLOW_S, 38, 100, 95, 2.0), fill="#F2B84B"),
            p_el(text_to_path("103.1 · 90s R&B", F_MONO_M, 11, 100, 116, 1.0), fill="#F5E6C8"),
        ]

    elif sid == "the_vault":
        # Bank vault wheel ring with heavy locking bolts
        els += [
            p_el(circle_path(100, 100, 76), fill="#171412", stroke="#F97316", sw=6),
            p_el(circle_path(100, 100, 58), stroke="#38E8C6", sw=2.2, op=0.65),
            p_el("M 100,14 L 100,34 M 100,166 L 100,186 M 14,100 L 34,100 M 166,100 L 186,100", stroke="#F97316", sw=7),
            p_el("M 38,38 L 52,52 M 148,148 L 162,162 M 162,38 L 148,52 M 52,148 L 38,162", stroke="#38E8C6", sw=4),
            p_el(rounded_rect_path(34, 72, 132, 56, 6), fill="#0D0C0B", stroke="#F5E6C8", sw=2),
            p_el(text_to_path("THE VAULT", F_COND_B, 28, 100, 96, 1.8), fill="#F97316"),
            p_el(text_to_path("104.3 HOUSE", F_MONO_B, 11, 100, 116, 1.5), fill="#38E8C6"),
        ]

    elif sid == "sniper_la_perle":
        # Precision crosshair reticle square with Caribbean diagonal slash
        els += [
            p_el(rounded_rect_path(24, 24, 152, 152, 16), fill="#0E1726", stroke="#0EA5E9", sw=3.5),
            p_el(poly([(24, 150), (150, 24), (176, 24), (24, 176)]), fill="#DC2626", op=0.45),
            p_el(circle_path(100, 100, 56), stroke="#F5E6C8", sw=1.8, op=0.65),
            p_el("M 100,16 L 100,48 M 100,152 L 100,184 M 16,100 L 48,100 M 152,100 L 184,100", stroke="#0EA5E9", sw=3.5),
            p_el(rounded_rect_path(32, 74, 136, 52, 4), fill="#09101C", stroke="#DC2626", sw=2),
            p_el(text_to_path("LA PERLE", F_CHAKRA_B, 26, 100, 95, 1.4), fill="#F5E6C8"),
            p_el(text_to_path("105.1 KOMPA", F_MONO_B, 11, 100, 115, 1.2), fill="#0EA5E9"),
        ]

    elif sid == "cocoteo_fm":
        # Tropical starburst cassette stamp
        els += [
            p_el(star_poly(100, 100, 86, 68, 12), fill="#26140D", stroke="#FF8A2B", sw=3.5),
            p_el(circle_path(100, 100, 58), fill="#132220", stroke="#2DD4BF", sw=3),
            p_el(text_to_path("COCO", F_CHAKRA_B, 31, 100, 82, 2.0, shear_x=-0.12), fill="#FF8A2B"),
            p_el(text_to_path("TEO", F_CHAKRA_B, 33, 100, 112, 3.0, shear_x=-0.12), fill="#F5E6C8"),
            p_el(text_to_path("105.9 FM", F_MONO_B, 11.5, 100, 138, 1.4), fill="#2DD4BF"),
        ]

    elif sid == "the_chamber":
        # Sharp sawtooth octagon gear emblem
        els += [
            p_el(star_poly(100, 100, 86, 62, 10, rot_deg=18), fill="#1A0A0B", stroke="#DC2626", sw=3.5),
            p_el(regular_poly(100, 100, 52, 8, rot_deg=22.5), fill="#0D0607", stroke="#9CA3AF", sw=2),
            p_el(rounded_rect_path(22, 72, 156, 56, 3), fill="#120708", stroke="#DC2626", sw=2.5),
            p_el(text_to_path("CHAMBER", F_COND_B, 32, 100, 96, 1.8), fill="#F5E6C8"),
            p_el(text_to_path("106.6 METAL", F_MONO_B, 11.5, 100, 116, 1.4), fill="#DC2626"),
        ]

    elif sid == "circoloco":
        # Architectural brutalist double-bar slab with twin open rings
        els += [
            p_el(rounded_rect_path(14, 48, 172, 104, 8), fill="#171012", stroke="#FF4B3E", sw=4),
            p_el("M 14,66 L 186,66 M 14,134 L 186,134", stroke="#FF4B3E", sw=4),
            p_el(circle_path(36, 100, 11), stroke="#EAE4D7", sw=3.2),
            p_el(circle_path(164, 100, 11), stroke="#FF4B3E", sw=3.2),
            p_el(text_to_path("CIRCO", F_CHAKRA_B, 25, 100, 90, 2.0), fill="#EAE4D7"),
            p_el(text_to_path("LOCO", F_CHAKRA_B, 25, 100, 115, 3.2), fill="#FF4B3E"),
            p_el(text_to_path("107.7 RECORDS", F_MONO_B, 10.5, 100, 57, 1.5), fill="#EAE4D7"),
            p_el(text_to_path("HOUSE CLUB", F_MONO_B, 10.5, 100, 144, 1.8), fill="#EAE4D7"),
        ]

    return els


def render_svg(els) -> str:
    lines = ['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200" width="200" height="200">']
    for e in els:
        attrs = [f'd="{e["d"]}"']
        attrs.append(f'fill="{e["fill"]}"' if e["fill"] else 'fill="none"')
        if e["stroke"]:
            attrs.append(f'stroke="{e["stroke"]}"')
            attrs.append(f'stroke-width="{e["sw"]}"')
            attrs.append('stroke-linejoin="round"')
            attrs.append('stroke-linecap="round"')
        if e["op"] is not None:
            attrs.append(f'opacity="{e["op"]}"')
        lines.append(f'  <path {" ".join(attrs)} />')
    lines.append("</svg>")
    return "\n".join(lines) + "\n"


def render_android_vector(els) -> str:
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="180dp"',
        '    android:height="180dp"',
        '    android:viewportWidth="200"',
        '    android:viewportHeight="200">',
    ]
    for e in els:
        attrs = [f'android:pathData="{e["d"]}"']
        if e["fill"]:
            attrs.append(f'android:fillColor="{e["fill"]}"')
        if e["stroke"]:
            attrs.append(f'android:strokeColor="{e["stroke"]}"')
            attrs.append(f'android:strokeWidth="{e["sw"]}"')
            attrs.append('android:strokeLineJoin="round"')
            attrs.append('android:strokeLineCap="round"')
        if e["op"] is not None:
            if e["fill"]:
                attrs.append(f'android:fillAlpha="{e["op"]}"')
            if e["stroke"]:
                attrs.append(f'android:strokeAlpha="{e["op"]}"')
        lines.append(f'    <path\n        ' + "\n        ".join(attrs) + " />")
    lines.append("</vector>\n")
    return "\n".join(lines)


def main():
    SVG_DIR.mkdir(parents=True, exist_ok=True)
    DOCS_SVG_DIR.mkdir(parents=True, exist_ok=True)
    RES_DIR.mkdir(parents=True, exist_ok=True)

    with open(ROOT / "app" / "src" / "main" / "assets" / "stations.json", encoding="utf-8") as f:
        stations = json.load(f)["stations"]

    for st in stations:
        sid = st["id"]
        els = build_logo(sid)
        svg_txt = render_svg(els)
        xml_txt = render_android_vector(els)
        (SVG_DIR / f"{sid}.svg").write_text(svg_txt, encoding="utf-8")
        (DOCS_SVG_DIR / f"{sid}.svg").write_text(svg_txt, encoding="utf-8")
        (RES_DIR / f"logo_{sid}.xml").write_text(xml_txt, encoding="utf-8")

    print(f"Generated {len(stations)} original pure-path SVGs + Android Vector Drawables.")


if __name__ == "__main__":
    main()
