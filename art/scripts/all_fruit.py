# 3D hanging fruit (model + 32px sheet, unripe and ripe). Run from art/.
from PIL import Image, ImageDraw, ImageEnhance
import json, random, colorsys, os, zlib
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
def ramp(base):
    r,g,b=[v/255 for v in c(base)[:3]]; h,l,s=colorsys.rgb_to_hls(r,g,b)
    return [tuple(int(v*255) for v in colorsys.hls_to_rgb(h,max(.03,min(.95,l*k)),s))+(255,) for k in (.45,.65,.82,1,1.18,1.36)]
# name: shape, ripe color, extra
F={"apple_green":("round","6fb52c",""),"apple_yellow":("round","e8c62a",""),"apple_russet":("round","a8702c",""),
"apple_crab":("pair","c24a2a",""),"apple_red":("round","c42a2a",""),"pear":("pear","a8b82e",""),"plum":("plum","56246e",""),
"peach":("round","ee8a62",""),"apricot":("apricot","f8ae34",""),"sweet_cherry":("pair","7a0f22",""),"sour_cherry":("pair","c01826",""),
"orange":("round","f28410",""),"lemon":("oval","f6da1a",""),"lime":("lime","58b01c",""),"grapefruit":("big","f29a48",""),
"fig":("pear","5a2a66",""),"pomegranate":("round","b0202c","crown"),"persimmon":("round","ea6a10","cap"),
"mulberry":("berry","3c1450",""),"olive":("trio","5a5a20",""),"avocado":("pear","2e4c18",""),"mango":("oval","e06a1c",""),
"banana":("banana","ecc81e",""),"coconut":("big","7a5230",""),"date":("dates","8a4418",""),"walnut":("small","8a9a3a",""),
"almond":("nut","8aa050",""),"hazelnut":("trio","b07a34",""),"pecan":("nut","8a5a26",""),"chestnut":("burr","88a428",""),
"pistachio":("berry","d88a70",""),"cacao":("pod","b4561e",""),"coffee":("berry","b4182a",""),"carob":("long","50301c","")}
def cube(a,b,part="body"): return (a,b,part)
def ball(x,y,z,w,h):   # rounded body: core plus two slabs, centred on x,z with base y
    r=w/2; return [cube([x-r+.5,y,z-r+.5],[x+r-.5,y+h,z+r-.5]),cube([x-r,y+1,z-r+1],[x+r,y+h-1,z+r-1]),cube([x-r+1,y+1,z-r],[x+r-1,y+h-1,z+r])]
def stem(y,x=8,z=8): return cube([x-.5,y,z-.5],[x+.5,16,z+.5],"stem")
LEAF=cube([8.5,13,7],[12.5,13.5,9],"leaf")
def shape(s,extra):
    e=[]
    if s in("round","small","big"):
        w,h={"round":(7,6),"small":(5,5),"big":(9,8)}[s]; y=12-h; e=ball(8,y,8,w,h)+[stem(12),LEAF]
        if extra=="crown": e+=[cube([7,y-1,7],[9,y,9],"crown"),cube([6,y-2,6],[7.5,y-.5,7.5],"crown"),cube([8.5,y-2,8.5],[10,y-.5,10],"crown"),cube([8.5,y-2,6],[10,y-.5,7.5],"crown"),cube([6,y-2,8.5],[7.5,y-.5,10],"crown")]
        if extra=="cap": e+=[cube([5.5,12,7],[10.5,12.7,9],"leaf"),cube([7,12,5.5],[9,12.7,10.5],"leaf")]
    elif s=="plum": e=ball(8,3,8,5,9)+[stem(12),LEAF]
    elif s=="lime": e=ball(8,6,8,5,5)+[cube([7,5,7],[9,6,9]),cube([7.5,11,7.5],[8.5,12,8.5]),stem(12),LEAF]
    elif s=="apricot": e=ball(7,5,9,5,6)+ball(9,5,7,5,6)+[stem(11),LEAF]
    elif s=="oval": e=ball(8,3,8,6,9)+[cube([7,2,7],[9,3,9]),stem(12),LEAF]
    elif s=="pear": e=ball(8,3,8,7,6)+ball(8,9,8,4,3)+[stem(12),LEAF]
    elif s=="pair": e=ball(5.5,4,8,4,4)+ball(10.5,3,8,4,4)+[cube([5,8,7.5],[6,12,8.5],"stem"),cube([10,7,7.5],[11,12,8.5],"stem"),cube([5,12,7.5],[11,13,8.5],"stem"),stem(13),LEAF]
    elif s=="trio": e=ball(6,6,7,4,5)+ball(10,5,9,4,5)+ball(8,3,6,4,4)+[stem(10),LEAF]
    elif s=="nut": e=ball(6.5,6,8,4,6)+ball(10,5,8,3,5)+[stem(11),LEAF]
    elif s in("berry","dates"):
        pos=[(6,9,7),(9,9,9),(9,8,6),(7,7,9),(8,6,7),(6,8,9),(8,4,8),(10,7,8)]
        for x,y,z in pos:
            e+=ball(x,y,z,3,3) if s=="berry" else [cube([x-1,y-2,z-1],[x+1,y+2,z+1])]
        e+=[stem(11),LEAF]
    elif s=="pod": e=ball(8,1,8,6,11)+[cube([7,0,7],[9,1,9]),stem(12)]
    elif s=="long": e=[cube([7,1,7],[9,8,9]),cube([7.5,7,7],[9.5,12,9]),cube([6.5,0,7],[8.5,2,9]),stem(12),LEAF]
    elif s=="banana":
        for dx,dz in ((-3,0),(3,0),(0,-3),(0,3),(-2,-2),(2,2)):
            e+=[cube([7+dx,3,7+dz],[9+dx,9,9+dz]),cube([7+dx*.5,9,7+dz*.5],[9+dx*.5,11,9+dz*.5])]
        e+=[stem(10)]
    elif s=="burr":
        e=ball(8,4,8,7,7)+[stem(11),LEAF]
        for a,b,d in ((4,7,8),(12,7,8),(8,7,4),(8,7,12),(8,3,8),(5,10,5),(11,10,11),(5,5,11),(11,5,5),(11,10,5),(5,10,11)):
            e.append(cube([a-.5,b-.5,d-.5],[a+.5,b+.5,d+.5]))
    return e
AREA={"body":(0,0,12,12),"top":(12,0,12,12),"bot":(0,12,12,12),"crown":(12,12,6,6),"stem":(18,12,2,8),"leaf":(20,12,8,4)}
def sheet(col,seed):
    r=random.Random(seed); R=ramp(col); A=Image.new("RGBA",(32,32))
    for (ox,oy,light) in ((0,0,4),(12,0,5),(0,12,2)):
        for y in range(12):
            for x in range(12):
                i=light-int(((x-3.5)**2+(y-3.5)**2)**.5/3.4)+(r.random()<.1)-(r.random()<.1)
                if x in(0,11) or y in(0,11): i-=1
                A.putpixel((ox+x,oy+y),R[max(0,min(5,i))])
    for y in range(6):
        for x in range(6): A.putpixel((12+x,12+y),R[r.randrange(1,4)])
    for y in range(8):
        for x in range(2): A.putpixel((18+x,12+y),c("6b4a2a") if x else c("8a6436"))
    for y in range(4):
        for x in range(8): A.putpixel((20+x,12+y),r.choice([c("5d8a24"),c("7cae30"),c("9ac83c")]))
    return A
def mark(A,name,ripe,seed):
    r=random.Random(seed+7)
    def mix(xy,col,t):
        p=A.getpixel(xy); A.putpixel(xy,tuple(int(a+(b-a)*t) for a,b in zip(p[:3],col))+(255,))
    for ox,oy in ((0,0),(12,0),(0,12)):
        if name=="plum":      # dark seam and a pale dusty bloom
            for y in range(12): mix((ox+4,oy+y),(20,4,30),.55)
            for _ in range(26): mix((ox+r.randrange(5,12),oy+r.randrange(0,7)),(176,190,236),.5)
        if name=="lime":      # dimpled rind
            for y in range(1,11,2):
                for x in range(1+(y//2)%2,11,3): mix((ox+x,oy+y),(16,60,4),.5); mix((ox+x,oy+y-1),(214,240,120),.45)
        if name=="apricot":   # red cheek with freckles
            for y in range(12):
                for x in range(12):
                    d=((x-8)**2+(y-4)**2)**.5
                    if ripe and d<6: mix((ox+x,oy+y),(214,62,26),.75*(1-d/6))
            for _ in range(7): mix((ox+r.randrange(12),oy+r.randrange(12)),(150,60,20),.6)
def unripe(col):
    r,g,b=[v/255 for v in c(col)[:3]]; h,l,s=colorsys.rgb_to_hls(r,g,b)
    h,l,s=(.22,max(.42,min(.62,l*1.3)),s*.6) if not .17<h<.45 else (h-.04,min(.68,l*1.35),s*.55)
    return "".join(f"{int(v*255):02x}" for v in colorsys.hls_to_rgb(h,l,s))
def faces(el):
    a,b,part=el; w,h,d=[max(1,int((b[i]-a[i])*2)) for i in range(3)]
    def box(area,u,v):
        x,y,mw,mh=AREA[area]; return (x,y,x+min(mw,u),y+min(mh,v))
    if part=="body": return {"north":box("body",w,h),"south":box("body",w,h),"east":box("body",d,h),"west":box("body",d,h),"up":box("top",w,d),"down":box("bot",w,d)}
    return {k:box(part,w if k not in("east","west") else d, d if k in("up","down") else h) for k in ("north","south","east","west","up","down")}
def render(els,A,S,cx,cy,h=34):
    pr=lambda x,y,z:(cx+((x-8)-(z-8))*2*h/16, cy+((x-8)+(z-8))*h/16-(y-8)*2*h/16)
    Q=[]
    for el in els:
        (x0,y0,z0),(x1,y1,z1),_=el; f=faces(el); mx,my,mz=(x0+x1)/2,(y0+y1)/2,(z0+z1)/2
        Q+=[(mx+y1+mz,f["up"],pr(x0,y1,z0),pr(x1,y1,z0),pr(x0,y1,z1),1.1),(mx+my+z1,f["south"],pr(x0,y1,z1),pr(x1,y1,z1),pr(x0,y0,z1),.92),
            (x1+my+mz,f["east"],pr(x1,y1,z1),pr(x1,y1,z0),pr(x1,y0,z1),.72)]
    for _,bx,o,u,v,sh in sorted(Q,key=lambda q:q[0]):
        t=A.crop(bx); t=ImageEnhance.Brightness(t.convert("RGB")).enhance(sh); W,H=t.size; D=ImageDraw.Draw(S)
        P=lambda i,j:(o[0]+(u[0]-o[0])*i/W+(v[0]-o[0])*j/H, o[1]+(u[1]-o[1])*i/W+(v[1]-o[1])*j/H)
        for j in range(H):
            for i in range(W): D.polygon([P(i,j),P(i+1,j),P(i+1,j+1),P(i,j+1)],fill=t.getpixel((i,j)))
os.makedirs("models/fruit",exist_ok=True)
S=Image.new("RGB",(5*240,7*128),(120,170,225)); D=ImageDraw.Draw(S)
for k,(name,(s,col,extra)) in enumerate(F.items()):
    x,y=(k%5)*240,(k//5)*128
    for n,(stage,color) in enumerate((("unripe",unripe(col)),("ripe",col))):
        A=sheet(color,zlib.crc32(name.encode())); mark(A,name,stage=='ripe',zlib.crc32(name.encode())); els=shape(s,extra); A.save(f"models/fruit/{name}_{stage}.png")
        J=[]
        for el in els:
            J.append({"from":el[0],"to":el[1],"faces":{k2:{"uv":[v/2 for v in bx],"texture":"#fruit"} for k2,bx in faces(el).items()}})
        t=f"heirloomorchards:block/fruit/{name}_{stage}"
        json.dump({"textures":{"fruit":t,"particle":t},"elements":J},open(f"models/fruit/{name}_{stage}.json","w"))
        render(els,A,S,x+62+n*112,y+58)
    D.text((x+8,y+114),name,fill="white")
S.save("sheets/fruit_models.png")
