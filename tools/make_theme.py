"""Draws the Eclipse theme: smooth, high resolution replacements for vanilla GUI sprites."""
import json, math, os
from PIL import Image, ImageDraw

K = 4    # texture pixels per GUI pixel
SS = 4   # supersampling for smooth edges
ROOT = "src/main/resources/resourcepacks/theme/"
OUT = ROOT + "assets/minecraft/textures/gui/sprites/"
# Neutral on purpose: Theme.java multiplies these by the accent colour.
VIOLET, VIOLET_L, DARK = (235, 235, 245), (255, 255, 255), (26, 26, 32)

def canvas(w, h):
    img = Image.new("RGBA", (w * K * SS, h * K * SS))
    return img, ImageDraw.Draw(img)

def box(d, x0, y0, x1, y1, r, fill, outline=None, width=0):
    s = K * SS
    d.rounded_rectangle([x0 * s, y0 * s, x1 * s - 1, y1 * s - 1], r * s, fill, outline, int(width * s))

def save(img, name, nine=None):
    path = OUT + name + ".png"
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.resize((img.width // SS, img.height // SS), Image.LANCZOS).save(path)
    if nine:
        w, h, border = nine
        with open(path + ".mcmeta", "w") as f:
            json.dump({"gui": {"scaling": {"type": "nine_slice", "width": w, "height": h,
                                           "border": border, "stretch_inner": True}}}, f)

def panel(name, w, h, fill, outline, radius=5, border=6):
    img, d = canvas(w, h)
    box(d, 0, 0, w, h, radius, fill, outline, 0.75)
    save(img, name, (w, h, border))

# buttons, sliders, text fields
panel("widget/button", 200, 20, DARK + (225,), (105, 105, 125, 255))
panel("widget/button_highlighted", 200, 20, (95, 95, 112, 240), VIOLET + (255,))
panel("widget/button_disabled", 200, 20, (28, 28, 32, 160), (55, 55, 62, 255))
panel("widget/slider", 200, 20, DARK + (225,), (105, 105, 125, 255))
panel("widget/slider_highlighted", 200, 20, DARK + (240,), VIOLET + (255,))
panel("widget/slider_handle", 8, 20, VIOLET + (255,), VIOLET + (255,), 3, 3)
panel("widget/slider_handle_highlighted", 8, 20, VIOLET_L + (255,), (255, 255, 255, 255), 3, 3)
panel("widget/text_field", 200, 20, (12, 12, 14, 235), (105, 105, 125, 255))
panel("widget/text_field_highlighted", 200, 20, (12, 12, 14, 245), VIOLET + (255,))

# hotbar
img, d = canvas(182, 22)
box(d, 0, 0, 182, 22, 6, DARK + (185,), (120, 120, 140, 220), 0.75)
slots, sd = canvas(182, 22)
for i in range(9):
    box(sd, 2 + i * 20, 2, 20 + i * 20, 20, 3.5, (255, 255, 255, 18))
img = Image.alpha_composite(img, slots)
save(img, "hud/hotbar")
img, d = canvas(24, 23)
box(d, 0.5, 0.5, 23.5, 22.5, 6, VIOLET + (50,), VIOLET + (255,), 1.25)
save(img, "hud/hotbar_selection")
for name, x in (("hud/hotbar_offhand_left", 0), ("hud/hotbar_offhand_right", 7)):
    img, d = canvas(29, 24)
    box(d, x, 1, x + 22, 23, 6, DARK + (185,), (120, 120, 140, 220), 0.75)
    save(img, name)

# experience bar
for name, color in (("background", DARK + (210,)), ("progress", VIOLET + (255,))):
    img, d = canvas(182, 5)
    box(d, 0, 0.5, 182, 4.5, 2, color)
    save(img, "hud/experience_bar_" + name)

def icon(points, fill, half=None):
    """9x9 icon from a polygon or a list of shapes; half keeps only one side."""
    s = K * SS
    mask = Image.new("L", (9 * s, 9 * s))
    d = ImageDraw.Draw(mask)
    for kind, data in points:
        if kind == "poly":
            d.polygon([(x * s, y * s) for x, y in data], fill=255)
        else:
            d.ellipse([v * s for v in data], fill=255)
    if half == "left":
        d.rectangle([4.5 * s, 0, 9 * s, 9 * s], fill=0)
    if half == "right":
        d.rectangle([0, 0, 4.5 * s, 9 * s], fill=0)
    img = Image.new("RGBA", mask.size, fill[:3] + (0,))
    img.putalpha(mask.point(lambda v: v * fill[3] // 255))
    return img

HEART = [("oval", (0.6, 1.0, 5.0, 5.4)), ("oval", (4.0, 1.0, 8.4, 5.4)),
         ("poly", [(0.85, 4.1), (8.15, 4.1), (4.5, 8.4)])]
FOOD = [("oval", (2.6, 0.6, 8.4, 6.4)), ("poly", [(3.0, 4.2), (4.8, 6.0), (2.8, 8.0), (1.0, 6.2)]),
        ("oval", (0.4, 5.8, 2.8, 8.2))]
ARMOR = [("poly", [(1, 1), (3.2, 0.6), (4.5, 1.6), (5.8, 0.6), (8, 1), (8, 5), (4.5, 8.5), (1, 5)])]
EMPTY = (30, 25, 45, 210)

for suffix, color in (("", EMPTY), ("_blinking", (255, 255, 255, 230))):
    save(icon(HEART, color), "hud/heart/container" + suffix)
    save(icon(HEART, color), "hud/heart/container_hardcore" + suffix)
for prefix in ("", "hardcore_"):
    for suffix, color in (("", (255, 77, 109, 255)), ("_blinking", (255, 175, 190, 255))):
        save(icon(HEART, color), "hud/heart/" + prefix + "full" + suffix)
        save(icon(HEART, color, "left"), "hud/heart/" + prefix + "half" + suffix)
for name, shape, color, side in (("food", FOOD, (255, 170, 80, 255), "right"), ("armor", ARMOR, (150, 180, 255, 255), "left")):
    empty, half, full = icon(shape, EMPTY), icon(shape, color, side), icon(shape, color)
    save(empty, f"hud/{name}_empty")
    save(Image.alpha_composite(empty, half), f"hud/{name}_half")
    save(full, f"hud/{name}_full")

with open(ROOT + "pack.mcmeta", "w") as f:
    json.dump({"pack": {"description": "Nowoczesny wygląd Eclipse", "min_format": 75, "max_format": 75}}, f, ensure_ascii=False)
fontdir = ROOT + "assets/minecraft/font/"
os.makedirs(fontdir, exist_ok=True)
with open(fontdir + "default.json", "w") as f:
    json.dump({"providers": [{"type": "ttf", "file": "eclipse:poppins.ttf", "size": 8.5,
                              "oversample": 4.0, "shift": [0, 0.5]}]}, f)

# tooltips
panel("tooltip/background", 100, 100, (26, 26, 32, 240), (26, 26, 32, 240), 5, 12)
panel("tooltip/frame", 100, 100, (0, 0, 0, 0), VIOLET + (255,), 5, 12)

# container screens: light panels, so that the dark vanilla labels stay readable
TEXTURES = ROOT + "assets/minecraft/textures/gui/container/"
PANEL, EDGE, SLOT, SLOT_EDGE = (38, 38, 47, 252), (230, 230, 240, 255), (82, 82, 98, 255), (125, 125, 148, 255)

def screen():
    img = Image.new("RGBA", (256 * K * SS, 256 * K * SS))
    return img, ImageDraw.Draw(img)

def frame(d, x, y, w, h):
    box(d, x, y, x + w, y + h, 6, PANEL, EDGE, 1)

def slot(d, x, y, size=18):
    box(d, x + 0.5, y + 0.5, x + size - 0.5, y + size - 0.5, 3, SLOT, SLOT_EDGE, 0.5)

def grid(d, x, y, columns, rows):
    for r in range(rows):
        for c in range(columns):
            slot(d, x + c * 18, y + r * 18)

def arrow(d, x, y):
    s = K * SS
    d.polygon([(px * s, py * s) for px, py in ((x, y + 5), (x + 13, y + 5), (x + 13, y + 1), (x + 21, y + 8),
                                               (x + 13, y + 15), (x + 13, y + 11), (x, y + 11))], fill=SLOT_EDGE)

def store(img, name):
    os.makedirs(TEXTURES, exist_ok=True)
    img.resize((256 * K, 256 * K), Image.LANCZOS).save(TEXTURES + name + ".png")

img, d = screen()
frame(d, 0, 0, 176, 166)
grid(d, 7, 7, 1, 4)
box(d, 26, 8, 75, 78, 5, (18, 18, 22, 255))
slot(d, 76, 61)
grid(d, 97, 17, 2, 2)
slot(d, 153, 27)
arrow(d, 133, 28)
grid(d, 7, 83, 9, 3)
grid(d, 7, 141, 9, 1)
store(img, "inventory")

# chests are drawn from two pieces: rows at the top of the file, player inventory from y = 126
img, d = screen()
box(d, 0, 0, 176, 131, 6, PANEL, EDGE, 1)
grid(d, 7, 17, 9, 6)
d.rectangle([0, 125 * K * SS, 176 * K * SS, 126 * K * SS - 1], fill=(0, 0, 0, 0))
lower, ld = screen()
box(ld, 0, 120, 176, 222, 6, PANEL, EDGE, 1)
grid(ld, 7, 139, 9, 3)
grid(ld, 7, 197, 9, 1)
img.paste(lower.crop((0, 126 * K * SS, 256 * K * SS, 222 * K * SS)), (0, 126 * K * SS))
store(img, "generic_54")

img, d = screen()
frame(d, 0, 0, 176, 166)
grid(d, 29, 16, 3, 3)
slot(d, 119, 30, 26)
arrow(d, 89, 35)
grid(d, 7, 83, 9, 3)
grid(d, 7, 141, 9, 1)
store(img, "crafting_table")

for name in ("furnace", "blast_furnace", "smoker"):
    img, d = screen()
    frame(d, 0, 0, 176, 166)
    slot(d, 55, 16)
    slot(d, 55, 52)
    slot(d, 111, 30, 26)
    arrow(d, 80, 35)
    grid(d, 7, 83, 9, 3)
    grid(d, 7, 141, 9, 1)
    store(img, name)

for name, slots_at, inventory_y, height in (("shulker_box", [(7, 17, 9, 3)], 83, 166), ("dispenser", [(61, 16, 3, 3)], 83, 166),
                                            ("hopper", [(43, 19, 5, 1)], 50, 133),
                                            ("anvil", [(26, 46, 1, 1), (75, 46, 1, 1), (133, 46, 1, 1)], 83, 166)):
    img, d = screen()
    frame(d, 0, 0, 176, height)
    for x, y, columns, rows in slots_at:
        grid(d, x, y, columns, rows)
    grid(d, 7, inventory_y, 9, 3)
    grid(d, 7, inventory_y + 58, 9, 1)
    store(img, name)

# creative inventory
os.makedirs(TEXTURES + "creative_inventory/", exist_ok=True)
for name in ("tab_items", "tab_item_search", "tab_inventory"):
    img, d = screen()
    frame(d, 0, 0, 195, 136)
    if name == "tab_inventory":
        for x, y in ((53, 5), (53, 32), (107, 5), (107, 32), (34, 19)):
            slot(d, x, y)
        box(d, 73, 6, 105, 49, 5, (18, 18, 22, 255))
        grid(d, 8, 53, 9, 3)
        slot(d, 172, 111)
    else:
        grid(d, 8, 17, 9, 5)
        box(d, 174, 17, 188, 130, 5, SLOT)
    if name == "tab_item_search":
        box(d, 80, 4, 170, 16, 3, (18, 18, 22, 255), SLOT_EDGE, 0.5)
    grid(d, 8, 111, 9, 1)
    store(img, "creative_inventory/" + name)

for row in ("top", "bottom"):
    for i in range(1, 8):
        for state, fill, outline in (("selected", PANEL, EDGE), ("unselected", (24, 24, 30, 235), (90, 90, 108, 255))):
            img, d = canvas(26, 32)
            box(d, 0.5, 1, 25.5, 31, 6, fill, outline, 1)
            save(img, f"container/creative_inventory/tab_{row}_{state}_{i}")
for name, fill in (("scroller", VIOLET + (255,)), ("scroller_disabled", (90, 90, 105, 255))):
    img, d = canvas(12, 15)
    box(d, 1, 0.5, 11, 14.5, 4, fill)
    save(img, "container/creative_inventory/" + name)

os.makedirs(ROOT + "assets/eclipse", exist_ok=True)
open(ROOT + "assets/eclipse/theme.marker", "w").write("eclipse")
