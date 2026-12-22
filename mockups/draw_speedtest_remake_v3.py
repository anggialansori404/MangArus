from PIL import Image, ImageDraw, ImageFont
import math, random
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); TEAL=(127,200,188); GREEN=(129,201,149); ORANGE=(246,130,31); PURPLE=(168,130,250)
PW,PH=560,1300
img=Image.new("RGB",(PW*2+64,PH+120),(32,33,36)); d=ImageDraw.Draw(img)
d.text((40+PW//2,30),"F — Gauge nPerf + chart CF",font=font(FB,30),fill=TEXT,anchor="ma")
d.text((40+PW+PW//2,30),"G — Skor nPerf + chart CF",font=font(FB,30),fill=TEXT,anchor="ma")

def chart(x0,x1,y,col,seed,peak,h=84):
    random.seed(seed); pts=[]
    for i in range(41):
        px=x0+i*(x1-x0)/40
        base=peak*(1-math.exp(-i/8))
        py=y+h-(base+random.uniform(-peak*0.08,peak*0.08))*h/peak
        pts.append((px,max(y+4,py)))
    d.polygon(pts+[(x1,y+h+4),(x0,y+h+4)],fill=tuple(int(c*0.35) for c in col))
    d.line(pts,fill=col,width=4,joint="curve")
    return y+h+18

def header(x0,y0,x1):
    d.text((x0+28,y0+24),"22.31  ▼ 4,8",font=font(FR,21),fill=MUT)
    d.text((x1-28,y0+24),"▂▄▆ ⌁ 88%",font=font(FR,21),fill=MUT,anchor="ra")
    y=y0+72
    d.text((x0+28,y),"Tes kecepatan",font=font(FB,36),fill=TEXT)
    f=font(FB,20); w=d.textlength("Cloudflare",font=f)+42
    d.rounded_rectangle([x1-28-w,y+4,x1-28,y+46],radius=21,fill=CARD)
    d.ellipse([x1-28-w+14,y+19,x1-28-w+28,y+33],fill=PRI)
    d.text((x1-28-w+38,y+25),"Cloudflare",font=f,fill=TEXT,anchor="lm")
    y+=54
    d.text((x0+28,y),"Wi-Fi · IP 36.85.xxx.xxx",font=font(FR,21),fill=MUT)
    return y+44

def metrics(x0,x1,y):
    mets=[("Latency","3 ms","↓18 ↑24"),("Jitter","2 ms",""),("Packet loss","0,0%","")]
    cw=(x1-x0-64)//3
    for j,(lab,val,sub) in enumerate(mets):
        cx0=x0+24+j*(cw+8)
        d.rounded_rectangle([cx0,y,cx0+cw,y+104],radius=22,fill=CARD)
        d.text((cx0+cw//2,y+12),lab,font=font(FR,19),fill=MUT,anchor="ma")
        d.text((cx0+cw//2,y+40),val,font=font(FB,30),fill=TEXT,anchor="ma")
        if sub: d.text((cx0+cw//2,y+76),sub,font=font(FR,18),fill=MUT,anchor="ma")
    return y+128

def bars(x0,x1,y):
    for lab,pct in [("Browsing (estimasi)",92),("Streaming (estimasi)",97)]:
        d.text((x0+28,y),lab,font=font(FR,22),fill=MUT)
        d.text((x1-28,y),f"{pct}%",font=font(FB,22),fill=TEXT,anchor="ra"); y+=34
        d.rounded_rectangle([x0+28,y,x1-28,y+12],radius=6,fill=(48,49,52))
        d.rounded_rectangle([x0+28,y,x0+28+(x1-x0-56)*pct/100,y+12],radius=6,fill=GREEN)
        y+=36
    return y

def buttons(x0,x1,y):
    bw=(x1-x0-64)//2
    d.rounded_rectangle([x0+24,y,x0+24+bw,y+62],radius=31,fill=PRI)
    d.text((x0+24+bw//2,y+31),"Tes lagi",font=font(FB,24),fill=(8,30,80),anchor="mm")
    d.rounded_rectangle([x1-24-bw,y,x1-24,y+62],radius=31,outline=(90,91,94),width=2)
    d.text((x1-24-bw//2,y+31),"Bagikan hasil",font=font(FB,24),fill=PRI,anchor="mm")

# F gauge + charts
x0,y0=40,90; x1=x0+PW-24; y1=y0+PH
d.rounded_rectangle([x0,y0,x1,y1],radius=40,fill=BG,outline=(70,71,74),width=3)
y=header(x0,y0,x1)
cx,cy,r=(x0+x1)//2,y+215,200
# semicircle gauge 180..360, scale labels
d.arc([cx-r,cy-r,cx+r,cy+r],180,360,fill=(48,49,52),width=16)
frac=math.log10(54.3+1)/math.log10(301)
d.arc([cx-r,cy-r,cx+r,cy+r],180,180+180*frac,fill=ORANGE,width=16)
for val in [0,10,50,100,300]:
    a=math.radians(180+180*(math.log10(val+1)/math.log10(301)))
    lx,ly=cx+(r+34)*math.cos(a),cy+(r+34)*math.sin(a)
    d.text((lx,ly),str(val),font=font(FR,19),fill=MUT,anchor="mm")
# needle
na=math.radians(180+180*frac)
d.line([cx,cy,cx+(r-36)*math.cos(na),cy+(r-36)*math.sin(na)],fill=TEXT,width=6)
d.ellipse([cx-13,cy-13,cx+13,cy+13],fill=TEXT)
d.text((cx,cy+44),"54,3",font=font(FB,76),fill=TEXT,anchor="mm")
d.text((cx,cy+100),"Mbps download",font=font(FR,23),fill=MUT,anchor="mm")
y=cy+142
d.text((x0+28,y),"Download",font=font(FB,23),fill=ORANGE)
d.text((x1-28,y),"54,3 Mbps",font=font(FB,30),fill=TEXT,anchor="ra"); y+=44
y=chart(x0+28,x1-28,y,ORANGE,7,54,72)
d.text((x0+28,y),"Upload",font=font(FB,23),fill=PURPLE)
d.text((x1-28,y),"21,7 Mbps",font=font(FB,30),fill=TEXT,anchor="ra"); y+=44
y=chart(x0+28,x1-28,y,PURPLE,11,22,72)
y=metrics(x0,x1,y+4)
y=bars(x0,x1,y)
buttons(x0,x1,y+8)

# G score + charts (no gauge)
x0=40+PW; x1=x0+PW-24
d.rounded_rectangle([x0,y0,x1,y1],radius=40,fill=BG,outline=(70,71,74),width=3)
y=header(x0,y0,x1)
# score card
d.rounded_rectangle([x0+24,y,x1-24,y+150],radius=28,fill=CARD)
d.text((x0+48,y+22),"Skor MangArus",font=font(FR,22),fill=MUT)
d.text((x0+48,y+54),"72.480",font=font(FB,64),fill=TEXT)
d.text((x1-48,y+34),"★★★★☆",font=font(FB,40),fill=(250,200,80),anchor="ra")
d.text((x1-48,y+96),"Bufferbloat A",font=font(FB,23),fill=GREEN,anchor="ra")
y+=174
d.text((x0+28,y),"Download",font=font(FB,24),fill=PRI)
d.text((x1-28,y),"54,3 Mbps",font=font(FB,40),fill=TEXT,anchor="ra"); y+=56
y=chart(x0+28,x1-28,y,PRI,7,54,96)
d.text((x0+28,y),"Upload",font=font(FB,24),fill=TEAL)
d.text((x1-28,y),"21,7 Mbps",font=font(FB,40),fill=TEXT,anchor="ra"); y+=56
y=chart(x0+28,x1-28,y,TEAL,11,22,96)
y=metrics(x0,x1,y+4)
y=bars(x0,x1,y)
d.text((x0+28,y+2),"Cocok untuk: streaming 4K · gaming · video call HD",font=font(FR,21),fill=MUT); y+=44
buttons(x0,x1,y+8)

img.save("/home/hatch/workspace/projects/active/mangarus/mockups/speedtest-remake-v3-cloudflare-nperf.png")
print("saved")
