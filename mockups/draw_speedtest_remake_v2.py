from PIL import Image, ImageDraw, ImageFont
import math, random
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); TEAL=(127,200,188); GREEN=(129,201,149)
ORANGE=(246,130,31); PURPLE=(168,130,250)
PW,PH=560,1240
img=Image.new("RGB",(PW*2+64,PH+120),(32,33,36)); d=ImageDraw.Draw(img)
d.text((40+PW//2,30),"D — Cloudflare faithful",font=font(FB,30),fill=TEXT,anchor="ma")
d.text((40+PW+PW//2,30),"E — Layout CF, warna MangArus",font=font(FB,30),fill=TEXT,anchor="ma")

def chart(x0,x1,y,col,seed,peak):
    random.seed(seed); pts=[]
    for i in range(41):
        px=x0+i*(x1-x0)/40
        base=peak*(1-math.exp(-i/8))
        py=y+96-(base+random.uniform(-peak*0.08,peak*0.08))*96/peak
        pts.append((px,max(y+4,py)))
    d.polygon(pts+[(x1,y+100),(x0,y+100)],fill=tuple(int(c*0.35) for c in col))
    d.line(pts,fill=col,width=4,joint="curve")
    return y+116

def panel(i,down_col,up_col):
    x0=40+i*PW; y0=90; x1=x0+PW-24; y1=y0+PH
    d.rounded_rectangle([x0,y0,x1,y1],radius=40,fill=BG,outline=(70,71,74),width=3)
    d.text((x0+28,y0+24),"22.29  ▼ 4,8",font=font(FR,21),fill=MUT)
    d.text((x1-28,y0+24),"▂▄▆ ⌁ 88%",font=font(FR,21),fill=MUT,anchor="ra")
    y=y0+72
    d.text((x0+28,y),"Kecepatan internet kamu",font=font(FB,34),fill=TEXT); y+=52
    d.text((x0+28,y),"Wi-Fi · IP 36.85.xxx.xxx · Server Cloudflare",font=font(FR,21),fill=MUT); y+=44
    # Download
    d.text((x0+28,y),"Download",font=font(FB,24),fill=down_col)
    d.text((x1-28,y),"54,3 Mbps",font=font(FB,40),fill=TEXT,anchor="ra"); y+=56
    y=chart(x0+28,x1-28,y,down_col,7,54)
    # Upload
    d.text((x0+28,y),"Upload",font=font(FB,24),fill=up_col)
    d.text((x1-28,y),"21,7 Mbps",font=font(FB,40),fill=TEXT,anchor="ra"); y+=56
    y=chart(x0+28,x1-28,y,up_col,11,22)
    y+=6
    # metrics 3 col
    mets=[("Latency","3 ms","↓18 ↑24"),("Jitter","2 ms",""),("Packet loss","0,0%","")]
    cw=(x1-x0-64)//3
    for j,(lab,val,sub) in enumerate(mets):
        cx0=x0+24+j*(cw+8)
        d.rounded_rectangle([cx0,y,cx0+cw,y+108],radius=22,fill=CARD)
        d.text((cx0+cw//2,y+14),lab,font=font(FR,19),fill=MUT,anchor="ma")
        d.text((cx0+cw//2,y+42),val,font=font(FB,30),fill=TEXT,anchor="ma")
        if sub: d.text((cx0+cw//2,y+80),sub,font=font(FR,18),fill=MUT,anchor="ma")
    y+=132
    # quality score
    d.text((x0+28,y),"Skor kualitas jaringan",font=font(FB,25),fill=TEXT); y+=44
    for lab,score in [("Video streaming","Bagus"),("Gaming online","Bagus"),("Video call","Bagus")]:
        d.ellipse([x0+28,y+6,x0+44,y+22],fill=GREEN)
        d.text((x0+58,y),lab,font=font(FR,23),fill=TEXT)
        d.text((x1-28,y),score,font=font(FB,23),fill=GREEN,anchor="ra")
        y+=42
    y+=10
    # grade strip
    d.rounded_rectangle([x0+24,y,x1-24,y+84],radius=24,fill=CARD)
    d.ellipse([x0+44,y+14,x0+114,y+70],fill=(27,77,48))
    d.text((x0+79,y+42),"A",font=font(FB,36),fill=GREEN,anchor="mm")
    d.text((x0+132,y+16),"Bufferbloat A — sangat baik",font=font(FB,23),fill=TEXT)
    d.text((x0+132,y+48),"Data terpakai tes ini: 412 MB",font=font(FR,20),fill=MUT)
    y+=104
    bw=(x1-x0-64)//2
    d.rounded_rectangle([x0+24,y,x0+24+bw,y+62],radius=31,fill=down_col)
    d.text((x0+24+bw//2,y+31),"Tes lagi",font=font(FB,24),fill=(20,20,20),anchor="mm")
    d.rounded_rectangle([x1-24-bw,y,x1-24,y+62],radius=31,outline=(90,91,94),width=2)
    d.text((x1-24-bw//2,y+31),"Bagikan hasil",font=font(FB,24),fill=PRI,anchor="mm")

panel(0,ORANGE,PURPLE)
panel(1,PRI,TEAL)
img.save("/home/hatch/workspace/projects/active/mangarus/mockups/speedtest-remake-v2-cloudflare-style.png")
print("saved")
