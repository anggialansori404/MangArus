from PIL import Image, ImageDraw, ImageFont
W,H=880,860
img=Image.new("RGB",(W,H),(32,33,36)); d=ImageDraw.Draw(img)
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250)
d.text((40,34),"Tentang MangArus — compact, app icon",font=font(FB,30),fill=TEXT)
x0,y0,x1,y1=40,88,840,800
d.rounded_rectangle([x0,y0,x1,y1],radius=44,fill=BG,outline=(70,71,74),width=3)
dx0,dy0,dx1,dy1=x0+48,y0+70,x1-48,y1-70
d.rounded_rectangle([dx0,dy0,dx1,dy1],radius=32,fill=(26,27,28))
# app icon rounded square: blue, white M, teal arrowhead
ix,iy,isize=dx0+32,dy0+32,96
d.rounded_rectangle([ix,iy,ix+isize,iy+isize],radius=26,fill=(11,87,208))
# M shape approx from v24 (viewport 500 -> scale)
def P(x,y): return (ix+x/500*isize, iy+y/500*isize)
d.polygon([P(132,362),P(132,148),P(190,148),P(250,254),P(310,148),P(368,148),P(368,362),P(310,362),P(310,238),P(250,336),P(190,238),P(190,362)],fill=(255,255,255))
# wave cut approx: blue sine band
import math
pts=[]
for x in range(120,381,10):
    pts.append(P(x,292+14*math.sin((x-120)/260*math.pi*2)))
pts2=[P(x,322+14*math.sin((x-120)/260*math.pi*2)) for x in range(380,119,-10)]
d.polygon(pts+pts2,fill=(11,87,208))
d.polygon([P(337,280),P(389,309),P(337,338)],fill=(94,196,182))
tx=ix+isize+24
d.text((tx,dy0+36),"MangArus",font=font(FB,40),fill=TEXT)
d.text((tx,dy0+88),"Meter kecepatan & pemakaian data",font=font(FR,24),fill=MUT)
chx=tx
for lab in ["v0.8.3","kanal debug"]:
    f=font(FB,21); w=d.textlength(lab,font=f)+30
    d.rounded_rectangle([chx,dy0+128,chx+w,dy0+166],radius=19,fill=CARD)
    d.text((chx+w/2,dy0+147),lab,font=f,fill=PRI,anchor="mm")
    chx+=w+10
y=dy0+196
d.line([dx0+32,y,dx1-32,y],fill=(48,49,52),width=2); y+=26
rows=[("Pengembang","Anggi Al Ansori (Kang Anggi)"),
("Implementasi","Android · Kotlin + Compose"),
("Server tes","Cloudflare speed test"),
("Repositori","github.com/anggialansori404/MangArus"),
("Pembaruan","OTA via GitHub Releases")]
for lab,val in rows:
    d.text((dx0+32,y),lab,font=font(FR,24),fill=MUT)
    d.text((dx1-32,y),val,font=font(FB,23),fill=TEXT,anchor="ra")
    y+=46
y+=8
d.rounded_rectangle([dx0+32,y,dx1-32,y+52],radius=18,fill=CARD)
d.text(((dx0+dx1)//2,y+26),"Data hanya tersimpan di perangkat ini.",font=font(FR,23),fill=MUT,anchor="mm")
d.text((dx1-32,dy1-34),"Tutup",font=font(FB,26),fill=PRI,anchor="ra")
img.save("/home/hatch/workspace/projects/active/mangarus/mockups/about-mockup-v2-compact-appicon.png")
print("saved")
