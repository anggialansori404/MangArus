# HANDOFF — MangArus (untuk agent coding lain)

Dokumen ini brief implementasi lengkap. Baca juga `REKAP-MANGARUS.md`
(riwayat keputusan) dan `DESIGN.md` (catatan per versi) di folder yang sama,
serta mockup di `~/workspace/your_files/laju-speedtest-mockups/`
(terutama v16 full design, v18 onboarding, v24 icon).
Semua keputusan design di bawah sudah dikunci user pada 17 Des 2026 —
jangan redesign, jangan ganti nama, jangan ubah konsep.

## 1. Produk
Android app **MangArus**: net speed meter + usage (fitur utama), speedtest
(fitur tambahan). UI Bahasa Indonesia, koma desimal.
- Status bar: indikator kecepatan dinamis satu angka.
- Notifikasi persisten simple dua baris.
- Widget: 4×2 live, 2×2 kuota, 2×2 tes terakhir.
- Layar: Pantau, Riwayat, Pengaturan, Tes kecepatan (sub-layar), Onboarding.

## 2. Stack & repo (ikuti pola MangDrive)
Referensi pola: repo `anggialansori404/MangDrive`, clone lokal
`~/workspace/projects/active/mangdrive-git/`.
- Kotlin + Jetpack Compose Material3. Versi terverifikasi dari MangDrive:
  AGP 8.13.2, Kotlin 2.2.20 (+ compose plugin 2.2.20), compose-bom 2025.09.01,
  material3 1.4.0, activity-compose 1.10.1, lifecycle-runtime-ktx 2.8.7,
  datastore-preferences 1.1.7, kotlinx-coroutines-android 1.10.2.
  compileSdk/targetSdk 35, minSdk 26, Java 17.
- applicationId usulan: `net.mangdev.mangarus`. versionName mulai 0.1.0,
  versionCode dari `GITHUB_RUN_NUMBER`.
- Split ABI: armeabi-v7a, arm64-v8a, x86_64, tanpa universal APK.
- Signing debug stabil: keystore debug publik ter-commit (standar kredensial
  android) supaya CI build bisa dirty-update. Release signing via GitHub
  Secrets menyusul, jangan buat keystore release sendiri.
- Dependensi seminimal mungkin. Dilarang menambah library berat tanpa alasan
  (tanpa Coil, tanpa OkHttp — pakai HttpURLConnection, tanpa WorkManager
  kecuali terbukti perlu).
- **Build di GitHub Actions**, bukan lokal (instruksi user). Lokal hanya
  compile-check seperlunya. Workflow `.github/workflows/android-debug.yml`
  meniru MangDrive: push `main` + `ci/**`, JDK 17 temurin, install
  platforms;android-35 + build-tools;35.0.0, `./gradlew assembleDebug`,
  rename APK `MangArus-<version>-<sha7>-<abi>-debug.apk`, buat `version.json`
  (version, commit, apk pola `...-ABI-debug.apk`, notes dari
  `release-notes.txt` — file ini wajib ada dan diperbarui tiap rilis),
  publish split APK + version.json ke prerelease tag `debug` hanya dari main.
- Distribusi OTA/GitHub release saja. **Jangan lampirkan APK di chat**
  (memenuhi disk VM; aturan user 15 Des 2026).
- Repo GitHub `MangArus` belum ada — buat/pakai sesuai instruksi user.
  Push via SSH (mirror `~/.ssh` ke `/root/.ssh` dulu bila agent jalan sebagai
  root dengan HOME=/home/hatch, kalau tidak ProxyCommand hilang dan GitHub
  gagal). Alur: push branch `ci/**` dulu, hijau, baru merge `main`.
  Baca error log Actions dari web signed-in (API logs 403).

## 3. Design tokens
Minimalist baseline Material 3, bukan MangDrive expressive. Dual theme,
default ikuti sistem + override manual (Ikuti sistem/Terang/Gelap).
- Terang: background putih, primary `#0B57D0`, primaryContainer `#D3E3FD`,
  teal sekunder khusus data seluler.
- Gelap: background `#131314`, surface `#1E1F20`, primary `#A8C7FA`,
  primaryContainer `#0842A0`, teal `#7FC8BC`.
- Biru hanya state/download; teal hanya berarti data seluler.
- Tanpa gradient/glow/glass; tanpa kartu dekoratif di Pantau (baris + hairline
  + whitespace); satu angka fokal per layar; numeral display ringan.
- Navbar **pill melebar**: floating pill, aktif = ikon+label di pill
  primaryContainer, nonaktif ikon saja, animasi lebar Compose.
  Destinasi Pantau/Riwayat/Pengaturan. Tes kecepatan tanpa navbar.

## 4. Layar (detail di mockup v16)
- **Pantau**: kecepatan kini besar, sparkline tipis riwayat sampel sesi,
  baris hari ini Wi-Fi & Data (lingkaran ikon tonal), sisa kuota + progress
  tipis, tombol tonal "Tes kecepatan". Tanpa izin akses penggunaan: tampilkan
  state jujur berisi ajakan memberi izin, bukan angka palsu.
- **Riwayat**: grafik dua garis 7 hari (Wi-Fi biru, data teal, Canvas custom,
  label puncak, legenda, total), daftar per-aplikasi hari ini teratas dengan
  bar tipis, chip Harian/Per aplikasi.
- **Tes kecepatan**: arc tipis + angka live, chip fase Ping/Turun/Naik,
  baris ping/jitter/loaded latency, tombol filled "Berhenti", peringatan
  pemakaian data sebelum mulai, hasil tersimpan untuk widget.
- **Pengaturan**: toggle angka status bar, notifikasi persisten, hanya layar
  menyala; kuota (ukuran + tanggal reset, editable, persist); peringatan
  kuota 20%/5%; tema; bahasa (Indonesia); status izin akses penggunaan +
  tombol ke Settings; meter on/off; banner tenang bila ada izin terlewat.

## 5. Onboarding (mockup v18, tampil sekali, semua bisa dilewati)
1. Selamat datang — hero disc mark, strip preview status bar, trace, 3 poin
   (indikator dinamis, baterai, data tetap di perangkat).
2. 1/3 Izin notifikasi — preview shade, runtime permission Android 13+,
   tombol Izinkan / Lewati.
3. 2/3 Akses penggunaan — preview grafik dua garis, 3 langkah ke
   `Settings.ACTION_USAGE_ACCESS_SETTINGS`, catatan mode terbatas
   (meter tetap jalan; riwayat/kuota disembunyikan), Lewati.
4. 3/3 Jalan di latar — autostart/baterai (penting untuk vivo: arahkan ke
   pengaturan baterai/autostart), toggle hanya-layar-menyala, Selesai.
Perilaku: flag selesai di DataStore; cek ulang izin saat onResume dari
Settings dan auto-advance bila diberikan; tidak ada dialog memaksa/nagging.

## 6. Meter service (inti produk)
- Foreground service Kotlin polos, alokasi minimal, **tanpa wakelock**,
  target <15 MB PSS. `START_STICKY`; boot receiver menghidupkan lagi bila
  meter diaktifkan user.
- Kecepatan dari delta `TrafficStats.getTotalRxBytes/TxBytes`, poll 1 detik
  **hanya layar menyala** (receiver SCREEN_OFF pause, SCREEN_ON resume;
  hormati toggle hanya-layar-menyala).
- **Indikator status bar** = bitmap small-icon notifikasi persisten
  (tidak ada API teks status bar). Logika dinamis:
  - download dominan: `▼ <down>`; upload dominan: `▲ <up>`;
  - seimbang (rasio 0,8–1,25, keduanya >0,5 Mbps): disc penuh potongan
    up/down + total gabungan;
  - idle: `▼ 0,0`;
  - hysteresis: beralih arah hanya bila arah lain >20% selama 2 detik;
  - ukuran kecil; format angka koma desimal, 1 angka di belakang koma
    (di bawah 10), tanpa satuan di status bar.
  - Catatan: bitmap di-tint monokrom sistem — gambar putih/transparan saja.
- **Notifikasi** persisten tepat dua baris:
  `<down> Mbps turun · <up> naik` dan
  `Wi-Fi <x> GB · Data <y> GB hari ini`. Tanpa tombol aksi.
  Redraw hanya bila nilai tampil berubah.
- State kecepatan diekspos ke UI (StateFlow) untuk Pantau/sparkline.
- Permission manifest: FOREGROUND_SERVICE (+ tipe yang sesuai,
  specialUse/dataSync — pilih yang lolos kebijakan Play dan dokumentasikan),
  POST_NOTIFICATIONS, PACKAGE_USAGE_STATS (akses khusus), RECEIVE_BOOT_COMPLETED,
  INTERNET, ACCESS_NETWORK_STATE. Minta izin runtime hanya di onboarding/
  konteksnya, jangan di awal tanpa penjelasan.

## 7. Data usage & kuota
- `NetworkStatsManager`: total hari ini Wi-Fi vs seluler, bucket harian
  7 hari, per-aplikasi hari ini (querySummary/queryDetailsForUid).
  Butuh Usage Access; tanpa izin semua permukaan usage menampilkan state
  izin, meter live tetap jalan.
- Cache hasil query (refresh saat layar dibuka + per jam), jangan query
  per detik.
- Kuota manual: ukuran GB + tanggal reset di DataStore; sisa dihitung dari
  pemakaian seluler sejak reset; notifikasi peringatan di 20% dan 5%
  (sekali per ambang per periode).

## 8. Widget (RemoteViews, layout XML)
- 4×2: kecepatan live + pemakaian hari ini. 2×2 kuota: sisa + progress.
  2×2 tes terakhir: down/up + "Tes lagi" (buka app ke Tes).
- Update di-push dari service, throttle: hanya saat bucket nilai berubah,
  maks tiap beberapa detik. Ikuti tema sistem sebisa RemoteViews.

## 9. Speedtest
- Endpoint Cloudflare: `https://speed.cloudflare.com/__down?bytes=N` dan
  `__up` (POST body). HttpURLConnection, multi-stream paralel (mis. 4),
  payload adaptif naik bertahap, warm-up dibuang, median dilaporkan.
- Ping/jitter: request kecil terjadwal (ICMP dibatasi Android);
  loaded latency diukur selama transfer (bufferbloat).
- Fase Ping → Turun → Naik, bisa dibatalkan (Berhenti), error jujur
  (jangan tampilkan angka bila gagal).
- Peringatan data sebelum mulai (tes cepat ~300–600 MB).
- Validasi target: hasil dalam ~10% dari Ookla/Cloudflare web di IndiHome
  300 Mbps user. Server sendiri (LibreSpeed) keputusan belakangan.

## 10. Icon (v24, disetujui — jangan redesign)
Adaptive icon: background biru `#0B57D0`; foreground vektor M putih solid
terpotong gelombang arus negatif, mata panah teal utuh di ujung kanan dengan
keyline biru memisahkannya dari stem; monochrome layer untuk themed icon.
Geometri acuan: `draw_mockup_v24.py` di folder design (grid 8 unit, mark di
dalam adaptive safe zone termasuk ujung panah, gelombang sine tunggal
amplitudo ~15/420, band ~30/420 di ketinggian 57%, stem M ~58/420,
inset M ~92/420). Varian gelap/monokrom/tanpa-panah ada di sheet v24.

## 11. Urutan kerja & acceptance
1. Scaffold + CI hijau (APK split terbit ke prerelease `debug`).
2. Meter service + indikator dinamis + notifikasi dua baris.
3. Pantau + Riwayat + Pengaturan (usage nyata, state izin jujur).
4. Widget ×3. 5. Onboarding. 6. Speedtest.
Acceptance per tahap: build CI hijau; tidak ada data palsu di permukaan mana
pun; indikator beralih arah sesuai hysteresis dan disc muncul saat seimbang;
poll berhenti saat layar mati (cek log/baterai); notifikasi tidak redraw
saat nilai sama; widget ter-update tanpa membuka app; onboarding bisa
dilewati semua dan app tetap berfungsi mode terbatas.
Verifikasi akhir di vivo V60 user (screenshot dari user adalah gate-nya,
seperti MangDrive/MangCopy): tampilan, indikator status bar nyata,
baterai <1%/hari, RAM service.

## 12. Aturan user yang mengikat
- Mockup dulu + persetujuan user sebelum UI baru/diubah (design ini sudah
  disetujui; perubahan visual apa pun minta persetujuan lagi).
- Nama file mockup/screenshot berversi (klien chat cache per nama file).
- Jangan push/merge main tanpa CI hijau di branch; jangan lampirkan APK.
- Bahasa balasan ke user: Inggris (default semua sesi), sapa "Sir".
  UI app tetap Indonesia.
- Jangan mengklaim selesai/fixed sebelum terverifikasi; laporkan hasil
  build dari halaman run yang di-refresh.
