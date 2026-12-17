# MangArus — Rekap Plan & Design

Tanggal: 17 Desember 2026 (satu sesi, v1–v24)
Status: **design terkunci, icon disetujui, build belum dimulai** (tidak ada folder
project, repo, atau kode aplikasi; yang ada hanya dokumen design + mockup).
Sumber detail: `DESIGN.md` di folder ini; mockup di
`~/workspace/your_files/laju-speedtest-mockups/`.

---

## 1. Konsep

Aplikasi Android **net speed meter + usage** sebagai fitur utama, **speedtest
sebagai fitur tambahan**. Keputusan pivot dari user (17 Des 20:40 WIB):

> "Gimana kalau speedtest ini hanya fitur tambahan, fitur utama ini speed net
> meter yg muncul di status bar, notif ada widget jadi fokus usage wifi,data dll"

- Nama final: **MangArus** (dipilih user; keluarga Mang — MangDrive, MangCopy;
  *arus* = aliran trafik). Nama kerja awal "Laju" ditolak user.
- Pola judul Play Store yang diusulkan: "MangArus: Net Speed Meter".
- Bahasa UI: Indonesia, koma desimal. Bilingual ID/EN menyusul seperti MangDrive.
- Angka di mockup adalah placeholder (dimodelkan dari IndiHome 300 Mbps user),
  bukan hasil ukur.

## 2. Perjalanan design (ringkas)

| Versi | Arah | Keputusan user |
|---|---|---|
| v1 | Instrument terang, trace oscilloscope, tanpa gauge | Minta revisi |
| v2 | MangDrive M3 Expressive (sage/moss, scallop) | Pivot ke net-meter-first |
| v3 | Pantau/notifikasi/widget gaya MangDrive | Notifikasi harus simple; minta arah lain |
| v4 | 4 alternatif: Instrument, Dark telemetry, Pop sticker, Swiss | Tidak ada yang srek; minta minimalist Material |
| v5 | Minimalist Material 3 terang (biru `#0B57D0`) | Pilih dark |
| v6 | Skema dark (`#131314`, primary `#A8C7FA`) | Grafik bar kurang |
| v7 | 4 alternatif grafik Riwayat | Pilih **dua garis** |
| v8 | Mockup penuh 6 permukaan | Status bar teks saja + ikon up/down |
| v9–v10 | Indikator status bar berbagai format | Pilih satu angka dinamis |
| v11 | Indikator dinamis arah dominan | Seimbang perlu ikon gabungan bulat |
| v12 | Varian ikon seimbang | Pilih **lingkaran penuh** (disc) |
| v13 | Design lock pertama | Ikon/teks lebih kecil, dual theme, hemat baterai, tanya Rust |
| v14 | Dual theme + indikator kecil + keputusan stack | Navbar rework |
| v15 | 6 alternatif navbar | Pilih **pill melebar** |
| v16 | Design penuh, no AI slop | Tambah onboarding perizinan |
| v17–v18 | Onboarding 4 layar, direvisi lebih menarik | Nama + icon |
| v19 | Kandidat nama + icon disc/panah | "MangArus", icon ganti yang tidak mirip aplikasi lain |
| v20–v21 | Icon original, identitas tegas dengan nama | Pilih **D · M terpotong arus**, polish ulang |
| v22–v24 | Polish profesional: grid, safe zone, uji ukuran, panah diperbaiki tidak terpotong | **Icon disetujui, build prototype** |

## 3. Design final terkunci (v16 + v18 + v24)

### 3.1 Gaya visual
- Minimalist baseline Material 3, **bukan** MangDrive expressive.
- **Dual theme**, default ikuti sistem + override manual di Pengaturan.
  - Terang: background putih, primary `#0B57D0`, primaryContainer `#D3E3FD`,
    teal sekunder khusus data seluler.
  - Gelap: background `#131314`, surface `#1E1F20`, primary `#A8C7FA`,
    primaryContainer `#0842A0`, teal `#7FC8BC`.
- Widget dan notifikasi mengikuti tema sistem.
- Aturan no-slop: satu angka fokal per layar; tanpa gradient/glow/glass;
  tanpa kartu dekoratif di Pantau; biru hanya untuk state/download, teal hanya
  berarti data seluler; setiap kontrol memetakan ke setting/destinasi nyata.

### 3.2 Layar
- **Pantau** — kecepatan saat ini besar (numeral ringan), sparkline tipis,
  baris pemakaian hari ini Wi-Fi/data dengan lingkaran ikon tonal, progress
  kuota tipis, tombol tonal "Tes kecepatan".
- **Riwayat** — grafik **dua garis** (Wi-Fi biru, data teal) dengan label
  puncak + total; baris per-aplikasi dengan bar tipis; chip Harian/Per aplikasi.
- **Tes kecepatan** — sub-layar fokus, **tanpa navbar**: arc tipis, chip fase
  Ping/Turun/Naik, baris latensi, satu tombol filled "Berhenti".
- **Pengaturan** — toggle meter, kuota + tanggal reset, peringatan kuota
  20%/5%, tema, bahasa, status izin akses penggunaan.
- **Widget** — 4×2 kecepatan live + hari ini; 2×2 kuota; 2×2 tes terakhir
  dengan "Tes lagi".
- **Notifikasi simple** (instruksi user) — dua baris saja:
  `4,8 Mbps turun · 0,6 naik` / `Wi-Fi 18,4 GB · Data 1,2 GB hari ini`.
  Tanpa trace, tanpa tombol aksi.

### 3.3 Navbar
**Pill melebar** (pilihan user): floating pill, destinasi aktif melebar dengan
ikon + label, lainnya ikon saja; animasi lebar di Compose.
Destinasi: Pantau / Riwayat / Pengaturan.

### 3.4 Indikator status bar (desain user)
Satu angka, panah arah dominan:
- Download lebih besar: `▼ 4,8`
- Upload lebih besar: `▲ 12,3`
- **Seimbang** (rasio 0,8–1,25 dan keduanya >0,5 Mbps): disc penuh dengan
  potongan up/down (v12 B) + total gabungan.
- Idle: `▼ 0,0`
- Anti-flicker hysteresis: beralih hanya bila arah lain melebihi >20%
  selama 2 detik.
- Ukuran ikon/teks kecil (~80% dari v9); slider ukuran Kecil/Sedang diusulkan
  untuk Pengaturan.
- Kejujuran implementasi: bitmap small-icon Android di-tint monokrom oleh
  sistem, jadi panah/angka nyata tampil warna foreground status bar,
  bukan biru/teal.

### 3.5 Onboarding (v18)
4 layar, tampil sekali, semua langkah bisa dilewati, tidak pernah dialog
memaksa:
1. **Selamat datang** — hero panel disc mark, strip preview status bar,
   trace live, tiga poin jujur (indikator dinamis / baterai / data di perangkat).
2. **1/3 Izin notifikasi** — ikon lonceng, preview shade mini, cek tanpa
   suara/getar.
3. **2/3 Akses penggunaan** — ikon grafik, kartu preview grafik dua garis,
   3 langkah satu baris, catatan mode terbatas (meter tetap jalan,
   riwayat/kuota disembunyikan).
4. **3/3 Jalan di latar** — kartu autostart/baterai vivo dengan ikon+switch,
   toggle hanya-layar-menyala.
- Status izin dicek ulang saat kembali dari Settings, auto-advance bila
  diberikan; izin yang dilewati muncul sebagai banner tenang di Pengaturan.

### 3.6 Icon (v24, disetujui)
**M terpotong arus**: M putih solid di bidang biru `#0B57D0`, satu gelombang
arus negatif melintasi huruf dan keluar sebagai mata panah teal utuh dengan
keyline biru memisahkannya dari stem M.
- Konstruksi grid 8 unit, stem sama lebar, seluruh mark termasuk ujung panah
  di dalam adaptive safe zone.
- Satu aksen teal hanya di ujung arus; varian gelap, monokrom (themed icon),
  dan tanpa-panah dari geometri yang sama.
- Uji ukuran 192→32 px: M dan gelombang bertahan; di 32 px panah jadi
  bintik teal, M tetap terbaca.
- Identitas: **M = Mang**, arus negatif = **Arus**, mata panah = arah dominan
  (cerita yang sama dengan indikator status bar).
- Originalitas by construction (geometri monogram custom); belum ada
  pencarian merek dagang.

## 4. Plan teknis

### 4.1 Stack
- **Kotlin native** (Compose untuk UI, service Kotlin polos).
- Rust ditolak dengan alasan: small-icon status bar, foreground service,
  RemoteViews widget, dan NetworkStatsManager adalah API platform Android
  yang tetap butuh Kotlin/Java; Tauri/Dioxus menambah RAM WebView.
- Target RAM service <15 MB PSS, alokasi minimal.
- Pola MangDrive dibawa: split-ABI, CI GitHub Actions, OTA via
  `version.json` di prerelease `debug`, distribusi GitHub release saja
  (tanpa lampiran APK di chat).

### 4.2 Meter & baterai (syarat user: "bg use tidak makan power")
- Kecepatan live dari delta Rx/Tx `TrafficStats`, poll 1 detik **hanya saat
  layar menyala**, pause saat layar mati, **tanpa wakelock**.
- Indikator status bar via trik bitmap small-icon notifikasi persisten
  (Android tidak punya API teks status bar langsung); foreground service +
  izin notifikasi Android 13+.
- Redraw ikon/notifikasi hanya bila nilai tampil berubah.
- Widget live hanya via `RemoteViews` yang di-push service, di-throttle
  (bucket perubahan, maks tiap beberapa detik); update periodik sistem
  lantainya 30 menit.
- Riwayat Wi-Fi vs seluler + per-aplikasi via `NetworkStatsManager` +
  Usage Access (`PACKAGE_USAGE_STATS`) yang diberikan manual di Settings;
  query di-cache (saat dibuka + per jam), tidak per detik.
- Kuota: ukuran paket + tanggal reset manual, peringatan ambang 20%/5%.
- Klaim yang disampaikan: pola ini di aplikasi meter sejenis <1% baterai/hari;
  wajib diverifikasi dengan statistik baterai di vivo V60 user setelah prototype.

### 4.3 Speedtest (fitur tambahan)
- Rute yang dibandingkan: (1) endpoint Cloudflare untuk prototype cepat
  (PoP terdekat kemungkinan Jakarta/Singapura, tanpa tagihan bandwidth,
  tanpa API/SLA resmi, mungkin rate limit); (2) LibreSpeed/OpenSpeedTest
  self-host (bandwidth/peering server membatasi hasil, tes membakar egress
  berbayar); (3) iperf3 kelas diagnostik (butuh server kooperatif).
- Rekomendasi: prototype di Cloudflare, validasi lawan Ookla/Cloudflare web
  di IndiHome 300 Mbps user, target selisih ~10%, sebelum server/branding sendiri.
- Metode: ping/jitter via request terjadwal (Android membatasi ICMP),
  loaded latency untuk bufferbloat, transfer paralel multi-stream, payload
  adaptif, warm-up dibuang, median dilaporkan, peringatan pemakaian data
  (tes cepat bisa menghabiskan ~300–600 MB).

## 5. Urutan build yang diusulkan (belum dijalankan)
1. Meter service + indikator status bar dinamis.
2. Pantau / Riwayat.
3. Widget.
4. Onboarding.
5. Speedtest terakhir.
Build di GitHub Actions (instruksi user), test lokal seperlunya saja;
folder/repo dinamai MangArus.

## 6. Yang belum diputuskan / terbuka
- Slider ukuran indikator di Pengaturan (baru usulan).
- Bilingual ID/EN sejak awal atau menyusul.
- Server speedtest sendiri vs tetap Cloudflare (setelah validasi ±10%).
- Verifikasi baterai/RAM nyata di vivo V60 setelah prototype.
- Pencarian merek dagang nama/icon belum dilakukan.
