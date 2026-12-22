from PIL import Image, ImageDraw, ImageFont
import math, random
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); PRIC=(8,66,160); TEAL=(127,200,188); GREEN=(129,201,149)
PW,PH=560,1180
img=Image.new("RGB",(PW*3+80,PH+120),(32,33,36)); d=ImageDraw.Draw(img)
titles=["A — Gauge Klasik","B — Angka + Trace","C — Panel Padet"]
for i,t in enumerate(titles):
    d.text((40+i*(PW+0)+ (PW//2 if i==0 else 0),30),t,font=font(FB,30),fill=TEXT,anchor="ma" if i==0 else "la")
    if i>0:
        d.text((40+i*PW+PW//2,30),t,font=font(FB,30),fill=TEXT,anchor="ma")

def panel(i):
    x0=40+i*PW; y0=90; x1=x0+PW-24; y1=y0+PH
    d.rounded_rectangle([x0,y0,x1,y1],radius=40,fill=BG,outline=(70,71,74),width=3)
    return x0,y0,x1,y1

def header(x0,y0,x1):
    d.text((x0+28,y0+24),"22.25  ▼ 4,8",font=font(FR,21),fill=MUT)
    d.text((x1-28,y0+24),"▂▄▆ ⌁ 88%",font=font(FR,21),fill=MUT,anchor="ra")
    y=y0+74
    d.text((x0+28,y),"Tes kecepatan",font=font(FB,38),fill=TEXT)
    f=font(FB,20); w=d.textlength("Cloudflare",font=f)+42
    d.rounded_rectangle([x1-28-w,y+4,x1-28,y+46],radius=21,fill=CARD)
    d.ellipse([x1-28-w+14,y+19,x1-28-w+28,y+33],fill=PRI)
    d.text((x1-28-w+38,y+25),"Cloudflare",font=f,fill=TEXT,anchor="lm")
    y+=56
    d.text((x0+28,y),"Wi-Fi · IP 36.85.xxx.xxx",font=font(FR,22),fill=MUT); y+=42
    d.line([x0+28,y,x1-28,y],fill=(48,49,52),width=2)
    return y+20

def metric_rows(x0,x1,y,rows):
    for lab,val in rows:
        d.text((x0+28,y),lab,font=font(FR,24),fill=MUT)
        d.text((x1-28,y),val,font=font(FB,24),fill=TEXT,anchor="ra")
        y+=46
    return y

def grade_strip(x0,x1,y):
    d.rounded_rectangle([x0+24,y,x1-24,y+92],radius=24,fill=CARD)
    d.ellipse([x0+44,y+16,x0+120,y+76],fill=(27,77,48))
    d.text((x0+82,y+46),"A",font=font(FB,40),fill=GREEN,anchor="mm")
    d.text((x0+140,y+18),"Bufferbloat A — sangat baik",font=font(FB,24),fill=TEXT)
    d.text((x0+140,y+52),"Terburuk: latensi naik 21 ms (upload)",font=font(FR,20),fill=MUT)
    return y+112

def buttons(x0,x1,y):
    bw=(x1-x0-64)//2
    d.rounded_rectangle([x0+24,y,x0+24+bw,y+64],radius=32,fill=PRI)
    d.text((x0+24+bw//2,y+32),"Tes lagi",font=font(FB,24),fill=(8,30,80),anchor="mm")
    d.rounded_rectangle([x1-24-bw,y,x1-24,y+64],radius=32,outline=(90,91,94),width=2)
    d.text((x1-24-bw//2,y+32),"Bagikan hasil",font=font(FB,24),fill=PRI,anchor="mm")
    return y+84

# A gauge klasik with ticks
x0,y0,x1,y1=panel(0); y=header(x0,y0,x1)
cx,cy,r=(x0+x1)//2,y+250,205
for a in range(135,406,27):
    rad=math.radians(a)
    d.line([cx+(r+18)*math.cos(rad),cy+(r+18)*math.sin(rad),cx+(r+32)*math.cos(rad),cy+(r+32)*math.sin(rad)],fill=(90,91,94),width=3)
d.arc([cx-r,cy-r,cx+r,cy+r],135,405,fill=(48,49,52),width=14)
frac=math.log10(54.3+1)/3
d.arc([cx-r,cy-r,cx+r,cy+r],135,135+270*frac,fill=PRI,width=14)
d.text((cx,cy-30),"54,3",font=font(FB,92),fill=TEXT,anchor="mm")
d.text((cx,cy+42),"Mbps download",font=font(FR,24),fill=MUT,anchor="mm")
y=cy+r-10
# segmented phase
segw=(x1-x0-56)//3
for i,lab in enumerate(["Ping","Download","Upload"]):
    sx=x0+28+i*segw
    d.rounded_rectangle([sx,y,sx+segw-6,y+48],radius=24,fill=PRIC if i==1 else CARD)
    d.text((sx+(segw-6)//2,y+24),lab,font=font(FB,22),fill=TEXT if i==1 else MUT,anchor="mm")
y+=76
y=metric_rows(x0,x1,y,[("Ping","3 ms"),("Jitter","2 ms"),("Packet loss","0,0%"),
("Latensi terbebani download","18 ms"),("Latensi terbebani upload","24 ms"),
("Download","54,3 Mbps"),("Upload","21,7 Mbps")])
y+=8; y=grade_strip(x0,x1,y); y=buttons(x0,x1,y)

# B angka + trace
x0,y0,x1,y1=panel(1); y=header(x0,y0,x1)
d.text((x0+28,y+6),"DOWNLOAD",font=font(FB,22),fill=PRI)
d.text((x0+28,y+40),"54,3",font=font(FB,150),fill=TEXT)
d.text((x0+330,y+128),"Mbps",font=font(FR,34),fill=MUT)
y+=220
random.seed(7); pts=[]
for i in range(41):
    px=x0+28+i*(x1-x0-56)/40
    base=54*(1-math.exp(-i/9))
    py=y+110-(base+random.uniform(-4,4))*1.5
    pts.append((px,py))
d.line(pts,fill=PRI,width=4,joint="curve")
d.polygon(pts+[(x1-28,y+130),(x0+28,y+130)],fill=(8,66,160))
d.line(pts,fill=PRI,width=4,joint="curve")
y+=150
# twin bars
for lab,val,maxv,col in [("Download","54,3 Mbps",54.3,PRI),("Upload","21,7 Mbps",21.7,TEAL)]:
    d.text((x0+28,y),lab,font=font(FR,24),fill=MUT)
    d.text((x1-28,y),val,font=font(FB,24),fill=TEXT,anchor="ra"); y+=38
    d.rounded_rectangle([x0+28,y,x1-28,y+14],radius=7,fill=(48,49,52))
    d.rounded_rectangle([x0+28,y,x0+28+(x1-x0-56)*maxv/60,y+14],radius=7,fill=col)
    y+=42
y+=10
y=metric_rows(x0,x1,y,[("Ping","3 ms"),("Jitter","2 ms"),("Packet loss","0,0%"),
("Latensi terbebani download","18 ms"),("Latensi terbebani upload","24 ms")])
y+=8; y=grade_strip(x0,x1,y); y=buttons(x0,x1,y)

# C panel padet twin cards
x0,y0,x1,y1=panel(2); y=header(x0,y0,x1)
cw=(x1-x0-64)//2
for i,(lab,val,col) in enumerate([("Download","54,3",PRI),("Upload","21,7",TEAL)]):
    cx0=x0+24+i*(cw+16)
    d.rounded_rectangle([cx0,y,cx0+cw,y+250],radius=28,fill=CARD)
    ccx,ccy,rr=cx0+cw//2,y+104,72
    d.arc([ccx-rr,ccy-rr,ccx+rr,ccy+rr],135,405,fill=(48,49,52),width=10)
    fr=math.log10(float(val.replace(",","."))+1)/3
    d.arc([ccx-rr,ccy-rr,ccx+rr,ccy+rr],135,135+270*fr,fill=col,width=10)
    d.text((ccx,ccy),val,font=font(FB,44),fill=TEXT,anchor="mm")
    d.text((ccx,y+196),lab,font=font(FB,24),fill=TEXT,anchor="mm")
    d.text((ccx,y+226),"Mbps",font=font(FR,20),fill=MUT,anchor="mm")
y+=274
# ping chips row
chips=[("Ping","3 ms"),("Jitter","2 ms"),("Loss","0,0%")]
cw3=(x1-x0-64)//3
for i,(lab,val) in enumerate(chips):
    cx0=x0+24+i*(cw3+8)
    d.rounded_rectangle([cx0,y,cx0+cw3,y+96],radius=24,fill=CARD)
    d.text((cx0+cw3//2,y+16),lab,font=font(FR,20),fill=MUT,anchor="ma")
    d.text((cx0+cw3//2,y+48),val,font=font(FB,30),fill=TEXT,anchor="ma")
y+=120
y=metric_rows(x0,x1,y,[("Latensi terbebani download","18 ms"),("Latensi terbebani upload","24 ms"),("Data terpakai tes ini","412 MB")])
y+=8; y=grade_strip(x0,x1,y)
d.text((x0+28,y+6),"Riwayat tes",font=font(FB,26),fill=TEXT)
d.text((x1-28,y+6),"Hapus semua",font=font(FR,22),fill=PRI,anchor="ra"); y+=52
for t,dn,up in [("Hari ini 22.10","54,3","21,7"),("Hari ini 12.31","40,5","18,2")]:
    d.rounded_rectangle([x0+24,y,x1-24,y+84],radius=24,fill=CARD)
    d.text((x0+44,y+14),t,font=font(FB,22),fill=TEXT)
    d.text((x0+44,y+48),f"▼ {dn}  ▲ {up} Mbps · Wi-Fi",font=font(FR,20),fill=MUT)
    d.ellipse([x1-92,y+18,x1-44,y+66],fill=(27,77,48))
    d.text((x1-68,y+42),"A",font=font(FB,28),fill=GREEN,anchor="mm")
    y+=100
y=buttons(x0,x1,y)

img.save("/home/hatch/workspace/projects/active/mangarus/mockups/speedtest-remake-v1-3-directions.png")
print("saved")
