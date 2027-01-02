"""Draws the capes, sword skins and particle sprites, all our own artwork."""
import json, math, os, random
from PIL import Image, ImageDraw, ImageFilter
A = 'src/main/resources/assets/eclipse/'
for d in ('textures/cape', 'textures/item', 'textures/particle', 'items', 'models/item'):
    os.makedirs(A + d, exist_ok=True)

def grad(w,h,stops):
    img=Image.new('RGBA',(w,h))
    d=ImageDraw.Draw(img)
    for y in range(h):
        t=y/(h-1)*(len(stops)-1); i=min(int(t),len(stops)-2); f=t-i
        d.line([(0,y),(w,y)],fill=tuple(int(a+(b-a)*f) for a,b in zip(stops[i],stops[i+1]))+(255,))
    return img
S=8  # pixels per texel of the 64x32 layout
def cape(name,stops,paint):
    random.seed(name)
    tex=Image.new('RGBA',(64*S,32*S),(0,0,0,0))
    # outer and inner face of the cape, then its thin edges
    for x0 in (1,12):
        face=grad(10*S,16*S,stops); paint(ImageDraw.Draw(face),10*S,16*S); tex.paste(face,(x0*S,1*S))
    edge=grad(S,16*S,stops)
    for x0 in (0,11): tex.paste(edge,(x0*S,1*S))
    for x0,c in ((1,stops[0]),(11,stops[-1])):
        ImageDraw.Draw(tex).rectangle([x0*S,0,(x0+10)*S-1,S-1],fill=c+(255,))
    wing=grad(24*S,22*S,stops); paint(ImageDraw.Draw(wing),24*S,22*S); tex.paste(wing,(22*S,0))
    tex.save(A+f'textures/cape/{name}.png')
def stars(d,w,h,n,color=(255,255,255)):
    for _ in range(n):
        x,y,r=random.randrange(w),random.randrange(h),random.choice((1,1,2,3))
        d.ellipse([x-r,y-r,x+r,y+r],fill=color+(255,))
def eclipse(d,w,h):
    stars(d,w,h,25)
    cx,cy,r=w//2,int(h*0.38),int(min(w,h)*0.3)
    d.ellipse([cx-r-4,cy-r-4,cx+r+4,cy+r+4],fill=(182,140,255,255))
    d.ellipse([cx-r+5,cy-r+1,cx+r+3,cy+r-1],fill=(8,6,18,255))
def galaxy(d,w,h):
    for i in range(420):
        t=i/420; a=t*9; rad=t*min(w,h)*0.48
        for side in (0,math.pi):
            x=w/2+math.cos(a+side)*rad+random.gauss(0,3); y=h*0.45+math.sin(a+side)*rad*0.8+random.gauss(0,3)
            d.ellipse([x-1,y-1,x+1,y+1],fill=random.choice([(255,180,230,255),(170,200,255,255),(255,255,255,255)]))
    stars(d,w,h,30)
def aurora(d,w,h):
    stars(d,w,h,18)
    for k,color in enumerate([(80,255,190),(90,200,255),(190,120,255)]):
        for x in range(0,w,2):
            y=h*(0.25+0.2*k)+math.sin(x/w*7+k*2)*h*0.07
            d.line([(x,y),(x,y+h*0.09*(1+0.4*math.sin(x/9+k)))],fill=color+(255,),width=2)
def flame(d,w,h):
    for color,top in (((255,80,30),0.45),((255,160,40),0.65),((255,230,120),0.82)):
        pts=[(0,h)]
        for i in range(7):
            pts.append((w*i/6, h*(top + (0.14 if i%2==0 else -0.08)) + random.uniform(-6,6)))
        pts.append((w,h)); d.polygon(pts,fill=color+(255,))
cape('eclipse',[(34,22,66),(10,8,22)],eclipse)
cape('galaxy',[(20,14,52),(60,22,78),(12,10,30)],galaxy)
cape('aurora',[(6,14,34),(10,30,44),(5,8,20)],aurora)
cape('flame',[(14,6,8),(60,14,10)],flame)


# ---- swords. u runs along the blade from the pommel (0) to the tip (31), v across it.
def sword(name, colors, blade, guard, grip=(86, 60, 48), extra=None):
    """blade(u) gives (left, right) half widths, or None above the tip."""
    body, edge, core, guard_c, gem = colors
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    px = img.load()
    for x in range(32):
        for y in range(32):
            u = (x - y + 31) / 2
            v = x + y - 31
            c = None
            if u >= 10:
                w = blade(u)
                if w and -w[0] <= v <= w[1]:
                    c = edge if v <= -w[0] + 1 or v >= w[1] - 1 else body
                    if v == 0 and u < 27:
                        c = core
            elif u > 2.5 and abs(v) <= 1:
                c = grip if int(u * 2) % 3 else tuple(k * 2 // 3 for k in grip)
            if u <= 3 and abs(v) <= 2:
                c = gem
            if guard(u, v):
                c = guard_c
            if 8.5 <= u <= 10 and abs(v) <= 1:
                c = gem
            if extra:
                c = extra(u, v, c) or c
            if c:
                px[x, y] = c + (255,)
    # dark outline
    out = img.copy()
    o = out.load()
    for x in range(32):
        for y in range(32):
            if not px[x, y][3] and any(0 <= x + a < 32 and 0 <= y + b < 32 and px[x + a, y + b][3]
                                       for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                o[x, y] = (18, 12, 28, 255)
    out.save(A + f'textures/item/sword_{name}.png')
    json.dump({"model": {"type": "minecraft:model", "model": f"eclipse:item/sword_{name}"}},
              open(A + f'items/sword_{name}.json', 'w'))
    json.dump({"parent": "minecraft:item/handheld", "textures": {"layer0": f"eclipse:item/sword_{name}"}},
              open(A + f'models/item/sword_{name}.json', 'w'))

def straight(width, end=30):
    return lambda u: (min(width, end - u),) * 2 if u <= end else None
def bar(size, low=8, high=10.5):
    return lambda u, v: low <= u <= high and abs(v) <= size

# wood: a carved leaf-shaped blade with a sprouting guard
sword('wood', ((150, 108, 62), (190, 148, 92), (104, 72, 40), (82, 140, 62), (150, 210, 90)),
      lambda u: (1 + round(3 * math.sin((u - 10) / 19 * math.pi)),) * 2 if u <= 28.5 else None,
      lambda u, v: abs(u - 9.5 - abs(v) * 0.35) <= 1 and abs(v) <= 5)
# stone: a chipped, heavy cleaver
sword('stone', ((122, 122, 130), (172, 172, 182), (84, 84, 94), (70, 66, 74), (180, 190, 200)),
      lambda u: (2 if int(u) % 5 < 2 else 4, 3 if int(u + 2) % 7 < 2 else 4) if u <= 26 else
                ((max(0, 29 - u),) * 2 if u <= 29 else None),
      bar(4, 8, 11))
# copper: a curved sabre with patina
sword('copper', ((214, 122, 82), (250, 176, 128), (86, 178, 150), (78, 160, 136), (130, 240, 200)),
      lambda u: (2 - (u - 10) * 0.05, 2 + (u - 10) * 0.28) if u <= 25 else
                ((max(-1, 1.2 - (u - 25) * 0.6), max(0, 6 - (u - 25))) if u <= 30 else None),
      lambda u, v: abs(u - 9.5 + v * 0.3) <= 1 and abs(v) <= 5)
# iron: a knight's longsword with a wide straight crossguard
sword('iron', ((196, 206, 220), (240, 246, 255), (124, 136, 158), (96, 108, 136), (80, 150, 255)),
      straight(3, 31), bar(9, 8.5, 10), grip=(52, 62, 96))
# gold: royal blade with winged guard
sword('gold', ((255, 204, 60), (255, 240, 150), (214, 138, 30), (244, 170, 34), (236, 60, 80)),
      lambda u: (min(3 + (1 if 22 <= u <= 27 else 0), 31 - u),) * 2 if u <= 31 else None,
      lambda u, v: (9 <= u <= 11 and abs(v) <= 5) or (abs(u - (8 + abs(v) * 0.75)) <= 1.2 and 4 <= abs(v) <= 9),
      grip=(150, 40, 60))
# diamond: a crystal blade with spikes
sword('diamond', ((76, 220, 226), (212, 255, 255), (32, 150, 180), (36, 100, 140), (255, 255, 255)),
      lambda u: ((2 + ((int(u) - 12) % 6) // 2, 2 + ((int(u) - 9) % 6) // 2) if u <= 27 else
                 (max(0, 31 - u),) * 2) if u <= 31 else None,
      lambda u, v: abs(u - 9.5 - max(0, abs(v) - 3) * 0.8) <= 1 and abs(v) <= 7)
# netherite: a dark serrated greatsword with glowing cracks
def cracks(u, v, c):
    if c and 12 <= u <= 27 and v == [0, 1, 2, 1, 0, -1, -2, -1][int(u) % 8]:
        return (255, 106, 44)
sword('netherite', ((62, 52, 60), (112, 94, 108), (62, 52, 60), (44, 36, 44), (255, 140, 50)),
      lambda u: (3 + (2 if int(u) % 6 == 0 else 1 if int(u) % 6 == 1 else 0), 4) if u <= 27 else
                ((max(0, 31 - u),) * 2 if u <= 31 else None),
      lambda u, v: (8 <= u <= 11 and abs(v) <= 6) or (11 < u <= 13 and 4 <= abs(v) <= 6),
      grip=(40, 26, 30), extra=cracks)

# single colour themes, one shape for every material
for name, colors in (('eclipse', ((104, 70, 182), (208, 176, 255), (66, 42, 118), (150, 110, 240), (255, 214, 120))),
                     ('amethyst', ((168, 104, 230), (236, 204, 255), (124, 66, 190), (90, 60, 130), (255, 150, 230))),
                     ('fire', ((255, 140, 36), (255, 222, 110), (214, 56, 20), (120, 36, 20), (255, 244, 180))),
                     ('ice', ((150, 222, 255), (236, 252, 255), (86, 172, 236), (60, 110, 170), (255, 255, 255)))):
    sword(name, colors, straight(3), bar(8))

# ---- particle sprites: white, tinted in game
def sprite(name, draw):
    mask = Image.new('L', (128, 128), 0)
    draw(ImageDraw.Draw(mask))
    glow = mask.filter(ImageFilter.GaussianBlur(9)).point(lambda p: int(p * 0.75))
    alpha = Image.new('L', (128, 128), 0)
    alpha.paste(glow)
    alpha.paste(255, (0, 0), mask)
    img = Image.new('RGBA', (128, 128), (255, 255, 255, 0))
    img.putalpha(alpha)
    img.resize((32, 32), Image.LANCZOS).save(A + f'textures/particle/{name}.png')

def polar(points):
    return [(64 + r * math.cos(a), 64 + r * math.sin(a)) for a, r in points]
sprite('glow', lambda d: d.ellipse([40, 40, 88, 88], fill=255))
sprite('star', lambda d: d.polygon(polar([(i * math.pi / 4, 56 if i % 2 == 0 else 11) for i in range(8)]), fill=255))
sprite('petal', lambda d: d.polygon([(64, 14), (96, 40), (98, 74), (64, 114), (30, 74), (32, 40), (52, 30), (64, 40)], fill=255))
def flake(d):
    for i in range(6):
        a = i * math.pi / 3
        d.line([(64, 64), *polar([(a, 50)])], fill=255, width=8)
        mid = polar([(a, 30)])[0]
        for side in (-0.8, 0.8):
            d.line([mid, (mid[0] + 18 * math.cos(a + side), mid[1] + 18 * math.sin(a + side))], fill=255, width=6)
sprite('flake', flake)
def heart(d):
    d.ellipse([20, 28, 68, 76], fill=255)
    d.ellipse([60, 28, 108, 76], fill=255)
    d.polygon([(23, 62), (105, 62), (64, 108)], fill=255)
sprite('heart', heart)
