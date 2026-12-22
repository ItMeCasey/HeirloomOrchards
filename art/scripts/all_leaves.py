# Seamless 32px leaf and blossom textures for every tree. Run from art/.
from PIL import Image, ImageDraw
import random, os, zlib
def c(h): return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
SHAPES={
 "pointed":["..LL...",".LLLLb.","bbmmmLb",".bbbbb.","..bb..."],
 "narrow": ["LLL.....","bmmmLLL.","..bbmmLb","....bbbb"],
 "round":  [".LL.","LLLb","bmmb",".bb."],
 "broad":  ["...LLL...",".LLLLLLb.","LLmLLLLLb","mmmmmmmmb","bbmbbbbbb",".bbbbbbb.","...bbb..."],
 "comp":   ["LL..LL..","bLb.bLb.","mmmmmmmm",".bLb.bLb","..bb..bb"],
 "maple":  ["...L...",".L.L.L.",".LLmLL.","LLmmmbb",".bbmbb.","..b.b.."],
 "frond":  ["LL..........","bmLL........",".bbmLL......","..b.bmLL....","..b..bbmLL..","......b.bmLL",".........bbm"],
}
G={ # shadow, body, light for three depth tones are derived from these five steps
 "deep":["0f3d1c","1c5c24","2c7a2a","479c2e","72c23a"],
 "lime":["1f4d14","39701a","57931f","7cb52a","a8d63c"],
 "olive":["34432c","50633f","718257","94a274","b9c296"],
 "blue":["11382f","1c5545","2b745a","43946b","67b483"],
 "warm":["35430f","536616","77891f","9dae2c","c6d048"],
 "maple":["5c1a0c","8c2e10","bd4a14","e0731c","f4a42c"],
 "bronze":["2b4018","46601f","668026","8f8a2e","c2783a"],
}
T={ # tree: shape, greens, blossom petal, blossom centre
 "apple":("pointed","deep","f6d6de","f2c230"),"pear":("pointed","lime","ffffff","c8a020"),
 "plum":("pointed","bronze","f4eefa","d9a82c"),"peach":("narrow","lime","f08cb0","a8285c"),
 "apricot":("round","warm","fbe3e8","e08a30"),"cherry":("pointed","deep","f7b9cf","c94a70"),
 "orange":("pointed","blue","ffffff","f0b020"),"lemon":("pointed","lime","fbf6ea","e8c020"),
 "lime":("round","deep","ffffff","c8d830"),"grapefruit":("broad","blue","fdf7e8","e8a828"),
 "fig":("maple","deep","b8c860","7a3a6a"),"persimmon":("broad","warm","f2e9b0","b8862c"),
 "mulberry":("broad","deep","c9d77a","6a2c6a"),"olive":("narrow","olive","f4f1cf","c8b860"),
 "avocado":("broad","blue","d8e07a","8a9a2a"),"mango":("narrow","deep","f0c878","c05a30"),
 "coconut":("frond","lime","f4e8a8","b8902c"),"date":("frond","olive","efd990","a87828"),
 "walnut":("comp","warm","cdd070","6a5020"),"almond":("narrow","lime","ffe8ee","d0506a"),
 "hazelnut":("round","warm","e8c860","a86a28"),"pecan":("comp","deep","c8c468","7a5a24"),
 "chestnut":("narrow","warm","f4e6b0","c09a40"),"pistachio":("round","olive","d89a8a","8a3a34"),
 "cacao":("broad","bronze","f2d0c8","b04858"),"coffee":("pointed","blue","ffffff","e8d890"),
 "cinnamon":("pointed","bronze","eee8c0","b06828"),"maple":("maple","maple","f0d040","a83018"),
 "rubber":("broad","blue","ece8b0","9a8a30"),"carob":("round","deep","c85a48","701c20"),
}
def leaves(tree,shape,pal):
    r=random.Random(zlib.crc32(tree.encode()))
    ramp=[c(h) for h in G[pal]]; im=Image.new("RGBA",(32,32),(0,0,0,0)); S=SHAPES[shape]
    w=max(map(len,S)); step=max(4,int((w*len(S))**.5))
    for tone,extra in ((0,0),(1,1),(2,4)):
        dk,md,lt=ramp[tone],ramp[tone+1],ramp[tone+2]; st=step+extra
        for gy in range(0,32,st):
            for gx in range(0,32,st):
                x,y=gx+r.randrange(st),gy+r.randrange(st)
                rows=S[::-1] if r.random()<.5 else S; fx=r.random()<.5; turn=r.random()<.5 and shape!='frond'
                if shape=='frond': rows=S
                for j,row in enumerate(rows):
                    for i,ch in enumerate(row[::-1] if fx else row):
                        if ch=='.': continue
                        u,v=(j,i) if turn else (i,j)
                        im.putpixel(((x+u)%32,(y+v)%32),{'L':lt,'b':md,'m':dk}[ch])
    return im
def blossom(base,tree,petal,centre):
    r=random.Random(zlib.crc32(tree.encode())+1); im=base.copy()
    p=c(petal); s=tuple(int(v*.72) for v in p[:3])+(255,); m=c(centre)
    for x,y in ((5,5),(22,11),(29,28),(12,22)):
        x+=r.randrange(-2,3); y+=r.randrange(-2,3)
        for j,row in enumerate([".pp.pp.","ppppppp","sppcpps",".pcccp.","sppcpps","ppsspps",".ss.ss."]):
            for i,ch in enumerate(row):
                if ch!='.': im.putpixel(((x+i)%32,(y+j)%32),{'p':p,'s':s,'c':m}[ch])
    return im
S=Image.new("RGBA",(8*200,4*118),(100,160,220,255)); d=ImageDraw.Draw(S); k=0
for tree,(sh,pal,pe,ce) in T.items():
    a=leaves(tree,sh,pal); b=blossom(a,tree,pe,ce); os.makedirs(f"trees/{tree}",exist_ok=True)
    a.save(f"trees/{tree}/leaves.png"); b.save(f"trees/{tree}/leaves_blossom.png")
    x,y=(k%8)*200,(k//8)*118; k+=1
    S.alpha_composite(a.resize((96,96),0),(x+2,y+2)); S.alpha_composite(b.resize((96,96),0),(x+100,y+2))
    d.text((x+6,y+102),tree,fill="white")
os.makedirs("sheets",exist_ok=True); S.save("sheets/leaves.png")
