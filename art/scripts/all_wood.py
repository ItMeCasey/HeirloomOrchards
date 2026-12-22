# Block textures for the 10 wood sets. Run from art/.
from PIL import Image, ImageDraw
import random, os, zlib
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))
B="trees/pomegranate/hd/"
SRC={k:Image.open(B+k+".png").convert("RGB") for k in ("planks","stripped_log_side","log_top")}
def remap(src,dark,light,box=None):
    px=list(src.getdata()); L=[.3*r+.6*g+.1*b for r,g,b in px]; lo,hi=min(L),max(L)
    out=Image.new("RGB",src.size)
    out.putdata([tuple(int(a+(b-a)*(l-lo)/(hi-lo or 1)) for a,b in zip(dark,light)) for l in L]); return out
# set: bark dark, bark light, wood dark, wood light, bark style
SETS={
 "pomewood":   ("5c4034","a8826e","8a605a","d8a491","ridge"),
 "stonefruit": ("42201c","7c4438","743326","c06c50","plate"),
 "citrus":     ("75694a","b4a77c","a88a48","ead58a","smooth"),
 "nutwood":    ("2a1d16","60473a","46301f","8a684a","plate"),
 "orchardwood":("4a4526","8a8250","7a6a2e","bfa95c","gnarl"),
 "tropical":   ("5c3a1e","a87444","a8622a","e8a860","smooth"),
 "palm":       ("6e5630","b89c62","96804e","d8c48c","ring"),
 "maple":      ("5a5148","a2978a","b89468","f0dcb4","ridge"),
 "cinnamon":   ("4a1a0e","9a4c28","6a2012","a84430","peel"),
 "rubberwood": ("4c4a44","8c887c","7a6e5e","c0b29c","gnarl"),
}
def bark(style,dk,lt,seed):
    r=random.Random(seed); ramp=[tuple(int(a+(b-a)*t/4) for a,b in zip(dk,lt)) for t in range(5)]
    im=Image.new("RGB",(32,32),ramp[1])
    def put(x,y,t): im.putpixel((x%32,y%32),ramp[max(0,min(4,t))])
    if style in("ridge","gnarl","plate","smooth","peel"):
        cw={"ridge":2,"gnarl":4,"plate":6,"smooth":2,"peel":4}[style]
        for x0 in range(0,32,cw):
            y=r.randrange(32); end=y+32
            while y<end:
                n=min(end-y,{"ridge":r.randrange(4,11),"gnarl":r.randrange(8,16),"plate":r.randrange(6,11),
                             "smooth":r.randrange(2,5),"peel":r.randrange(10,20)}[style])
                t=r.choice([2,2,3] if style=="smooth" else [1,2,3])
                for j in range(n):
                    wob=int(round(1.5*__import__('math').sin((y+j)*6.283/16+x0))) if style=="gnarl" else 0
                    for i in range(cw):
                        v=t
                        if style in("gnarl","plate","peel") and (i==0 or j==0): v=0
                        elif style in("gnarl","plate","peel") and i==1: v=t+1
                        elif style=="ridge" and j==n-1: v=t-1
                        put(x0+i+wob,y+j,v)
                y+=n
        if style=="peel":
            for _ in range(7):
                x,y=r.randrange(32),r.randrange(32)
                for j in range(r.randrange(4,9)):
                    for i in range(2): put(x+i,y+j,4)
    else:  # palm rings
        for y in range(32):
            for x in range(32):
                k=(y+(x%8<4))%8
                put(x,y,0 if k==0 else 4 if k==1 else 2+(r.random()<.25)-(r.random()<.25))
    return im
def frame(im,col,w=3):
    d=ImageDraw.Draw(im)
    for i in range(w): d.rectangle([i,i,31-i,31-i],outline=col)
S=Image.new("RGBA",(10*110+10,len(SETS)*108),(100,100,100,255)); d=ImageDraw.Draw(S)
for row,(name,(bd,bl,wd,wl,style)) in enumerate(SETS.items()):
    bd,bl,wd,wl=map(c,(bd,bl,wd,wl)); seed=zlib.crc32(name.encode()); o=f"wood/{name}"; os.makedirs(o,exist_ok=True)
    T={}
    T["log_side"]=bark(style,bd,bl,seed)
    T["planks"]=remap(SRC["planks"],wd,wl)
    T["stripped_log_side"]=remap(SRC["stripped_log_side"],wd,wl)
    heart=remap(SRC["log_top"],wd,wl)
    top=T["log_side"].copy(); top.paste(heart.crop((4,4,28,28)),(4,4)); ImageDraw.Draw(top).rectangle([3,3,28,28],outline=bd); T["log_top"]=top
    st=T["stripped_log_side"].copy(); st.paste(heart.crop((4,4,28,28)),(4,4)); ImageDraw.Draw(st).rectangle([3,3,28,28],outline=wd); T["stripped_log_top"]=st
    for part in ("door_top","door_bottom","trapdoor"):
        im=T["planks"].rotate(90) if part!="trapdoor" else T["planks"].copy()
        frame(im,wd); dr=ImageDraw.Draw(im)
        if part=="door_top":
            for x in (7,18):
                for y in (7,18): dr.rectangle([x-1,y-1,x+7,y+7],fill=wd); dr.rectangle([x,y,x+6,y+6],fill=(0,0,0))
        elif part=="door_bottom":
            dr.rectangle([7,6,24,25],outline=wd,width=2); dr.rectangle([25,1,27,4],fill=(70,70,76))
        else:
            for x in (6,18):
                for y in (6,18): dr.rectangle([x,y,x+7,y+7],fill=(0,0,0),outline=wd,width=2)
        im=im.convert("RGBA")
        if part!="door_bottom":
            p=im.load()
            for y in range(32):
                for x in range(32):
                    if p[x,y][:3]==(0,0,0): p[x,y]=(0,0,0,0)
        T[part]=im
    if name=="pomewood":   # the approved pomegranate wood, shared with apple and pear
        for n in ("log_side","log_top","planks","stripped_log_side"): T[n]=Image.open(B+n+".png").convert("RGB")
        st=T["stripped_log_side"].copy(); st.paste(T["log_top"].crop((4,4,28,28)),(4,4)); T["stripped_log_top"]=st
        for part in ("door_top","door_bottom","trapdoor"): pass
    anc=bark("gnarl",tuple(int(v*.7) for v in bd),tuple(int(v*.9) for v in bl),seed+1); r=random.Random(seed)
    for _ in range(9):
        x,y=r.randrange(32),r.randrange(32)
        for _ in range(22):
            x=(x+r.randrange(-1,2))%32; y=(y+r.randrange(-1,2))%32; anc.putpixel((x,y),r.choice([(70,104,40),(96,132,48),(58,86,34)]))
    ImageDraw.Draw(anc).ellipse([12,11,20,23],fill=(28,18,12),outline=tuple(int(v*.6) for v in bd))
    T["ancient_bark"]=anc
    y=row*108; d.text((4,y+98),name,fill="white")
    for k,(n,im) in enumerate(T.items()):
        im.save(f"{o}/{n}.png"); S.alpha_composite(im.convert("RGBA").resize((96,96),0),(k*110+6,y+2))
        if row==0: d.text((k*110+6,y+98+0),"" ,fill="white")
S=S.crop((0,0,9*110+6,len(SETS)*108)); S.save("sheets/wood_blocks.png")
