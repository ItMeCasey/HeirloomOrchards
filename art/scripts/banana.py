# Banana plant: layered stalk, arching leaves, hanging bunch and bud. Run from art/.
import json, math, random
from PIL import Image, ImageDraw, ImageEnhance
r=random.Random(5)
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
O="models/station/"
def leaf():   # one blade along +u, midrib in the middle, torn edges
    im=Image.new("RGBA",(32,32)); d=ImageDraw.Draw(im)
    d.polygon([(0,13),(5,6),(12,3),(22,3),(28,7),(31,16),(28,25),(22,29),(12,29),(5,26),(0,19)],fill=c("4c9c28"))
    for x in range(2,30,3):
        d.line([(x,16),(x+5,3)],fill=c("62b434")); d.line([(x,16),(x+5,29)],fill=c("3a8020"))
    for x,y0,y1 in ((10,3,9),(19,29,22),(25,5,11)): d.line([(x,y0),(x+2,y1)],fill=(0,0,0,0),width=1)
    d.line([(0,16),(29,16)],fill=c("c4e468"),width=2); im.save(O+"banana_frond.png"); return im
def bark():
    im=Image.new("RGBA",(32,32))
    for x in range(32):
        base=r.choice(["7a9a34","8cae40","6a8628","84a23a"])
        for y in range(32): im.putpixel((x,y),c("8a7438" if (y+(x//5)*7)%13<2 else base))
    im.save(O+"banana_stem.png"); return im
def flat(cols,name):
    im=Image.new("RGBA",(32,32))
    for y in range(32):
        for x in range(32): im.putpixel((x,y),c(cols[0] if x%6 else cols[2]) if r.random()<.8 else c(cols[1]))
    im.save(O+name+".png"); return im
TEX={"frond":leaf(),"stem":bark(),"flower":flat(["842244","a83458","5a1028"],"banana_flower"),
     "fruit":flat(["e8c41c","f8e04a","9a7a10"],"banana_fruit")}
# the same bunch still green, for the growth stages
green=TEX["fruit"].copy(); px=green.load()
for y in range(32):
    for x in range(32):
        R,G,B,A=px[x,y]; px[x,y]=(int(R*.45),int(G*.72),int(B*.9),A)
green.save(O+"banana_fruit_unripe.png")
# element: from, to, texture, rotation (axis, angle, origin) or None
# The crown block sits on the stem blocks, so it may reach a block beyond itself on every side.
els=[([4,0,4],[12,12,12],"stem",None),([4.5,12,4.5],[11.5,22,11.5],"stem",None),([5,22,5],[11,29,11],"stem",None)]
def blade(y,direction,angle,length,width):
    h=width/2
    axis,sign={"east":("z",1),"west":("z",-1),"south":("x",1),"north":("x",-1)}[direction]
    if axis=="z": a,b=([8,y,8-h],[8+length,y,8+h]) if sign>0 else ([8-length,y,8-h],[8,y,8+h])
    else:         a,b=([8-h,y,8],[8+h,y,8+length]) if sign>0 else ([8-h,y,8-length],[8+h,y,8])
    turn=angle*sign*(1 if axis=="z" else -1)
    els.append((a,b,"frond",{"axis":axis,"angle":turn,"origin":[8,y,8],"dir":direction}))
for d,y,ang,ln in (("east",26,22.5,24),("west",27,22.5,24),("south",25,-22.5,22),("north",28,45,24),("east",23,-22.5,23),("west",22,-22.5,24),("south",29,45,23),("north",24,-22.5,24),("east",29,45,22),("west",29,45,22),("south",28,22.5,23),("north",23,-45,20)):
    blade(y,d,ang,ln,16)
# flat blades turned into the corners, filling the crown between the four sides
for d,y in (("east",28),("south",26),("west",25),("north",27)):
    blade(y,d,0,22,14)
    els[-1][3].update(axis="y",angle=45)
# bunch hanging from a bent stalk on the front, bud below it
els+=[([8.5,21,10],[9.5,22,15],"stem",None),([8.5,18,13],[9.5,21,14],"stem",None)]
for tier,y in enumerate((12,6,0)):
    for x,z in ((1.75,13),(10.75,13),(6.25,17),(6.25,10.5),(2.75,16),(9.75,16)):
        inset=1.2 if tier==2 else 0
        x2=x+(inset if x<6 else -inset if x>7 else 0)
        els.append(([x2,y,z-1.2],[x2+3.5,y+6.5,z+2.3],"fruit",None))
els+=[([6,-6,11.5],[12,-.5,17.5],"flower",None),([7.5,-9.5,13],[10.5,-6,16],"flower",None)]
def uvsize(a,b,f):
    w,h,d=b[0]-a[0],b[1]-a[1],b[2]-a[2]
    return (d,h) if f in("east","west") else (w,d) if f in("up","down") else (w,h)
NAMES={"frond":"banana_frond","stem":"banana_stem","flower":"banana_flower","fruit":"banana_fruit"}
J={"textures":{k:f"heirloomorchards:block/{v}" for k,v in NAMES.items()},"elements":[]}
J["textures"]["particle"]=J["textures"]["stem"]
for a,b,t,rot in els:
    faces={}
    for f in (("up","down") if t=="frond" else ("north","south","east","west","up","down")):
        if t=="frond":   # blade texture runs outward from the stalk
            turn={"east":0,"south":90,"west":180,"north":270}[rot["dir"]]
            faces[f]={"uv":[0,0,16,16],"texture":"#frond","rotation":turn if f=="up" else (360-turn)%360}
        else:
            w,h=uvsize(a,b,f); faces[f]={"uv":[0,0,min(16,w),min(16,h)],"texture":"#"+t}
    e={"from":a,"to":b,"faces":faces}
    if rot: e["rotation"]={k:rot[k] for k in ("axis","angle","origin")}
    J["elements"].append(e)
json.dump(J,open(O+"banana_plant.json","w"))
def turned(p,rot):
    if not rot: return p
    o=rot["origin"]; t=math.radians(rot["angle"]); co,si=math.cos(t),math.sin(t)
    x,y,z=[p[i]-o[i] for i in range(3)]
    if rot["axis"]=="z": x,y=x*co-y*si,x*si+y*co
    elif rot["axis"]=="x": y,z=y*co-z*si,y*si+z*co
    else: x,z=x*co+z*si,z*co-x*si
    return [x+o[0],y+o[1],z+o[2]]
S=Image.new("RGB",(520,620),(120,170,225)); h=72
pr=lambda p:(260+((p[0]-8)-(p[2]-8))*h/8, 420+((p[0]-8)+(p[2]-8))*h/16-(p[1]-8)*h/8)
Q=[]
for a,b,t,rot in els:
    (x0,y0,z0),(x1,y1,z1)=a,b; T=TEX[t]
    sides=[("up",(x0,y1,z0),(x1,y1,z0),(x0,y1,z1),1.05)]
    if t!="frond": sides+=[("south",(x0,y1,z1),(x1,y1,z1),(x0,y0,z1),.88),("east",(x1,y1,z1),(x1,y1,z0),(x1,y0,z1),.7)]
    for f,o,u,v,sh in sides:
        if t=="frond":
            tex=T.rotate(-{"east":0,"south":90,"west":180,"north":270}[rot["dir"]]); w=hh=32
        else:
            w,hh=[max(1,int(round(min(16,s)*2))) for s in uvsize(a,b,f)]; tex=T.crop((0,0,w,hh))
        col=ImageEnhance.Brightness(tex.convert("RGB")).enhance(sh); al=tex.getchannel("A")
        P=lambda i,j:turned([o[k]+(u[k]-o[k])*i/w+(v[k]-o[k])*j/hh for k in range(3)],rot)
        for j in range(hh):
            for i in range(w):
                if al.getpixel((i,j))<128: continue
                m=P(i+.5,j+.5); Q.append((m[0]+m[1]+m[2],[pr(P(i,j)),pr(P(i+1,j)),pr(P(i+1,j+1)),pr(P(i,j+1))],col.getpixel((i,j))))
D=ImageDraw.Draw(S)
for _,poly,col in sorted(Q,key=lambda q:q[0]): D.polygon(poly,fill=col)
S.save("sheets/banana.png")
