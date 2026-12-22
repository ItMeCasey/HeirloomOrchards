from PIL import Image
import json, random, colorsys, sys
r=random.Random(4)
def col(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
RAMP=[col(c) for c in ("4e0b1c","76101f","9c1626","c0222c","da3a35","f06a4e")]
def body(light, bulge=True):
    im=Image.new("RGBA",(12,12))
    for y in range(12):
        for x in range(12):
            d=((x-3.5)**2+(y-3.5)**2)**.5
            i=light-int(d/3.4)+(r.random()<.10)-(r.random()<.10)
            if x in(0,11) or y in(0,11): i-=1
            im.putpixel((x,y),RAMP[max(0,min(5,i))])
    return im
A=Image.new("RGBA",(32,32))
A.paste(body(4),(0,0)); A.paste(body(5),(12,0)); A.paste(body(2),(0,12))
d=[col(c) for c in ("8c1c24","b8303a","d9653f","e8955a")]
for y in range(6):
    for x in range(6): A.putpixel((12+x,12+y),d[r.randrange(1,4) if y<3 else r.randrange(0,2)])
for y in range(8):
    for x in range(2): A.putpixel((18+x,12+y),col("6b4a2a") if x else col("8a6436"))
for y in range(4):
    for x in range(8): A.putpixel((20+x,12+y),r.choice([col("5d8a24"),col("7cae30"),col("9ac83c")]))
A.save("model/pomegranate_ripe.png")
U=A.copy(); p=U.load()
for y in range(32):
    for x in range(32):
        R,G,B,a=p[x,y]; h,l,s=colorsys.rgb_to_hls(R/255,G/255,B/255)
        if a and (h<.08 or h>.85): p[x,y]=tuple(int(c*255) for c in colorsys.hls_to_rgb(.21,min(1,l*1.35),s*.6))+(a,)
U.save("model/pomegranate_unripe.png")
def uv(x,y,w,h): return {"uv":[x/2,y/2,(x+w)/2,(y+h)/2],"texture":"#fruit"}
def cube(a,b,side,top,bot):
    f={k:uv(*side) for k in ("north","south","east","west")}; f["up"]=uv(*top); f["down"]=uv(*bot)
    return {"from":a,"to":b,"faces":f}
B,T,D,C,S,L=(0,0,12,12),(12,0,12,12),(0,12,12,12),(12,12,6,6),(18,12,2,8),(20,12,8,4)
def ball(a,b):
    w,h,d=[int((b[i]-a[i])*2) for i in range(3)]
    fc={k:uv(0,0,min(12,w if k in("north","south") else d),min(12,h)) for k in ("north","south","east","west")}
    fc["up"]=uv(12,0,min(12,w),min(12,d)); fc["down"]=uv(0,12,min(12,w),min(12,d))
    for v in fc.values(): v["uv"]=[min(c,16) for c in v["uv"]]
    return {"from":a,"to":b,"faces":fc}
els=[ball([5,6,5],[11,12,11]),ball([4.5,7,5.5],[11.5,11,10.5]),ball([5.5,7,4.5],[10.5,11,11.5]),
     ball([6,12,6],[10,12.5,10]),
     cube([6.5,4.5,6.5],[9.5,6,9.5],C,C,C),
     cube([6,3.5,6],[7.5,5,7.5],C,C,C),cube([8.5,3.5,8.5],[10,5,10],C,C,C),
     cube([8.5,3.5,6],[10,5,7.5],C,C,C),cube([6,3.5,8.5],[7.5,5,10],C,C,C),
     cube([7.5,12.5,7.5],[8.5,16,8.5],S,(18,12,2,2),(18,12,2,2)),
     cube([8.5,13,7],[12.5,13.5,9],L,L,L)]
for stage in ("ripe","unripe"):
    json.dump({"textures":{"fruit":f"heirloomorchards:block/pomegranate_{stage}","particle":f"heirloomorchards:block/pomegranate_{stage}"},"elements":els},open(f"model/pomegranate_{stage}.json","w"),indent=1)
