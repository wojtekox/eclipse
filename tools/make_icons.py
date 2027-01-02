"""Draws the module icons (white, tinted in game) into one atlas, in the order of Module.java."""
import math, re
from PIL import Image, ImageDraw

S = 4 * 64 / 24          # icons are designed on a 24x24 grid
W = (255, 255, 255, 255)
CLEAR = (0, 0, 0, 0)

def P(*pts): return [(x * S, y * S) for x, y in pts]
def line(d, *pts, w=2.0):
    d.line(P(*pts), fill=W, width=int(w * S), joint="curve")
    for x, y in (pts[0], pts[-1]):
        dot(d, x, y, w / 2)
def dot(d, x, y, r, fill=W): d.ellipse([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], fill=fill)
def ring(d, x, y, r, w=2.0): d.ellipse([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], outline=W, width=int(w * S))
def rect(d, x0, y0, x1, y1, r=2, w=2.0, fill=None):
    d.rounded_rectangle([x0 * S, y0 * S, x1 * S, y1 * S], r * S, fill, None if fill else W, int(w * S))
def poly(d, *pts): d.polygon(P(*pts), fill=W)
def arc(d, x, y, r, a, b, w=2.0): d.arc([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], a, b, fill=W, width=int(w * S))
def heart(d): dot(d, 8.5, 9, 4.5); dot(d, 15.5, 9, 4.5); poly(d, (4.4, 10.8), (19.6, 10.8), (12, 20))
def eye(d): arc(d, 12, 19, 11, 230, 310); arc(d, 12, 5, 11, 50, 130); dot(d, 12, 12, 3)
def magnifier(d): ring(d, 10, 10, 6.5); line(d, (15, 15), (21, 21), w=2.6)
def sun(d, r=4):
    dot(d, 12, 12, r)
    for i in range(8):
        a = i * math.pi / 4
        line(d, (12 + math.cos(a) * (r + 2.5), 12 + math.sin(a) * (r + 2.5)), (12 + math.cos(a) * 10, 12 + math.sin(a) * 10), w=1.8)
def clock(d): ring(d, 12, 12, 9); line(d, (12, 7), (12, 12), (16, 14))
def shield(d): line(d, (12, 3), (20, 6), (19, 14), (12, 21), (5, 14), (4, 6), (12, 3))

ICONS = {
    "WATERMARK": lambda d: (ring(d, 12, 12, 9), dot(d, 10, 13, 6)),
    "FPS": lambda d: (rect(d, 3, 4, 21, 17), line(d, (7, 13), (10, 10), (13, 12), (17, 8)), line(d, (8, 21), (16, 21))),
    "COORDS": lambda d: (ring(d, 12, 12, 9), poly(d, (16, 8), (13.5, 13.5), (10.5, 10.5)), poly(d, (8, 16), (10.5, 10.5), (13.5, 13.5))),
    "PING": lambda d: [rect(d, 4 + i * 6, 16 - i * 5, 8 + i * 6, 21, 1, fill=W) for i in range(3)],
    "CLOCK": clock,
    "ARMOR": lambda d: poly(d, (4, 5), (9, 3), (12, 6), (15, 3), (20, 5), (21, 11), (17, 11), (17, 21), (7, 21), (7, 11), (3, 11)),
    "KEYSTROKES": lambda d: (rect(d, 8.5, 3, 15.5, 10), rect(d, 1, 13, 8, 20), rect(d, 8.5, 13, 15.5, 20), rect(d, 16, 13, 23, 20)),
    "CPS": lambda d: (rect(d, 6, 3, 18, 21, 6), line(d, (12, 3), (12, 10)), line(d, (6, 10), (18, 10))),
    "SPEED": lambda d: (arc(d, 12, 14, 9, 160, 380), line(d, (12, 14), (17, 9)), dot(d, 12, 14, 2)),
    "BIOME": lambda d: (poly(d, (12, 2), (18, 11), (6, 11)), poly(d, (12, 7), (20, 17), (4, 17)), line(d, (12, 17), (12, 22), w=2.6)),
    "NETHER": lambda d: (rect(d, 5, 3, 19, 21, 1, 3), arc(d, 12, 12, 4, 0, 300, 1.6)),
    "DAY": sun,
    "LIGHT": lambda d: (ring(d, 12, 10, 6.5), line(d, (9.5, 19), (14.5, 19)), line(d, (10.5, 22), (13.5, 22))),
    "EFFECTS": lambda d: (line(d, (9, 3), (15, 3)), line(d, (10, 3), (10, 9), (4, 19), (6, 21), (18, 21), (20, 19), (14, 9), (14, 3)), poly(d, (7.5, 16), (16.5, 16), (18, 19.5), (6, 19.5))),
    "ITEM": lambda d: (line(d, (5, 20), (15, 10), w=2.6), arc(d, 10, 14, 10, 262, 365, 2.6)),
    "TOTEMS": lambda d: (dot(d, 12, 6, 4), poly(d, (3, 11), (21, 11), (16, 15), (15, 22), (9, 22), (8, 15))),
    "ARROWS": lambda d: (line(d, (4, 20), (18, 6)), poly(d, (21, 3), (19.5, 11), (13, 4.5)), line(d, (4, 15), (6, 18), (9, 20))),
    "SERVER": lambda d: (rect(d, 3, 4, 21, 11), rect(d, 3, 13, 21, 20), dot(d, 7, 7.5, 1.4), dot(d, 7, 16.5, 1.4)),
    "SESSION": lambda d: (line(d, (6, 3), (18, 3)), line(d, (6, 21), (18, 21)), line(d, (7, 3), (17, 21)), line(d, (17, 3), (7, 21))),
    "MEMORY": lambda d: (rect(d, 6, 6, 18, 18), rect(d, 10, 10, 14, 14, 1, fill=W), [line(d, (p, 2), (p, 5)) or line(d, (p, 19), (p, 22)) or line(d, (2, p), (5, p)) or line(d, (19, p), (22, p)) for p in (9, 15)]),
    "REACH": lambda d: (line(d, (3, 12), (21, 12)), line(d, (7, 8), (3, 12), (7, 16)), line(d, (17, 8), (21, 12), (17, 16))),
    "COMBO": lambda d: poly(d, (14, 1), (4, 14), (11, 14), (9, 23), (20, 9), (13, 9)),
    "SPOTIFY": lambda d: (dot(d, 7, 18, 3.5), dot(d, 17, 16, 3.5), line(d, (9.8, 18), (9.8, 6)), line(d, (19.8, 16), (19.8, 4)), line(d, (9.8, 6), (19.8, 4), w=3.2)),
    "ZOOM": lambda d: (magnifier(d), line(d, (7, 10), (13, 10)), line(d, (10, 7), (10, 13))),
    "SMOOTH_ZOOM": lambda d: (magnifier(d), arc(d, 10, 10, 3, 180, 300, 1.6)),
    "FULLBRIGHT": lambda d: sun(d, 5.5),
    "CROSSHAIR": lambda d: (ring(d, 12, 12, 6), line(d, (12, 2), (12, 8)), line(d, (12, 16), (12, 22)), line(d, (2, 12), (8, 12)), line(d, (16, 12), (22, 12))),
    "NO_HURTCAM": shield,
    "STATIC_FOV": lambda d: (line(d, (3, 8), (3, 4), (8, 4)), line(d, (16, 4), (21, 4), (21, 8)), line(d, (21, 16), (21, 20), (16, 20)), line(d, (8, 20), (3, 20), (3, 16)), eye(d)),
    "NO_BOBBING": lambda d: (line(d, (3, 8), (7, 5), (12, 8), (17, 5), (21, 8)), line(d, (3, 16), (21, 16), w=2.6)),
    "NICK_LOGO": lambda d: (line(d, (3, 5), (12, 4), (21, 13), (13, 21), (4, 12), (3, 5)), dot(d, 8, 9, 2)),
    "HITBOXES": lambda d: (rect(d, 3, 8, 16, 21, 1), rect(d, 8, 3, 21, 16, 1), line(d, (3, 8), (8, 3)), line(d, (16, 21), (21, 16)), line(d, (16, 8), (21, 3))),
    "MENU": lambda d: [rect(d, x, y, x + 7.5, y + 7.5, 2, fill=W) for x in (3, 13.5) for y in (3, 13.5)],
    "CUSTOM_SKY": lambda d: (poly(d, (10, 3), (12, 10), (19, 12), (12, 14), (10, 21), (8, 14), (1, 12), (8, 10)), dot(d, 19, 5, 2.2), dot(d, 19, 19, 1.5)),
    "SPRINT": lambda d: (line(d, (4, 5), (11, 12), (4, 19), w=2.8), line(d, (13, 5), (20, 12), (13, 19), w=2.8)),
    "DEATH_COORDS": lambda d: (dot(d, 12, 10, 8.5), rect(d, 7.5, 14, 16.5, 21, 2, fill=W), dot(d, 8.8, 10.5, 2.4, CLEAR), dot(d, 15.2, 10.5, 2.4, CLEAR)),
    "DURABILITY_WARNING": lambda d: (line(d, (12, 3), (22, 20), (2, 20), (12, 3)), line(d, (12, 9), (12, 14)), dot(d, 12, 17, 1.3)),
    "COMPASS": lambda d: (ring(d, 12, 13, 8), poly(d, (12, 7), (15, 15), (12, 13), (9, 15)), line(d, (10, 2), (14, 2))),
    "ANGLE": lambda d: (line(d, (4, 20), (20, 20)), line(d, (4, 20), (15, 5)), arc(d, 4, 20, 9, 305, 360)),
    "BLOCK": lambda d: (line(d, (12, 3), (20, 7), (20, 17), (12, 21), (4, 17), (4, 7), (12, 3)), line(d, (4, 7), (12, 11), (20, 7)), line(d, (12, 11), (12, 21))),
    "HEALTH": heart,
    "FOOD": lambda d: (dot(d, 10, 10, 7), line(d, (13, 13), (19, 19), w=3.4), dot(d, 20, 18, 2), dot(d, 18, 20, 2)),
    "XP": lambda d: (ring(d, 12, 12, 9), poly(d, (12, 6), (16, 12), (12, 18), (8, 12))),
    "ELYTRA": lambda d: (poly(d, (11, 4), (3, 8), (2, 20), (7, 15), (11, 17)), poly(d, (13, 4), (21, 8), (22, 20), (17, 15), (13, 17))),
    "HELD_COUNT": lambda d: (rect(d, 3, 9, 15, 21), line(d, (8, 5), (19, 5), (19, 16))),
    "PEARLS": lambda d: (ring(d, 12, 12, 9), dot(d, 12, 12, 4)),
    "APPLES": lambda d: (dot(d, 9, 14, 6), dot(d, 15, 14, 6), line(d, (12, 8), (14, 3))),
    "DATE": lambda d: (rect(d, 3, 5, 21, 21), line(d, (3, 10), (21, 10)), line(d, (8, 2), (8, 6)), line(d, (16, 2), (16, 6)), dot(d, 12, 15.5, 2)),
    "STOPWATCH": lambda d: (ring(d, 12, 14, 8), line(d, (12, 14), (12, 10)), line(d, (9, 2), (15, 2)), line(d, (12, 2), (12, 6))),
    "CHUNK": lambda d: [line(d, (p, 3), (p, 21), w=1.6) or line(d, (3, p), (21, p), w=1.6) for p in (3, 9, 15, 21)],
    "DEATHS": lambda d: (line(d, (7, 21), (7, 9)), arc(d, 12, 9, 5, 180, 360), line(d, (17, 9), (17, 21)), line(d, (4, 21), (20, 21)), line(d, (12, 8), (12, 15)), line(d, (10, 10), (14, 10))),
    "ENTITIES": lambda d: (dot(d, 8, 8, 4), dot(d, 17, 10, 3), rect(d, 3, 13, 13, 21, 4, fill=W), rect(d, 14, 14, 21, 21, 3, fill=W)),
    "WEATHER": lambda d: (dot(d, 8, 11, 4), dot(d, 14, 9, 5), rect(d, 4, 10, 20, 15, 2, fill=W), line(d, (8, 18), (7, 21)), line(d, (13, 18), (12, 21)), line(d, (18, 18), (17, 21))),
    "MOON": lambda d: (dot(d, 12, 12, 9), dot(d, 16, 9, 8, CLEAR)),
    "LOW_FIRE": lambda d: (poly(d, (12, 3), (18, 12), (17, 17), (12, 19), (7, 17), (6, 12), (9, 9), (10, 12)), line(d, (4, 22), (20, 22))),
    "CLEAR_WEATHER": lambda d: (sun(d, 3.5), line(d, (3, 21), (21, 3), w=2.4)),
    "HIDE_SCOREBOARD": lambda d: (rect(d, 10, 4, 21, 20), line(d, (13, 9), (18, 9)), line(d, (13, 14), (18, 14)), line(d, (3, 21), (21, 3), w=2.4)),
    "HIDE_BOSSBAR": lambda d: (rect(d, 2, 5, 22, 10), line(d, (4, 21), (20, 13), w=2.4)),
    "HIDE_EFFECTS": lambda d: (eye(d), line(d, (4, 20), (20, 4), w=2.4)),
    "HIT_MARKER": lambda d: [line(d, a, b, w=2.4) for a, b in (((4, 4), (9, 9)), ((20, 4), (15, 9)), ((4, 20), (9, 15)), ((20, 20), (15, 15)))],
    "SCREEN_ANIMATION": lambda d: (rect(d, 7, 7, 17, 17), line(d, (3, 8), (3, 3), (8, 3)), line(d, (16, 21), (21, 21), (21, 16))),
    "HUD_ANIMATION": lambda d: (rect(d, 10, 6, 22, 18), line(d, (2, 8), (7, 8)), line(d, (2, 12), (6, 12)), line(d, (2, 16), (7, 16))),
    "HEALTH_WARNING": lambda d: (heart(d), line(d, (12, 8), (12, 13), w=2.4) , dot(d, 12, 16.5, 1.4, CLEAR)),
    "HUNGER_WARNING": lambda d: (line(d, (7, 3), (7, 21)), line(d, (4, 3), (4, 9), (10, 9), (10, 3)), line(d, (17, 3), (17, 21)), arc(d, 17, 9, 3.5, 90, 270)),
    "FULL_INVENTORY": lambda d: (rect(d, 3, 7, 21, 21), arc(d, 12, 7, 4, 180, 360), dot(d, 12, 14, 3)),
    "INVENTORY_BUTTON": lambda d: (rect(d, 3, 3, 21, 21, 3), ring(d, 12, 12, 5), dot(d, 13, 13, 3.4)),
    "CAPE": lambda d: (poly(d, (8, 3), (16, 3), (20, 21), (12, 18), (4, 21)),),
    "PARTICLES": lambda d: (dot(d, 6, 7, 2.5), dot(d, 16, 5, 1.6), dot(d, 13, 12, 3.2), dot(d, 5, 18, 1.8), dot(d, 19, 17, 2.6)),
    "SWORD_SKIN": lambda d: (line(d, (9, 15), (20, 4), w=3.4), line(d, (5, 13), (11, 19), w=2.4), line(d, (8, 16), (4, 20), w=2.4)),
    "ITEM_POSITION": lambda d: (line(d, (12, 3), (12, 21)), line(d, (3, 12), (21, 12)), line(d, (9, 6), (12, 3), (15, 6)), line(d, (9, 18), (12, 21), (15, 18)), line(d, (6, 9), (3, 12), (6, 15)), line(d, (18, 9), (21, 12), (18, 15))),
    "BREAK_REMINDER": lambda d: (rect(d, 4, 10, 16, 20, 3), arc(d, 16, 14, 3.5, 270, 450), line(d, (8, 3), (8, 6)), line(d, (12, 3), (12, 6))),
}

names = re.findall(r"^\t([A-Z_]+)\(Category\.", open("src/main/java/dev/eclipse/Module.java").read(), re.M)
atlas = Image.new("RGBA", (512, 1024), (255, 255, 255, 0))
for i, name in enumerate(names):
    big = Image.new("RGBA", (256, 256), (255, 255, 255, 0))
    ICONS[name](ImageDraw.Draw(big))
    atlas.paste(big.resize((64, 64), Image.LANCZOS), (i % 8 * 64, i // 8 * 64))

circle = Image.new("L", (512, 512), 0)
ImageDraw.Draw(circle).ellipse([0, 0, 511, 511], fill=255)
white = Image.new("RGBA", (64, 64), (255, 255, 255, 255))
white.putalpha(circle.resize((64, 64), Image.LANCZOS))

out = "src/main/resources/assets/eclipse/textures/"
for name, img in (("icons", atlas), ("circle", white)):
    img.save(out + name + ".png")
    with open(out + name + ".png.mcmeta", "w") as f:
        f.write('{"texture": {"blur": true, "clamp": true}}')
atlas.save("/tmp/icons_preview.png")
