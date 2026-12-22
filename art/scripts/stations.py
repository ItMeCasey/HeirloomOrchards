# Fruit press, drying rack, sap tap and banana plant models. Run from art/.
import json, os, random, zipfile, io
from pathlib import Path
from PIL import Image, ImageDraw, ImageEnhance
JAR=zipfile.ZipFile(Path.home()/".gradle/caches/fabric-loom/26.3/minecraft-client.jar")
def vanilla(n): return Image.open(io.BytesIO(JAR.read(f"assets/minecraft/textures/block/{n}.png"))).convert("RGBA").resize((32,32),Image.NEAREST)
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
r=random.Random(3); os.makedirs("models/station",exist_ok=True)
def noise(name,cols,w=32):
    im=Image.new("RGBA",(32,32))
    for y in range(0,32,2):
        for x in range(0,32,2): ImageDraw.Draw(im).rectangle([x,y,x+1,y+1],fill=c(r.choice(cols)))
    im.save(f"models/station/{name}.png"); return im
TEX={"wood":Image.open("wood/pomewood/planks.png").convert("RGBA"),"frame":Image.open("wood/pomewood/stripped_log_side.png").convert("RGBA"),
 "dark":Image.open("wood/nutwood/planks.png").convert("RGBA"),"iron":vanilla("iron_block"),
 "mash":noise("fruit_mash",["b0202c","d0503a","e8953c","c0302c","8a1426"]),"juice":noise("juice",["e8a028","f0b840","d88818"]),
 "sap":noise("sap",["b86a10","d89020","c87c14"]),"fresh":noise("fruit_fresh",["f4d878","f0e0a0","e8b848","d83a30"]),
 "dried":noise("fruit_dried",["9a5a20","b87430","7a4014","c89048"])}
def B(a,b,t): return (a,b,t)
press=[B([0,0,0],[16,2,16],"dark"),B([1,2,1],[3,16,3],"frame"),B([13,2,1],[15,16,3],"frame"),B([1,2,13],[3,16,15],"frame"),B([13,2,13],[15,16,15],"frame"),
 B([0,13,6],[16,15,10],"wood"),B([3,2,3],[13,3,13],"wood"),B([3,3,3],[4,8,13],"frame"),B([12,3,3],[13,8,13],"frame"),B([4,3,3],[12,8,4],"frame"),B([4,3,12],[12,8,13],"frame"),
 B([3,4,2.8],[13,5,3],"iron"),B([3,7,2.8],[13,8,3],"iron")]
# the screw ends inside the handle, clear of the top of the beam
def screw(y): return [B([4,y,4],[12,y+1.5,12],"wood"),B([7,y+1.5,7],[9,15.5,9],"iron"),B([3,15,7.5],[13,16,8.5],"iron")]
rack=[B([0,0,0],[2,16,2],"frame"),B([14,0,0],[16,16,2],"frame"),B([0,0,14],[2,16,16],"frame"),B([14,0,14],[16,16,16],"frame")]
for y in (5,12):
    # rails run between the posts, so no two faces share a plane
    rack+=[B([2,y,0],[14,1+y,2],"wood"),B([2,y,14],[14,1+y,16],"wood")]+[B([x,y+1,1],[x+1,y+1.5,15],"dark") for x in range(2,14,3)]
def slices(t): return [B([x,y+1.5,z],[x+3,y+2.5,z+3],t) for y in (5,12) for x in (2.5,6.5,10.5) for z in (3,9.5)]
tap=[B([7,11,0],[9,12.5,5],"iron"),B([7.5,9.5,4],[8.5,11,5],"iron")]
def bucket(level):
    e=[B([4,1,3],[12,2,11],"iron"),B([4,2,3],[5,9,11],"iron"),B([11,2,3],[12,9,11],"iron"),B([5,2,3],[11,9,4],"iron"),B([5,2,10],[11,9,11],"iron")]
    return e+([B([5,2,4],[11,level,10],"sap")] if level else [])
MODELS={"press_empty":press+screw(10),"press_loaded":press+screw(10)+[B([4,3,4],[12,7,12],"mash")],
 "press_pressing":press+screw(5)+[B([4,3,4],[12,5,12],"mash"),B([4,2,13],[12,2.8,16],"juice")],
 "drying_rack_empty":rack,"drying_rack_fresh":rack+slices("fresh"),"drying_rack_dried":rack+slices("dried"),
 "sap_tap_empty":tap+bucket(0),"sap_tap_half":tap+bucket(5),"sap_tap_full":tap+bucket(8.5)}
REF={"wood":"heirloomorchards:block/pomewood_planks","frame":"heirloomorchards:block/stripped_pomewood_log","dark":"heirloomorchards:block/nutwood_planks","iron":"minecraft:block/iron_block"}
def size(a,b,f):
    w,h,d=b[0]-a[0],b[1]-a[1],b[2]-a[2]
    return (d,h) if f in("east","west") else (w,d) if f in("up","down") else (w,h)
for name,els in MODELS.items():
    used=sorted({t for _,_,t in els})
    J={"textures":{t:REF.get(t,f"heirloomorchards:block/{Path(n).stem if (n:=t) else t}") for t in used},"elements":[]}
    J["textures"]["particle"]=J["textures"][used[0]]
    for a,b,t in els:
        J["elements"].append({"from":a,"to":b,"faces":{f:{"uv":[0,0,min(16,size(a,b,f)[0]),min(16,size(a,b,f)[1])],"texture":"#"+t} for f in ("north","south","east","west","up","down")}})
    for k,v in (("fruit_mash","mash"),("juice","juice"),("sap","sap"),("fruit_fresh","fresh"),("fruit_dried","dried")):
        if v in J["textures"]: J["textures"][v]=f"heirloomorchards:block/{k}"
    json.dump(J,open(f"models/station/{name}.json","w"))
def render(els,S,cx,cy,h):
    pr=lambda x,y,z:(cx+((x-8)-(z-8))*h/8, cy+((x-8)+(z-8))*h/16-(y-8)*h/8)
    Q=[]
    for a,b,t in els:
        (x0,y0,z0),(x1,y1,z1)=a,b; T=TEX[t]
        for f,o,u,v,sh in (("up",(x0,y1,z0),(x1,y1,z0),(x0,y1,z1),1.08),("south",(x0,y1,z1),(x1,y1,z1),(x0,y0,z1),.9),("east",(x1,y1,z1),(x1,y1,z0),(x1,y0,z1),.7)):
            w,hh=[max(1,int(round(min(16,s)*2))) for s in size(a,b,f)]; im=ImageEnhance.Brightness(T.crop((0,0,w,hh)).convert("RGB")).enhance(sh); al=T.crop((0,0,w,hh)).getchannel("A")
            if t=="frond": im=ImageEnhance.Brightness(T.resize((w,hh),0).convert("RGB")).enhance(sh); al=T.resize((w,hh),0).getchannel("A")
            P=lambda i,j:[o[k]+(u[k]-o[k])*i/w+(v[k]-o[k])*j/hh for k in range(3)]
            for j in range(hh):
                for i in range(w):
                    if al.getpixel((i,j))<128: continue
                    m=P(i+.5,j+.5); Q.append((m[0]+m[1]+m[2],[pr(*P(i,j)),pr(*P(i+1,j)),pr(*P(i+1,j+1)),pr(*P(i,j+1))],im.getpixel((i,j))))
    D=ImageDraw.Draw(S)
    for _,poly,col in sorted(Q,key=lambda q:q[0]): D.polygon(poly,fill=col)
S=Image.new("RGB",(3*260,4*270),(120,170,225)); D=ImageDraw.Draw(S)
for k,(n,els) in enumerate(MODELS.items()):
    x,y=(k%3)*260,(k//3)*270
    render(els,S,x+130,y+132,54)
    D.text((x+10,y+252),n,fill="white")
S.save("sheets/stations.png")
for f in ("item","split"):
    Image.open(f"trees/pomegranate/hd/{f}.png").save(f"items/harvest/pomegranate{'' if f=='item' else '_split'}.png")
