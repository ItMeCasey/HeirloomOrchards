from PIL import Image, ImageDraw, ImageEnhance
import random
def L(p): return Image.open(p).convert("RGBA")
leaves,bloom=L("leaves.png"),L("leaves_blossom.png")
T=dict(log=L("log_side.png"),top=L("log_top.png"),leaf=leaves,bloom=bloom)
ripe,un=L("fruit_ripe.png"),L("fruit_unripe.png")
H=32; W,Ht=720,760
def face(tex,o,u,v,shade,S):
    t=ImageEnhance.Brightness(tex.convert("RGB")).enhance(shade).convert("RGBA"); t.putalpha(tex.getchannel("A"))
    tp=t.load(); d=ImageDraw.Draw(S)
    tw,th=t.size
    for j in range(th):
        for i in range(tw):
            if not tp[i,j][3]: continue
            P=lambda a,b:(o[0]+u[0]*a/tw+v[0]*b/th, o[1]+u[1]*a/tw+v[1]*b/th)
            d.polygon([P(i,j),P(i+1,j),P(i+1,j+1),P(i,j+1)],fill=tp[i,j])
def proj(x,y,z): return (W/2+(x-z)*2*H, Ht-170+(x+z)*H-y*2*H)
import json
MODELS={k:(json.load(open(f"model/pomegranate_{k}.json"))["elements"],L(f"model/pomegranate_{k}.png")) for k in ("ripe","unripe")}
def draw_fruit(kind,bx,by,bz,S,pr):
    els,A=MODELS[kind]
    def crop(f): u=f["uv"]; return A.crop(tuple(int(v*2) for v in u))
    sub=lambda a,b:(a[0]-b[0],a[1]-b[1]); faces=[]
    for e in els:
        (x0,y0,z0),(x1,y1,z1)=[[v/16 for v in e[k]] for k in ("from","to")]
        P=lambda x,y,z: pr(bx-.5+x,by+y,bz-.5+z)
        mx,my,mz=(x0+x1)/2,(y0+y1)/2,(z0+z1)/2
        faces+=[(mx+y1+mz,e,"up",P(x0,y1,z0),P(x1,y1,z0),P(x0,y1,z1),1.1),
                (mx+my+z1,e,"south",P(x0,y1,z1),P(x1,y1,z1),P(x0,y0,z1),.92),
                (x1+my+mz,e,"east",P(x1,y1,z1),P(x1,y1,z0),P(x1,y0,z1),.72)]
    for _,e,name,o,ux,vx,sh in sorted(faces,key=lambda q:q[0]):
        face(crop(e["faces"][name]),o,sub(ux,o),sub(vx,o),sh,S)
blocks={(0,y,0):"log" for y in range(4)}
for x,y,z in [(-2,3,0),(-1,3,0),(-1,3,-1),(0,3,-1),(1,3,0),(0,3,1),(0,3,-2),(2,3,-1),(1,3,-1),(-1,4,0),(0,4,0),(0,4,-1),(1,4,0),(-1,4,-1),(0,4,1),(1,4,-1),(0,5,0),(0,5,-1),(-2,3,-1),(-1,3,1)]:
    blocks.setdefault((x,y,z),"bloom" if random.Random(x*31+y*7+z*13).random()<0.3 else "leaf")
fruit=[((-2,2,0),ripe),((-1,2,1),ripe),((0,2,1),un),((1,2,0),ripe),((2,2,-1),un),((-1,2,0),un)]
S=Image.new("RGBA",(W,Ht),(130,180,235,255))
grass=Image.new("RGBA",(32,32)); g=random.Random(1)
for i in range(32):
    for j in range(32): grass.putpixel((i,j),g.choice([(92,142,56,255),(104,156,62,255),(84,130,52,255)]))
for x in range(-3,4):
    for z in range(-3,4): face(grass,proj(x-.5,0,z-.5),(2*H,H),(-2*H,H),1.0,S)
things=[(x+y+z,x,y,z,k) for (x,y,z),k in blocks.items()]+[(x+y+z+.2,x,y,z,im) for (x,y,z),im in fruit]
for _,x,y,z,k in sorted(things,key=lambda t:t[0]):
    if not isinstance(k,str):
        draw_fruit("ripe" if k is ripe else "unripe",x,y,z,S,proj); continue
    face(T["top" if k=="log" else k],proj(x-.5,y+1,z-.5),(2*H,H),(-2*H,H),1.15 if k!="log" else 1.0,S)
    face(T[k],proj(x-.5,y+1,z+.5),(2*H,H),(0,2*H),0.9,S)
    face(T[k],proj(x+.5,y+1,z+.5),(2*H,-H),(0,2*H),0.7,S)
S.save("preview_blocks.png")
C=Image.new("RGBA",(720,360),(130,180,235,255))
def close(cx,cy):
    h=110
    return lambda x,y,z:(cx+(x-z)*2*h, cy+(x+z)*h-(y-.5)*2*h)
draw_fruit("ripe",0,0,0,C,close(220,190)); draw_fruit("unripe",0,0,0,C,close(500,190))
C.save("fruit_closeup.png")
