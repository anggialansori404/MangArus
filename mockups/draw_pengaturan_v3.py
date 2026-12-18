from PIL import Image, ImageDraw, ImageFont
import math

W, H = 1720, 1760
img = Image.new("RGB", (W, H), (32, 33, 36))
d = ImageDraw.Draw(img)
FB = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FR = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
def font(p, s): return ImageFont.truetype(p, s)

BG=(19,19,20); CARD=(30,31,32); TEXT=(227,227,227); MUT=(154,160,166)
PRI=(168,199,250); PRIC=(8,66,160); TEAL=(127,200,188)

def scallop(cx, cy, r, fill):
    pts=[]
    for i in range(72):
        a=math.radians(i*5)
        rr=r*(1+0.045*math.sin(a*9))
        pts.append((cx+rr*math.cos(a), cy+rr*math.sin(a)))
    d.polygon(pts, fill=fill)

def glyph(kind, cx, cy, s, color):
    if kind=="gauge":
        d.arc([cx-s,cy-s,cx+s,cy+s],150,390,fill=color,width=5)
        d.line([cx,cy,cx+s*0.55,cy-s*0.55],fill=color,width=5)
        d.ellipse([cx-4,cy-4,cx+4,cy+4],fill=color)
    elif kind=="down":
        d.polygon([(cx-s*0.7,cy-s*0.45),(cx+s*0.7,cy-s*0.45),(cx,cy+s*0.65)],fill=color)
    elif kind=="up":
        d.line([cx,cy+s*0.7,cx,cy-s*0.55],fill=color,width=6)
        d.polygon([(cx-s*0.55,cy-s*0.2),(cx+s*0.55,cy-s*0.2),(cx,cy-s*0.85)],fill=color)
    elif kind=="bell":
        d.arc([cx-s*0.7,cy-s*0.85,cx+s*0.7,cy+s*0.45],180,360,fill=color,width=5)
        d.line([cx-s*0.7,cy-s*0.1,cx-s*0.85,cy+s*0.5],fill=color,width=5)
        d.line([cx+s*0.7,cy-s*0.1,cx+s*0.85,cy+s*0.5],fill=color,width=5)
        d.line([cx-s*0.9,cy+s*0.5,cx+s*0.9,cy+s*0.5],fill=color,width=5)
        d.ellipse([cx-5,cy+s*0.62,cx+5,cy+s*0.62+10],fill=color)
    elif kind=="moon":
        d.pieslice([cx-s,cy-s,cx+s,cy+s],60,300,fill=color)
        d.ellipse([cx-s*0.15,cy-s*0.95,cx+s*1.05,cy+s*0.75],fill=PRIC)
    elif kind=="pie":
        d.pieslice([cx-s,cy-s,cx+s,cy+s],-90,140,fill=color)
        d.arc([cx-s,cy-s,cx+s,cy+s],140,270,fill=color,width=5)
    elif kind=="warn":
        d.polygon([(cx,cy-s*0.85),(cx+s*0.85,cy+s*0.7),(cx-s*0.85,cy+s*0.7)],outline=color,width=5)
        d.line([cx,cy-s*0.25,cx,cy+s*0.3],fill=color,width=6)
        d.ellipse([cx-4,cy+s*0.42,cx+4,cy+s*0.42+8],fill=color)
    elif kind=="theme":
        d.arc([cx-s,cy-s,cx+s,cy+s],90,270,fill=color,width=5)
        d.pieslice([cx-s,cy-s,cx+s,cy+s],-90,90,fill=color)
    elif kind=="bars":
        for i,hh in enumerate([0.35,0.55,0.75,0.95]):
            x=cx-s+ i*(s*0.55)
            d.rounded_rectangle([x,cy+s-2*s*hh,x+s*0.34,cy+s],radius=5,fill=color)
    elif kind=="update":
        d.arc([cx-s,cy-s,cx+s,cy+s],-40,280,fill=color,width=6)
        d.polygon([(cx+s*0.45,cy-s*1.05),(cx+s*1.05,cy-s*0.55),(cx+s*0.35,cy-s*0.35)],fill=color)
    elif kind=="info":
        d.ellipse([cx-s,cy-s,cx+s,cy+s],outline=color,width=5)
        d.ellipse([cx-4,cy-s*0.55,cx+4,cy-s*0.55+8],fill=color)
        d.line([cx,cy-s*0.2,cx,cy+s*0.55],fill=color,width=6)

def toggle(x, y, on=True):
    d.rounded_rectangle([x,y,x+92,y+54],radius=27,fill=PRI if on else (58,59,61))
    kx = x+64 if on else x+27
    d.ellipse([kx-19,y+8,kx+19,y+46],fill=(8,66,160) if on else (154,160,166))

def chip(x,y,label,sel):
    f=font(FB if sel else FR,27)
    w=d.textlength(label,font=f)+44
    d.rounded_rectangle([x,y,x+w,y+54],radius=16,fill=PRIC if sel else CARD,outline=None if sel else (58,59,61),width=2)
    d.text((x+w/2,y+27),label,font=f,fill=TEXT if sel else MUT,anchor="mm")
    return w+14

def panel(px, title, rows):
    d.text((px,36),title,font=font(FB,34),fill=TEXT)
    x0,y0,x1,y1=px,92,px+800,1500
    d.rounded_rectangle([x0,y0,x1,y1],radius=44,fill=BG,outline=(70,71,74),width=3)
    d.text((x0+36,y0+30),"20.41  ▼ 4,8",font=font(FR,26),fill=MUT)
    d.text((x1-36,y0+30),"▂▄▆ ⌁ ▭",font=font(FR,26),fill=MUT,anchor="ra")
    y=y0+92
    d.text((x0+36,y),"Pengaturan",font=font(FB,52),fill=TEXT); y+=66
    d.text((x0+36,y),"Meter, kuota, tema, dan izin",font=font(FR,28),fill=MUT); y+=58
    for row in rows:
        if row[0]=="section":
            y+=14
            d.text((x0+36,y),row[1],font=font(FB,28),fill=PRI); y+=52
        elif row[0]=="card":
            _,g,t,sub,right=row
            d.rounded_rectangle([x0+28,y,x1-28,y+118],radius=30,fill=CARD)
            d.ellipse([x0+52,y+19,x0+132,y+99],fill=PRIC)
            glyph(g,x0+92,y+59,21,PRI)
            d.text((x0+156,y+30),t,font=font(FB,31),fill=TEXT)
            d.text((x0+156,y+72),sub,font=font(FR,25),fill=MUT)
            if right=="toggle": toggle(x1-150,y+32,True)
            elif right=="toggle-off": toggle(x1-150,y+32,False)
            elif right=="chev": d.text((x1-64,y+59),"›",font=font(FR,52),fill=MUT,anchor="mm")
            elif right: d.text((x1-52,y+59),right,font=font(FR,26),fill=MUT,anchor="rm")
            y+=134
        elif row[0]=="chips":
            _,label,items,sel=row
            d.rounded_rectangle([x0+28,y,x1-28,y+150],radius=30,fill=CARD)
            d.text((x0+52,y+26),label,font=font(FB,29),fill=TEXT)
            cx=x0+52
            for it in items:
                cx+=chip(cx,y+72,it,it==sel)
            y+=166
    return y

panel(40,"1 · Pengaturan — Meter",[
 ("section","Meter"),
 ("card","gauge","Meter aktif","Layanan latar pemantau kecepatan","toggle"),
 ("card","down","Angka di status bar","Indikator dinamis: arah dominan","toggle"),
 ("chips","Ukuran angka",["Kecil","Sedang","Besar","Sangat besar"],"Sedang"),
 ("chips","Satuan angka",["Mbps","MB/s","KB/s","Kbps"],"MB/s"),
 ("card","up","Prioritas ikon tinggi","Paling depan di antara ikon aplikasi","toggle"),
 ("card","bell","Notifikasi persisten","Dua baris: kecepatan + pemakaian","toggle"),
 ("card","moon","Hanya saat layar menyala","Meter jeda saat layar mati","toggle"),
])
panel(880,"2 · Pengaturan — Kuota, izin, lainnya",[
 ("section","Kuota & tema"),
 ("card","pie","Kuota data seluler","Belum diatur · ketuk untuk atur","chev"),
 ("card","warn","Peringatan kuota","Saat tersisa 20% dan 5%","toggle"),
 ("chips","Tema",["Ikuti sistem","Terang","Gelap"],"Ikuti sistem"),
 ("section","Izin"),
 ("card","bars","Akses penggunaan","Riwayat Wi-Fi, data, per aplikasi","Diizinkan"),
 ("card","bell","Notifikasi","Angka status bar + peringatan kuota","Diizinkan"),
 ("section","Pembaruan"),
 ("card","update","Periksa otomatis","Cek versi baru saat aplikasi dibuka","toggle"),
 ("card","update","Versi sekarang","0.6.2 · kanal debug","Cek"),
 ("section","Tentang"),
 ("card","info","MangArus","Meter kecepatan + pemakaian data","chev"),
])

img.save("/home/hatch/workspace/projects/active/mangarus/mockups/pengaturan-mockup-v3-icon-cards.png")
print("saved")
