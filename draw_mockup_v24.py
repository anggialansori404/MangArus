#!/usr/bin/env python3
"""MangArus v23 - professional icon sheet: construction, clearspace, sizes, mono."""
import math
from PIL import Image, ImageDraw, ImageFont
F="/usr/share/fonts/truetype/noto/"
def font(n,s): return ImageFont.truetype(F+n,s)
SEMI="NotoSans-SemiBold.ttf"; MED="NotoSans-Medium.ttf"; REG="NotoSans-Regular.ttf"
INK=(227,227,227); MUT=(154,160,166)
BLUE=(11,87,208); WHITE=(255,255,255); TEAL=(94,196,182); DARK=(30,31,32); LBLUE=(168,199,250)
S=420; SS=4

def mark(bg=BLUE,mcol=WHITE,accent=TEAL,arrow=True):
    W=S*SS; img=Image.new("RGB",(W,W),(0,0,0)); d=ImageDraw.Draw(img,"RGBA")
    def sc(v): return v*SS
    d.rounded_rectangle([0,0,W,W],radius=sc(96),fill=bg)
    # construction: M on 8-unit grid, inset 92 (adaptive safe zone)
    x0,x1,top,bottom,stem=92,S-92,108,322,58
    cx=S//2
    d.polygon([(sc(x0),sc(bottom)),(sc(x0),sc(top)),(sc(x0+stem),sc(top)),
               (sc(cx),sc(214)),(sc(x1-stem),sc(top)),(sc(x1),sc(top)),
               (sc(x1),sc(bottom)),(sc(x1-stem),sc(bottom)),(sc(x1-stem),sc(198)),
               (sc(cx),sc(296)),(sc(x0+stem),sc(198)),(sc(x0+stem),sc(bottom))],fill=mcol)
    # current wave: single sine, amplitude 15, band 30, centred 57% height
    def wave_pts(t0,t1,n=90):
        pts=[]
        for i in range(n+1):
            tt=t0+(t1-t0)*i/n
            x=70+(S-140)*tt
            y=S*0.57+15*math.sin(tt*math.pi*2.5)
            pts.append((sc(x),sc(y)))
        return pts
    pts=wave_pts(0,1)
    d.polygon(pts+[(x,y+sc(30)) for x,y in reversed(pts)],fill=bg)
    if arrow:
        # accent segment + arrowhead, flush with band
        pts2=wave_pts(0.80,0.965,40)
        d.polygon([(x,y+sc(7)) for x,y in pts2]+[(x,y+sc(23)) for x,y in reversed(pts2)],fill=accent)
        ex=S-86; ey=S*0.57+15*math.sin(math.pi*2.5)
        # complete arrowhead drawn on top, blue keyline separates it from the white stem
        head=[(sc(ex-40),sc(ey-20)),(sc(ex+22),sc(ey+15)),(sc(ex-40),sc(ey+50))]
        d.polygon(head,fill=accent,outline=bg,width=sc(7))
    return img.resize((S,S),Image.LANCZOS)

def paste_rounded(sheet,im,x,y,radius=96):
    mask=Image.new("L",im.size,0); md=ImageDraw.Draw(mask)
    md.rounded_rectangle([0,0,im.size[0],im.size[1]],radius=radius,fill=255)
    sheet.paste(im,(x,y),mask)

SW,SH=2400,1580
sheet=Image.new("RGB",(SW,SH),(24,26,28)); sd=ImageDraw.Draw(sheet,"RGBA")
sd.text((64,52),"MangArus — app icon",font=font(SEMI,52),fill=INK)
sd.text((64,122),"M terpotong arus · konstruksi grid · adaptive safe zone",font=font(REG,32),fill=MUT)

# final large
final=mark()
paste_rounded(sheet,final.resize((640,640),Image.LANCZOS),64,210,146)
sd.text((64,884),"Final",font=font(SEMI,34),fill=INK)
sd.text((64,934),"Biru #0B57D0 · putih · aksen teal hanya di ujung arus.",font=font(REG,29),fill=MUT)

# construction grid
gx,gy,gs=820,210,640
cons=mark().resize((gs,gs),Image.LANCZOS)
paste_rounded(sheet,cons,gx,gy,146)
for i in range(9):
    p=gx+gs*i//8
    sd.line([p,gy,p,gy+gs],fill=(255,255,255,70),width=2)
    p=gy+gs*i//8
    sd.line([gx,p,gx+gs,p],fill=(255,255,255,70),width=2)
# safe zone circle
sd.ellipse([gx+gs*0.16,gy+gs*0.16,gx+gs*0.84,gy+gs*0.84],outline=(255,213,79),width=4)
sd.text((gx,884),"Konstruksi",font=font(SEMI,34),fill=INK)
sd.text((gx,934),"Grid 8 unit · lingkaran kuning = adaptive safe zone.",font=font(REG,29),fill=MUT)

# rationale column
rx=1560
sd.text((rx,210),"Rasional",font=font(SEMI,40),fill=INK)
lines=[
 ("M = Mang","Bentuk huruf, bukan simbol generik."),
 ("Arus memotong M","Satu gelombang negatif melintasi huruf,",
 ),
 ("","keluar sebagai mata panah teal: lalu lintas"),
 ("","yang bergerak, arah dominan."),
 ("Satu aksen","Teal hanya di ujung arus. Sisanya biru-putih,"),
 ("","tahan tema terang/gelap dan tint monokrom."),
 ("Tanpa gauge/panah generik","Tidak meniru ikon net-meter yang ada."),
]
yy=286
for a,b in lines:
    if a: sd.text((rx,yy),a,font=font(MED,32),fill=INK); yy+=46
    if b: sd.text((rx,yy),b,font=font(REG,29),fill=MUT); yy+=44
    yy+=10

# size ramp + variants bottom
sd.text((64,1060),"Uji ukuran",font=font(SEMI,36),fill=INK)
x=64
for size in (192,128,96,64,48,32):
    im=final.resize((size,size),Image.LANCZOS)
    paste_rounded(sheet,im,x,1130+192-size,max(8,size*96//420))
    sd.text((x+size//2,1352),str(size),font=font(REG,26),fill=MUT,anchor="ma")
    x+=size+44
sd.text((x+30,1060),"Varian",font=font(SEMI,36),fill=INK)
variants=[("Gelap",mark(DARK,LBLUE,TEAL)),("Monokrom",mark((20,20,20),WHITE,WHITE)),
          ("Tanpa panah",mark(BLUE,WHITE,TEAL,arrow=False))]
vx=x+30
for lab,im in variants:
    paste_rounded(sheet,im.resize((192,192),Image.LANCZOS),vx,1130,44)
    sd.text((vx+96,1352),lab,font=font(REG,26),fill=MUT,anchor="ma")
    vx+=236
out="/home/hatch/workspace/your_files/laju-speedtest-mockups/mangarus-mockup-v24-icon-arrow-fixed-sheet.png"
sheet.save(out)
print(out,sheet.size)
