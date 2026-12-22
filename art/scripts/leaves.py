from PIL import Image
import random
r=random.Random(9)
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
# (shadow, body, light)
TONES=[(c("0f3d1c"),c("1c5c24"),c("2c7a2a")),(c("1c5c24"),c("2c7a2a"),c("479c2e")),(c("2c7a2a"),c("479c2e"),c("72c23a"))]
SHAPE=["..LL...",".LLLLb.","bbmmmLb",".bbbbb.","..bb..."]   # pointed leaf with midrib
im=Image.new("RGBA",(32,32),(0,0,0,0))
def stamp(x,y,tone,fx,fy,turn):
    dk,md,lt=TONES[tone]
    rows=[row[::-1] if fx else row for row in (SHAPE[::-1] if fy else SHAPE)]
    for j,row in enumerate(rows):
        for i,ch in enumerate(row):
            if ch=='.': continue
            u,v=(j,i) if turn else (i,j)
            im.putpixel(((x+u)%32,(y+v)%32),{'L':lt,'b':md,'m':dk}[ch])   # % wraps, so edges match
for tone,step in ((0,5),(1,6),(2,9)):
    for gy in range(0,32,step):
        for gx in range(0,32,step):
            stamp(gx+r.randrange(step),gy+r.randrange(step),tone,r.random()<.5,r.random()<.5,r.random()<.5)
im.save("leaves.png")
f=Image.open("blossom.png").convert("RGBA").resize((12,12),Image.NEAREST); q=f.load()
b=im.copy()
for x0,y0 in ((3,2),(20,13),(27,26),(10,21)):
    for y in range(12):
        for x in range(12):
            p=q[x,y]
            if p[3] and sum(p[:3])>=90: b.putpixel(((x0+x)%32,(y0+y)%32),p)
b.save("leaves_blossom.png")
t=Image.new("RGBA",(96,96),(130,180,235,255))
for y in range(3):
    for x in range(3): t.alpha_composite(b if (x,y) in ((1,0),(0,2),(2,1)) else im,(x*32,y*32))
t.resize((576,576),Image.NEAREST).save("leaves_tiled.png")
