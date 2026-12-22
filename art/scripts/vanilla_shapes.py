# Items and model sheets that follow vanilla shapes, recolored. Run from art/.
import zipfile, io, os, colorsys
from pathlib import Path
from PIL import Image, ImageDraw
JAR=zipfile.ZipFile(Path.home()/".gradle/caches/fabric-loom/26.3/minecraft-client.jar")
P="assets/minecraft/textures/"
def v(p): return Image.open(io.BytesIO(JAR.read(P+p+".png"))).convert("RGBA")
def x2(im): return im.resize((im.width*2,im.height*2),Image.NEAREST)
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))
def lum(p): return .3*p[0]+.6*p[1]+.1*p[2]
def remap(im,dark,light,pick):
    im=im.copy(); px=im.load(); W,H=im.size
    pts=[(x,y) for y in range(H) for x in range(W) if px[x,y][3] and pick(x,y,px[x,y])]
    if not pts: return im
    lo=min(lum(px[p]) for p in pts); hi=max(lum(px[p]) for p in pts)
    for p in pts:
        t=(lum(px[p])-lo)/(hi-lo or 1)
        px[p]=tuple(int(a+(b-a)*t) for a,b in zip(dark,light))+(px[p][3],)
    return im
def sat(p): return colorsys.rgb_to_hsv(*[q/255 for q in p[:3]])[1]
woody=lambda x,y,p: sat(p)>.18            # leaves grey metal, chains and latches alone
SETS={"pomewood":("4a302c","d8a491"),"stonefruit":("321410","c06c50"),"citrus":("5a4820","ead58a"),"nutwood":("1c120c","8a684a"),
 "orchardwood":("32300f","bfa95c"),"tropical":("4a220c","e8a860"),"palm":("4a3a1e","d8c48c"),"maple":("6a5034","f0dcb4"),
 "cinnamon":("2a0a04","a84430"),"rubberwood":("34302a","c0b29c")}
JUICE={"apple":"e8c050","pear":"d8e070","plum":"8a2a60","peach":"f48a5a","apricot":"f8a648","cherry":"6a0a1a","orange":"fc8a0c",
 "lemon":"f8e420","lime":"9ccc4a","grapefruit":"ee6a5a","mulberry":"3a1238","mango":"e0a008","pomegranate":"b0102c"}
os.makedirs("items/processed",exist_ok=True); os.makedirs("items/empty",exist_ok=True); os.makedirs("items/wood",exist_ok=True); os.makedirs("entity",exist_ok=True)
bottle=v("item/potion"); overlay=v("item/potion_overlay")
for name,col in JUICE.items():
    liquid=overlay.copy(); px=liquid.load()
    for y in range(16):
        for x in range(16):
            r,g,b,a=px[x,y]
            if a: px[x,y]=tuple(int(q*r/255) for q in c(col))+(a,)
    liquid.alpha_composite(bottle); x2(liquid).save(f"items/processed/{name}_juice.png")
# maple sap bucket: vanilla water bucket with amber in place of water
x2(remap(v("item/water_bucket"),c("7a3c04"),c("f4b038"),lambda x,y,p:p[2]>p[0]+25)).save("items/harvest/maple_sap_bucket.png")
# ground cinnamon: vanilla stew bowl with the contents recolored
empty_bowl=v("item/bowl"); stew=v("item/mushroom_stew"); bp=empty_bowl.load()
x2(remap(stew,c("4a1c08"),c("c0662c"),lambda x,y,p: p!=bp[x,y] and y<10)).save("items/processed/ground_cinnamon.png")
for name,(d,l) in (("apple_green",("24480a","a8e048")),("apple_yellow",("6a4a04","fff06a")),("apple_russet",("40240a","c8904a"))):
    n={"apple_green":"green_apple","apple_yellow":"yellow_apple","apple_russet":"russet_apple"}[name]
    x2(remap(v("item/apple"),c(d),c(l),lambda x,y,p:p[0]>p[1]*1.5 or (p[0]>200 and p[1]>150))).save(f"items/harvest/{n}.png")
x2(remap(v("item/shears"),c("6a2a10"),c("d0803a"),lambda x,y,p: y>8 and x<8)).save("items/processed/pruning_shears.png")
for s,(d,l) in SETS.items():
    d,l=c(d),c(l)
    for kind,src in (("boat","oak_boat"),("chest_boat","oak_chest_boat"),("sign","oak_sign"),("hanging_sign","oak_hanging_sign"),("door","oak_door")):
        x2(remap(v("item/"+src),d,l,woody)).save(f"items/wood/{s}_{kind}.png")
    for kind,src in (("boat","entity/boat/oak"),("chest_boat","entity/chest_boat/oak"),("sign_gui","gui/signs/oak"),("hanging_sign_gui","gui/hanging_signs/oak")):
        remap(v(src),d,l,woody).save(f"entity/{s}_{kind}.png")
# versions before 26.x draw signs from entity sheets
OLD=zipfile.ZipFile(Path.home()/".gradle/caches/fabric-loom/1.21.1/minecraft-client.jar")
for s,(d,l) in SETS.items():
    for kind,src in (("sign_legacy","entity/signs/oak"),("hanging_sign_legacy","entity/signs/hanging/oak")):
        im=Image.open(io.BytesIO(OLD.read(P+src+".png"))).convert("RGBA")
        remap(im,c(d),c(l),woody).save(f"entity/{s}_{kind}.png")
# empty containers: drain the drawn ones to clear glass
RIM,SHADE,GLINT=(86,128,176,255),(150,196,232,255),(240,252,255,255)
def empty(name,neck,rim=RIM,shade=SHADE,fill=(205,232,250,45)):
    """neck = rows kept from the top (cork, neck, lid); below them only glass remains."""
    im=Image.open(f"items/processed/{name}.png").convert("RGBA"); src=im.load()
    solid={(x,y) for y in range(32) for x in range(32) if src[x,y][3]}
    top=min(y for _,y in solid); out=Image.new("RGBA",(32,32)); px=out.load()
    def depth(x,y):
        for d in (1,2):
            if any((x+i,y+j) not in solid for i,j in ((d,0),(-d,0),(0,d),(0,-d))): return d
        return 3
    body=[(x,y) for x,y in solid if y>=top+neck]
    lo=min(y for _,y in body); hi=max(y for _,y in body)
    for x,y in solid:
        if y<top+neck: px[x,y]=src[x,y]; continue
        d=depth(x,y)
        px[x,y]=rim if d==1 else shade[:3]+(150,) if d==2 else fill
    for x,y in body:                       # a long glint down the left, a short one low right
        row=[i for i,j in body if j==y]; left,right=min(row),max(row)
        if x in(left+2,left+3) and lo+2<y<hi-3: px[x,y]=GLINT[:3]+(230 if x==left+2 else 140,)
        if x==right-3 and hi-6<y<hi-2: px[x,y]=GLINT[:3]+(200,)
    out.save(f"items/empty/empty_{name}.png")
empty("perry",9,(36,74,30,255),(86,140,60,255),(120,180,80,75))
for n,neck in (("olive_oil",8),("coconut_oil",6),("maple_syrup",8)): empty(n,neck)
# stoneware jug: cork pulled, dark mouth showing
jug=Image.open("items/processed/apple_cider.png").convert("RGBA"); px=jug.load()
top=min(y for y in range(32) for x in range(32) if px[x,y][3])
rows={y:[x for x in range(32) if px[x,y][3]] for y in range(top,top+8)}
cork=top+3                                  # keep the neck, lose only the cork
for y in range(top,cork):
    for x in range(10,19): px[x,y]=(0,0,0,0)
xs=[x for x in range(10,19) if px[x,cork][3]]
for x in xs:
    edge=x in(xs[0],xs[-1])
    px[x,cork]=(40,22,12,255) if edge else (176,136,100,255)
    px[x,cork+1]=(40,22,12,255) if edge else (16,8,4,255)
jug.save("items/empty/empty_apple_cider.png")
def sheet(files,out,cols):
    S=Image.new("RGBA",(cols*130,((len(files)+cols-1)//cols)*122),(100,100,100,255)); D=ImageDraw.Draw(S)
    for i,(label,f) in enumerate(files):
        x,y=(i%cols)*130,(i//cols)*122; im=Image.open(f).convert("RGBA")
        S.alpha_composite(im.resize((96,96),Image.NEAREST),(x+17,y+4)); D.text((x+4,y+104),label[:21],fill="white")
    S.save(out)
sheet([(f"{s} {k}",f"items/wood/{s}_{k}.png") for s in SETS for k in ("door","sign","hanging_sign","boat","chest_boat")],"sheets/wood_items.png",5)
V=[(n+" juice",f"items/processed/{n}_juice.png") for n in JUICE]+[(n,f"items/harvest/{n}.png") for n in ("green_apple","yellow_apple","russet_apple","maple_sap_bucket")]+[(n,f"items/processed/{n}.png") for n in ("ground_cinnamon","pruning_shears","apple_cider","perry","olive_oil","coconut_oil","maple_syrup")]+[("empty "+n,f"items/empty/empty_{n}.png") for n in ("apple_cider","perry","olive_oil","coconut_oil","maple_syrup")]
sheet(V,"sheets/vanilla_and_empties.png",7)
