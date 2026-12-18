from PIL import Image, ImageDraw, ImageFont
W,H=2540,1420
img=Image.new("RGB",(W,H),(32,33,36)); d=ImageDraw.Draw(img)
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); PRIC=(8,66,160); TEAL=(127,200,188); GREEN=(129,201,149); BLUE=(11,87,208)

def header(x0,x1,y,title,subtitle,chip,color):
    d.text((x0+36,y),title,font=font(FB,58),fill=TEXT)
    f=font(FB,25); w=d.textlength(chip,font=f)+52
    d.rounded_rectangle([x1-36-w,y+10,x1-36,y+62],radius=26,fill=CARD)
    d.ellipse([x1-36-w+18,y+28,x1-36-w+34,y+44],fill=color)
    d.text((x1-36-w+46,y+36),chip,font=f,fill=TEXT,anchor="lm")
    y+=76
    d.text((x0+36,y),subtitle,font=font(FR,28),fill=MUT); y+=52
    d.line([x0+36,y,x1-36,y],fill=(48,49,52),width=2)
    return y+36

def frame(px,label):
    d.text((px,34),label,font=font(FB,32),fill=TEXT)
    x0,y0,x1,y1=px,88,px+800,1360
    d.rounded_rectangle([x0,y0,x1,y1],radius=44,fill=BG,outline=(70,71,74),width=3)
    d.text((x0+36,y0+28),"09.47  ▼ 0,0",font=font(FR,25),fill=MUT)
    d.text((x1-36,y0+28),"▂▄▆ ⌁ 86%",font=font(FR,25),fill=MUT,anchor="ra")
    return x0,y0,x1

# Pantau existing
x0,y0,x1=frame(40,"1 · Pantau (existing + header baru)")
y=header(x0,x1,y0+96,"MangArus","Kecepatan + pemakaian hari ini","Meter aktif",GREEN)
d.text((x0+36,y),"Kecepatan sekarang",font=font(FR,28),fill=MUT); y+=44
d.text((x0+36,y),"0,0",font=font(FR,120),fill=TEXT)
d.text((x0+252,y+80),"Mbps",font=font(FR,30),fill=MUT); y+=158
d.text((x0+36,y),"Turun · Naik 0,0 Mbps · Status bar: ▼ 0,0 Mbps",font=font(FR,26),fill=PRI); y+=70
pts=[(x0+36+i*18,y+40-((i*37)%50)) for i in range(40)]
d.line(pts,fill=PRI,width=3); y+=110
for col,t,sub in [(BLUE,"Wi-Fi hari ini","1,3 GB"),((0,105,92),"Data seluler hari ini","23,6 MB"),(CARD,"Kuota data seluler","Belum diatur — ketuk untuk mengatur")]:
    d.ellipse([x0+36,y,x0+116,y+80],fill=col)
    d.text((x0+140,y+6),t,font=font(FR,32),fill=TEXT)
    d.text((x0+140,y+48),sub,font=font(FR,26),fill=MUT); y+=116
d.rounded_rectangle([x0+36,y+10,x1-36,y+110],radius=50,fill=CARD)
d.text(((x0+x1)/2,y+60),"◔  Tes kecepatan",font=font(FB,32),fill=PRI,anchor="mm")

# Riwayat existing
x0,y0,x1=frame(880,"2 · Riwayat (existing + header baru)")
y=header(x0,x1,y0+96,"Riwayat","Wi-Fi + data seluler per hari","7 hari",PRI)
for i,(lab,sel) in enumerate([("Harian",True),("Per aplikasi",False)]):
    cx=x0+36+i*230
    d.rounded_rectangle([cx,y,cx+210,y+64],radius=16,fill=BLUE if sel else BG,outline=None if sel else (70,71,74),width=2)
    d.text((cx+105,y+32),lab,font=font(FB,27),fill=TEXT if sel else MUT,anchor="mm")
y+=120
d.text((x1-160,y-40),"9,6 GB",font=font(FR,26),fill=MUT)
pts=[(x0+60+i*105,y+180-((i*i*23)%260)) for i in range(7)]
d.line(pts,fill=PRI,width=4)
pts2=[(x0+60+i*105,y+300-((i*61)%220)) for i in range(7)]
d.line(pts2,fill=TEAL,width=4); y+=360
for i,lab in enumerate(["Sab","Min","Sen","Sel","Rab","Kam","Jum"]):
    d.text((x0+60+i*105,y),lab,font=font(FR,25),fill=MUT,anchor="mm")
y+=56
d.text((x0+36,y),"● Wi-Fi   ● Data seluler",font=font(FR,26),fill=MUT)
d.text((x1-36,y),"total 46,1 GB",font=font(FR,26),fill=MUT,anchor="ra"); y+=70
d.text((x0+36,y),"Aplikasi terboros hari ini",font=font(FB,32),fill=TEXT); y+=64
for init,name,val,frac in [("W","WhatsApp","393 MB",1.0),("S","Speedtest","325 MB",0.83),("F","Facebook","84,0 MB",0.21)]:
    d.ellipse([x0+36,y,x0+116,y+80],fill=CARD)
    d.text((x0+76,y+40),init,font=font(FR,30),fill=MUT,anchor="mm")
    d.text((x0+140,y+4),name,font=font(FR,32),fill=TEXT)
    d.text((x1-36,y+4),val,font=font(FR,30),fill=TEXT,anchor="ra")
    d.line([x0+140,y+62,x1-36,y+62],fill=(48,49,52),width=5)
    d.line([x0+140,y+62,x0+140+(x1-36-x0-140)*frac,y+62],fill=PRI,width=5)
    y+=112

# Pengaturan existing (header only; cards = v3 approved separately)
x0,y0,x1=frame(1720,"3 · Pengaturan (existing + header baru)")
y=header(x0,x1,y0+96,"Pengaturan","Meter, kuota, tema, dan izin","v0.6.2",PRI)
d.text((x0+36,y),"Meter",font=font(FB,28),fill=PRI); y+=60
for t,sub in [("Meter aktif","Jalankan layanan latar pemantau kecepatan"),("Angka di status bar","Indikator dinamis: arah dominan")]:
    d.text((x0+36,y),t,font=font(FR,32),fill=TEXT)
    d.rounded_rectangle([x1-150,y,x1-36,y+62],radius=31,fill=PRI)
    d.ellipse([x1-104,y+8,x1-58,y+54],fill=PRIC)
    d.text((x0+36,y+48),sub,font=font(FR,25),fill=MUT); y+=128
    d.line([x0+36,y-18,x1-36,y-18],fill=(48,49,52),width=2)
d.text((x0+36,y),"Ukuran angka",font=font(FR,32),fill=TEXT); y+=58
cx=x0+36
for lab,sel in [("Kecil",False),("Sedang",False),("Besar",True)]:
    w=d.textlength(lab,font=font(FR,27))+52
    d.rounded_rectangle([cx,y,cx+w,y+64],radius=16,fill=BLUE if sel else BG,outline=None if sel else (70,71,74),width=2)
    d.text((cx+w/2,y+32),lab,font=font(FR,27),fill=TEXT if sel else MUT,anchor="mm"); cx+=w+18
y+=96
d.text((x0+36,y),"Satuan angka",font=font(FR,32),fill=TEXT); y+=58
cx=x0+36
for lab,sel in [("Mbps",True),("MB/s",False),("KB/s",False),("Kbps",False)]:
    w=d.textlength(lab,font=font(FR,27))+52
    d.rounded_rectangle([cx,y,cx+w,y+64],radius=16,fill=BLUE if sel else BG,outline=None if sel else (70,71,74),width=2)
    d.text((cx+w/2,y+32),lab,font=font(FR,27),fill=TEXT if sel else MUT,anchor="mm"); cx+=w+18

img.save("/home/hatch/workspace/projects/active/mangarus/mockups/header-mockup-v3-existing-screens.png")
print("saved")
