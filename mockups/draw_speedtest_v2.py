from PIL import Image, ImageDraw, ImageFont
import math
W,H=1720,1760
img=Image.new("RGB",(W,H),(32,33,36)); d=ImageDraw.Draw(img)
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); PRIC=(8,66,160); TEAL=(127,200,188); GREEN=(129,201,149)

def frame(px,label):
    d.text((px,34),label,font=font(FB,32),fill=TEXT)
    x0,y0,x1,y1=px,88,px+800,1700
    d.rounded_rectangle([x0,y0,x1,y1],radius=44,fill=BG,outline=(70,71,74),width=3)
    d.text((x0+36,y0+28),"11.35  ▼ 4,8",font=font(FR,25),fill=MUT)
    d.text((x1-36,y0+28),"▂▄▆ ⌁ 86%",font=font(FR,25),fill=MUT,anchor="ra")
    return x0,y0,x1

def chip(cx,y,label,sel):
    f=font(FB,26); w=d.textlength(label,font=f)+44
    d.rounded_rectangle([cx-w/2,y,cx+w/2,y+54],radius=27,fill=PRIC if sel else CARD)
    d.text((cx,y+27),label,font=f,fill=TEXT if sel else MUT,anchor="mm")
    return w

def row(x0,x1,y,label,val,color=TEXT):
    d.text((x0+36,y),label,font=font(FR,29),fill=MUT)
    d.text((x1-36,y),val,font=font(FB,29),fill=color,anchor="ra")
    return y+58

# Panel 1 result
x0,y0,x1=frame(40,"1 · Tes kecepatan — hasil + grade")
y=y0+96
d.text((x0+36,y),"Tes kecepatan",font=font(FB,52),fill=TEXT)
f=font(FB,25); w=d.textlength("Cloudflare",font=f)+52
d.rounded_rectangle([x1-36-w,y+6,x1-36,y+58],radius=26,fill=CARD)
d.ellipse([x1-36-w+18,y+24,x1-36-w+34,y+40],fill=PRI)
d.text((x1-36-w+46,y+32),"Cloudflare",font=f,fill=TEXT,anchor="lm")
y+=72
d.text((x0+36,y),"Wi-Fi IndiHome-5G · IP 36.85.xxx.xxx",font=font(FR,27),fill=MUT); y+=52
d.line([x0+36,y,x1-36,y],fill=(48,49,52),width=2); y+=30
# arc
cx,cy,r=(x0+x1)//2,y+250,215
d.arc([cx-r,cy-r,cx+r,cy+r],135,405,fill=(48,49,52),width=10)
frac=math.log10(54.3+1)/3
d.arc([cx-r,cy-r,cx+r,cy+r],135,135+270*frac,fill=PRI,width=10)
d.text((cx,cy-30),"54,3",font=font(FB,110),fill=TEXT,anchor="mm")
d.text((cx,cy+52),"Mbps download",font=font(FR,28),fill=MUT,anchor="mm")
y=cy+r-30
chip(cx-190,y,"Ping",False); chip(cx,y,"Download",True); chip(cx+205,y,"Upload",False)
y+=92
y=row(x0,x1,y,"Ping","3 ms")
y=row(x0,x1,y,"Jitter","2 ms")
y=row(x0,x1,y,"Latensi terbebani","18 ms")
y=row(x0,x1,y,"Download","54,3 Mbps")
y=row(x0,x1,y,"Upload","21,7 Mbps")
# grade card
d.rounded_rectangle([x0+28,y+6,x1-28,y+132],radius=30,fill=CARD)
d.ellipse([x0+52,y+30,x0+140,y+118],fill=(27,77,48))
d.text((x0+96,y+74),"A",font=font(FB,52),fill=GREEN,anchor="mm")
d.text((x0+164,y+36),"Bufferbloat A — sangat baik",font=font(FB,30),fill=TEXT)
d.text((x0+164,y+78),"Latensi naik 15 ms saat jaringan sibuk",font=font(FR,25),fill=MUT)
y+=168
d.text((x0+36,y),"Data terpakai tes ini: 412 MB",font=font(FR,26),fill=MUT); y+=56
d.rounded_rectangle([x0+36,y,x0+380,y+84],radius=42,fill=PRI)
d.text((x0+208,y+42),"Tes lagi",font=font(FB,30),fill=(6,46,111),anchor="mm")
d.rounded_rectangle([x0+404,y,x1-36,y+84],radius=42,fill=CARD)
d.text(((x0+404+x1-36)//2,y+42),"Bagikan hasil",font=font(FB,30),fill=PRI,anchor="mm")

# Panel 2 history
x0,y0,x1=frame(880,"2 · Riwayat hasil tes")
y=y0+96
d.text((x0+36,y),"Tes kecepatan",font=font(FB,52),fill=TEXT); y+=72
d.text((x0+36,y),"Hasil tersimpan di perangkat",font=font(FR,27),fill=MUT); y+=52
d.line([x0+36,y,x1-36,y],fill=(48,49,52),width=2); y+=36
d.text((x0+36,y),"Riwayat tes",font=font(FB,32),fill=TEXT)
d.text((x1-36,y),"Hapus semua",font=font(FR,26),fill=PRI,anchor="ra"); y+=58
# trend sparkline download
pts=[(x0+60+i*100,y+90-((i*53)%80)) for i in range(7)]
d.line(pts,fill=PRI,width=4)
for px_,py_ in pts: d.ellipse([px_-6,py_-6,px_+6,py_+6],fill=PRI)
d.text((x0+36,y+118),"Download 7 tes terakhir · rata-rata 51,2 Mbps",font=font(FR,25),fill=MUT)
y+=176
tests=[("Hari ini 11.35","Wi-Fi IndiHome-5G","54,3","21,7","3 ms","A",GREEN),
("Hari ini 09.47","Wi-Fi IndiHome-5G","52,1","20,9","4 ms","A",GREEN),
("Kemarin 21.12","Wi-Fi IndiHome-5G","31,8","14,2","6 ms","B",(253,214,99)),
("Kemarin 08.03","Data seluler","87,4","32,6","18 ms","B",(253,214,99)),
("16 Des 20.41","Wi-Fi IndiHome-5G","49,6","19,8","3 ms","A",GREEN)]
for when,net,down,up,ping,grade,gcol in tests:
    d.rounded_rectangle([x0+28,y,x1-28,y+150],radius=30,fill=CARD)
    d.text((x0+52,y+26),when,font=font(FB,29),fill=TEXT)
    d.text((x1-52,y+26),f"▼ {down}  ▲ {up}",font=font(FB,29),fill=TEXT,anchor="ra")
    d.text((x0+52,y+72),net,font=font(FR,25),fill=MUT)
    d.text((x0+52,y+108),f"Ping {ping}",font=font(FR,25),fill=MUT)
    d.ellipse([x1-112,y+78,x1-52,y+138],fill=CARD,outline=gcol,width=3)
    d.text((x1-82,y+108),grade,font=font(FB,32),fill=gcol,anchor="mm")
    y+=166
d.text((x0+36,y+6),"Ketuk hasil untuk detail · geser untuk hapus",font=font(FR,25),fill=MUT)

img.save("/home/hatch/workspace/projects/active/mangarus/mockups/speedtest-mockup-v2-history-grade.png")
print("saved")
