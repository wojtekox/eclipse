"""Draws the capes and sword skins, our own artwork."""
import json, math, os, random
from PIL import Image, ImageDraw
A='src/main/resources/assets/eclipse/'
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

# 32x32 pixel swords, own artwork: tip top right, grip bottom left
def sword(name,blade,edge,core,guard,gem):
    img=Image.new('RGBA',(32,32),(0,0,0,0)); px=img.load()
    for x in range(32):
        for y in range(32):
            d=x+y-31; a=(x-y+31)/2; c=None
            if 10<a<=30 and abs(d)<=min(3,max(0,30-a)):
                c=edge if abs(d)>=2 else core if d==0 and int(a)%5<3 else blade
            elif 8<=a<=10.5 and abs(d)<=8: c=guard
            elif 2<a<8 and abs(d)<=1: c=(86,60,48) if int(a*2)%3 else (58,40,34)
            elif a<=2.5 and abs(d)<=2: c=gem
            if 8.5<=a<=10 and abs(d)<=1: c=gem
            if c: px[x,y]=c+(255,)
    alpha=img.getchannel('A'); out=Image.new('RGBA',(32,32),(0,0,0,0)); o=out.load()
    for y in range(32):
        for x in range(32):
            if alpha.getpixel((x,y)): o[x,y]=px[x,y]
            elif any(0<=x+a<32 and 0<=y+b<32 and alpha.getpixel((x+a,y+b)) for a,b in ((1,0),(-1,0),(0,1),(0,-1))):
                o[x,y]=(18,12,28,255)
    out.save(A+f'textures/item/sword_{name}.png')
    json.dump({"model":{"type":"minecraft:model","model":f"eclipse:item/sword_{name}"}},open(A+f'items/sword_{name}.json','w'))
    json.dump({"parent":"minecraft:item/handheld","textures":{"layer0":f"eclipse:item/sword_{name}"}},open(A+f'models/item/sword_{name}.json','w'))
sword('eclipse',(104,70,182),(208,176,255),(66,42,118),(150,110,240),(255,214,120))
sword('amethyst',(168,104,230),(236,204,255),(124,66,190),(90,60,130),(255,150,230))
sword('fire',(255,140,36),(255,222,110),(214,56,20),(120,36,20),(255,244,180))
sword('ice',(150,222,255),(236,252,255),(86,172,236),(60,110,170),(255,255,255))

