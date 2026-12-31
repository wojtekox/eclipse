"""Draws the Eclipse logo: a dark moon in front of a violet-to-orange corona."""
import math
from PIL import Image

def logo(size):
    big = size * 4
    img = Image.new("RGBA", (big, big))
    px = img.load()
    for y in range(big):
        for x in range(big):
            u, v = (x + .5) / big * 2 - 1, (y + .5) / big * 2 - 1
            d = math.hypot(u, v)
            moon = math.hypot(u + .10, v - .08)
            t = min(1, max(0, (u - v + 1.2) / 2.4))
            r, g, b = (int(a + (c - a) * t) for a, c in zip((124, 77, 255), (255, 150, 90)))
            if moon <= .60:
                px[x, y] = (18, 12, 32, 255)
            elif d <= .70:
                hot = max(0, 1 - (moon - .60) / .10)
                px[x, y] = tuple(int(c + (255 - c) * hot * .55) for c in (r, g, b)) + (255,)
            elif d < 1:
                px[x, y] = (r, g, b, int(190 * ((1 - d) / .30) ** 2))
    return img.resize((size, size), Image.LANCZOS)

logo(64).save("src/main/resources/assets/eclipse/textures/logo.png")
logo(128).save("src/main/resources/assets/eclipse/icon.png")
logo(512).save("/home/claude/eclipse-logo.png")
