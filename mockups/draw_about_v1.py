from PIL import Image, ImageDraw, ImageFont
W,H=880,1100
img=Image.new("RGB",(W,H),(32,33,36)); d=ImageDraw.Draw(img)
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); PRIC=(8,66,160)
d.text((40,34),"Tentang MangArus — dialog ala MangDrive",font=font(FB,30),fill=TEXT)
x0,y0,x1,y1=40,88,840,1040
d.rounded_rectangle([x0,y0,x1,y1],radius=44,fill=BG,outline=(70,71,74),width=3)
# dialog card
dx0,dy0,dx1,dy1=x0+36,y0+60,x1-36,y1-60
d.rounded_rectangle([dx0,dy0,dx1,dy1],radius=36,fill=(26,27,28))
# icon double ring
cx,cy=dx0+92,dy0+100
d.ellipse([cx-62,cy-62,cx+62,cy+62],fill=PRIC)
d.ellipse([cx-50,cy-50,cx+50,cy+50],fill=(255,255,255))
d.polygon([(cx-26,cy-8),(cx+2,cy-8),(cx-12,cy-34)],fill=(11,87,208))
d.polygon([(cx+2,cy+8),(cx+30,cy+8),(cx+16,cy+34)],fill=(11,87,208))
tx=dx0+182
d.text((tx,dy0+44),"MangArus",font=font(FB,44),fill=TEXT)
d.text((tx,dy0+102),"Meter kecepatan & pemakaian data",font=font(FR,25),fill=MUT)
# chips
chx=tx
for lab in ["v0.8.3","kanal debug"]:
    f=font(FB,23); w=d.textlength(lab,font=f)+36
    d.rounded_rectangle([chx,dy0+150,chx+w,dy0+196],radius=23,fill=CARD)
    d.text((chx+w/2,dy0+173),lab,font=f,fill=PRI,anchor="mm")
    chx+=w+12
y=dy0+240
d.line([dx0+36,y,dx1-36,y],fill=(48,49,52),width=2); y+=34
rows=[("Pengembang","Anggi Al Ansori (Kang Anggi)"),
("Implementasi","Android · Kotlin + Compose"),
("Server tes","Cloudflare speed test"),
("Repositori","github.com/anggialansori404/MangArus"),
("Pembaruan","OTA via GitHub Releases")]
for lab,val in rows:
    d.text((dx0+36,y),lab,font=font(FR,26),fill=MUT)
    d.text((dx1-36,y),val,font=font(FB,25),fill=TEXT,anchor="ra")
    y+=62
y+=16
d.rounded_rectangle([dx0+36,y,dx1-36,y+92],radius=24,fill=CARD)
d.text(((dx0+dx1)//2,y+28),"Data pemakaian & riwayat tes hanya",font=font(FR,25),fill=MUT,anchor="mm")
d.text(((dx0+dx1)//2,y+62),"tersimpan di perangkat ini.",font=font(FR,25),fill=MUT,anchor="mm")
d.text((dx1-36,dy1-40),"Tutup",font=font(FB,28),fill=PRI,anchor="ra")
img.save("/home/hatch/workspace/projects/active/mangarus/mockups/about-mockup-v1-mangdrive-style.png")
print("saved")
