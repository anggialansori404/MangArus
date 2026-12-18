from PIL import Image, ImageDraw, ImageFont
W,H=2540,1180
img=Image.new("RGB",(W,H),(32,33,36)); d=ImageDraw.Draw(img)
FB="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; FR="/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p,s): return ImageFont.truetype(p,s)
BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); PRIC=(8,66,160); TEAL=(127,200,188); GREEN=(129,201,149)

def disc(cx,cy,r):
    d.ellipse([cx-r,cy-r,cx+r,cy+r],fill=TEXT)
    d.polygon([(cx-r*0.42,cy-r*0.52),(cx+r*0.42,cy-r*0.52),(cx,cy-r*0.05)],fill=(19,19,20))
    d.polygon([(cx-r*0.42,cy+r*0.52),(cx+r*0.42,cy+r*0.52),(cx,cy+r*0.05)],fill=(19,19,20))

def panel(px,title,subtitle,chip,chip_color,body):
    d.text((px,34),title,font=font(FB,32),fill=TEXT)
    x0,y0,x1,y1=px,88,px+800,1120
    d.rounded_rectangle([x0,y0,x1,y1],radius=44,fill=BG,outline=(70,71,74),width=3)
    d.text((x0+36,y0+28),"20.41  ▼ 4,8",font=font(FR,25),fill=MUT)
    d.text((x1-36,y0+28),"▂▄▆ ⌁ ▭",font=font(FR,25),fill=MUT,anchor="ra")
    # header: disc + wordmark row
    disc(x0+62,y0+128,27)
    d.text((x0+106,y0+128),"MangArus",font=font(FB,31),fill=TEXT,anchor="lm")
    # chip right
    f=font(FB,25); w=d.textlength(chip,font=f)+52
    d.rounded_rectangle([x1-36-w,y0+102,x1-36,y0+154],radius=26,fill=CARD)
    d.ellipse([x1-36-w+18,y0+120,x1-36-w+34,y0+136],fill=chip_color)
    d.text((x1-36-w+46,y0+128),chip,font=f,fill=TEXT,anchor="lm")
    y=y0+196
    d.text((x0+36,y),body[0],font=font(FB,58),fill=TEXT); y+=74
    d.text((x0+36,y),subtitle,font=font(FR,28),fill=MUT); y+=64
    d.line([x0+36,y,x1-36,y],fill=(48,49,52),width=2); y+=40
    for line in body[1:]:
        if line=="BIG":
            d.text((x0+36,y),"4,8",font=font(FB,120),fill=TEXT)
            d.text((x0+250,y+78),"Mbps download",font=font(FR,28),fill=MUT)
            y+=160
        elif line.startswith("CARD:"):
            t,sub=line[5:].split("|")
            d.rounded_rectangle([x0+28,y,x1-28,y+118],radius=30,fill=CARD)
            d.ellipse([x0+52,y+19,x0+132,y+99],fill=PRIC)
            d.text((x0+156,y+30),t,font=font(FB,31),fill=TEXT)
            d.text((x0+156,y+72),sub,font=font(FR,25),fill=MUT)
            y+=134
        else:
            d.text((x0+36,y),line,font=font(FR,28),fill=MUT); y+=48

panel(40,"1 · Pantau","Kecepatan langsung + pemakaian hari ini","Meter aktif",GREEN,
 ["Pantau","BIG","Wi-Fi 957 MB · Data 9,7 MB hari ini","CARD:Tes kecepatan|Ping, download, upload"])
panel(880,"2 · Riwayat","Pemakaian 7 hari terakhir","7 hari",PRI,
 ["Riwayat","Total 128,6 GB","Wi-Fi 120,1 GB · Data 8,5 GB","CARD:Per aplikasi|Pemakaian terbesar hari ini"])
panel(1720,"3 · Pengaturan","Meter, kuota, tema, dan izin","v0.6.2",PRI,
 ["Pengaturan","CARD:Meter aktif|Layanan latar pemantau kecepatan","CARD:Angka di status bar|Indikator dinamis: arah dominan"])
img.save("/home/hatch/workspace/projects/active/mangarus/mockups/header-mockup-v1-menu-headers.png")
print("saved")
