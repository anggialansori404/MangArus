from PIL import Image, ImageDraw, ImageFont
import math
W,H=880,1560
img=Image.new("RGB",(W,H),(32,33,36)); d=ImageDraw.Draw(img)
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); PRIC=(8,66,160); GREEN=(129,201,149)
d.text((40,34),"Tes kecepatan — packet loss + loaded upload",font=font(FB,30),fill=TEXT)
x0,y0,x1,y1=40,88,840,1500
d.rounded_rectangle([x0,y0,x1,y1],radius=44,fill=BG,outline=(70,71,74),width=3)
d.text((x0+36,y0+28),"12.31  ▼ 4,8",font=font(FR,25),fill=MUT)
d.text((x1-36,y0+28),"▂▄▆ ⌁ 88%",font=font(FR,25),fill=MUT,anchor="ra")
y=y0+96
d.text((x0+36,y),"Tes kecepatan",font=font(FB,52),fill=TEXT)
f=font(FB,25); w=d.textlength("Cloudflare",font=f)+52
d.rounded_rectangle([x1-36-w,y+6,x1-36,y+58],radius=26,fill=CARD)
d.ellipse([x1-36-w+18,y+24,x1-36-w+34,y+40],fill=PRI)
d.text((x1-36-w+46,y+32),"Cloudflare",font=f,fill=TEXT,anchor="lm")
y+=72
d.text((x0+36,y),"Wi-Fi · IP 36.85.xxx.xxx",font=font(FR,27),fill=MUT); y+=52
d.line([x0+36,y,x1-36,y],fill=(48,49,52),width=2); y+=24
cx,cy,r=(x0+x1)//2,y+220,190
d.arc([cx-r,cy-r,cx+r,cy+r],135,405,fill=(48,49,52),width=10)
frac=math.log10(54.3+1)/3
d.arc([cx-r,cy-r,cx+r,cy+r],135,135+270*frac,fill=PRI,width=10)
d.text((cx,cy-26),"54,3",font=font(FB,96),fill=TEXT,anchor="mm")
d.text((cx,cy+48),"Mbps download",font=font(FR,27),fill=MUT,anchor="mm")
y=cy+r-24
for cxo,lab,sel in [(-190,"Ping",False),(0,"Download",True),(205,"Upload",False)]:
    f=font(FB,26); w=d.textlength(lab,font=f)+44
    d.rounded_rectangle([cx+cxo-w/2,y,cx+cxo+w/2,y+54],radius=27,fill=PRIC if sel else CARD)
    d.text((cx+cxo,y+27),lab,font=f,fill=TEXT if sel else MUT,anchor="mm")
y+=92
def row(label,val,new=False):
    global y
    d.text((x0+36,y),label,font=font(FR,29),fill=GREEN if new else MUT)
    if new:
        d.rounded_rectangle([x0+36+d.textlength(label,font=font(FR,29))+14,y+2,x0+36+d.textlength(label,font=font(FR,29))+74,y+34],radius=16,fill=(27,77,48))
        d.text((x0+36+d.textlength(label,font=font(FR,29))+44,y+18),"baru",font=font(FB,20),fill=GREEN,anchor="mm")
    d.text((x1-36,y),val,font=font(FB,29),fill=TEXT,anchor="ra")
    y+=58
row("Ping","3 ms"); row("Jitter","2 ms")
row("Packet loss","0,0%",True)
row("Latensi terbebani download","18 ms")
row("Latensi terbebani upload","24 ms",True)
row("Download","54,3 Mbps"); row("Upload","21,7 Mbps")
d.rounded_rectangle([x0+28,y+6,x1-28,y+132],radius=30,fill=CARD)
d.ellipse([x0+52,y+30,x0+140,y+118],fill=(27,77,48))
d.text((x0+96,y+74),"A",font=font(FB,52),fill=GREEN,anchor="mm")
d.text((x0+164,y+36),"Bufferbloat A — sangat baik",font=font(FB,30),fill=TEXT)
d.text((x0+164,y+78),"Terburuk: latensi naik 21 ms (upload)",font=font(FR,25),fill=MUT)
y+=168
d.text((x0+36,y),"Packet loss = permintaan ping gagal dari 20x",font=font(FR,25),fill=MUT)
img.save("/home/hatch/workspace/projects/active/mangarus/mockups/speedtest-mockup-v3-loss-loaded-upload.png")
print("saved")
