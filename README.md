# Check-in Lokasi (Android native)

Aplikasi Android asli yang mencatat lokasimu sendiri secara berkala (default 30 menit)
lewat **foreground service**, dengan notifikasi aktif yang **selalu terlihat** selama
berjalan dan tombol **Hentikan** langsung di notifikasi itu maupun di dalam aplikasi.

Ini project source code, bukan file APK jadi — kamu compile sendiri lewat Android
Studio di komputermu (prosesnya di bawah), supaya kamu juga bisa membaca dan
mengubah kodenya kapan pun.

## Yang perlu disiapkan
- Android Studio versi terbaru (sudah termasuk JDK 17 dan Gradle).
- HP Android untuk uji coba (atau emulator, tapi GPS emulator kurang realistis).

## Cara build

### Opsi A — otomatis lewat GitHub Actions (tanpa install apa pun)
1. Buat repository baru di GitHub (publik atau privat), lalu upload seluruh isi
   folder `CheckinLokasi` ini ke sana (lewat web GitHub "Add file → Upload
   files", atau `git init && git add . && git commit -m "init" && git push`).
2. Buka tab **Actions** di repository tersebut. Workflow `Build APK` akan
   otomatis berjalan setiap ada push ke branch `main`/`master` (file sudah
   disiapkan di `.github/workflows/build-apk.yml`). Bisa juga dipicu manual
   lewat tombol **Run workflow**.
3. Tunggu sampai selesai (beberapa menit) — GitHub akan memasang Android SDK,
   Gradle, dan mengompilasi APK di server mereka.
4. Buka hasil run yang sukses → scroll ke bagian **Artifacts** → unduh
   `checkin-lokasi-debug-apk.zip`, ekstrak, isinya `app-debug.apk` siap
   diinstal langsung di HP (perlu mengizinkan "instal dari sumber tidak
   dikenal" karena APK ini belum didaftarkan ke Play Store).

### Opsi B — build manual lewat Android Studio
1. Buka Android Studio → **Open** → pilih folder `CheckinLokasi` ini.
2. Tunggu proses **Gradle Sync** selesai (Android Studio akan mengunduh dependency
   dan melengkapi `gradlew` secara otomatis saat sync pertama).
3. Sambungkan HP lewat USB (aktifkan **USB debugging** di Opsi Pengembang), lalu
   tekan tombol ▶ Run di Android Studio. Atau untuk file APK:
   **Build → Build Bundle(s) / APK(s) → Build APK(s)**, hasilnya ada di
   `app/build/outputs/apk/debug/app-debug.apk`.

## Struktur project
```
app/src/main/java/com/geostamp/checkin/
  MainActivity.kt            UI utama: tombol mulai/berhenti, interval, riwayat, ekspor CSV
  CheckinAdapter.kt          Daftar riwayat di RecyclerView
  service/LocationCheckinService.kt   Foreground service: loop check-in berkala + notifikasi
  data/CheckinEntry.kt       Model satu baris riwayat (Room entity)
  data/CheckinDao.kt         Query database
  data/CheckinDatabase.kt    Database Room lokal (checkin.db di penyimpanan aplikasi)
  util/CsvExporter.kt        Membuat & membagikan file CSV
app/src/main/res/            Layout, warna, string, ikon
```

## Izin yang diminta, dan kenapa
- **Lokasi presisi & kasar** — untuk mencatat koordinat.
- **Lokasi latar belakang** (Android 10+) — supaya tetap tercatat saat aplikasi
  diminimalkan, bukan hanya saat layar terbuka. Diminta terpisah setelah izin
  lokasi dasar disetujui, sesuai aturan Android.
- **Notifikasi** (Android 13+) — supaya status "sedang aktif" bisa ditampilkan.
- **Foreground service + foreground service lokasi** — wajib dideklarasikan
  supaya Android mengizinkan layanan mencatat lokasi tetap berjalan, dan
  **mewajibkan** notifikasi permanen selama itu terjadi. Ini aturan sistem, bukan
  pilihan kita — dengan sengaja supaya pelacakan selalu terlihat oleh pemilik HP.

## Supaya tidak dimatikan OS di tengah jalan
Setelah menjalankan aplikasi, buka pengaturan Android:
**Setelan → Baterai → Check-in Lokasi → Tanpa batas / Unrestricted**
(nama menu berbeda tiap merek HP — Xiaomi/Oppo/Vivo punya manajer baterai sendiri
yang cukup agresif mematikan aplikasi latar belakang). Ini pengaturan bawaan
Android yang kamu kontrol sendiri, bukan sesuatu yang disembunyikan aplikasi.

## Batasan yang tetap ada
- Jika kamu **paksa berhenti (force stop)** aplikasi dari Setelan → Aplikasi,
  Android menghentikan semua proses dan layanan termasuk notifikasinya — ini
  berlaku untuk semua aplikasi Android tanpa kecuali, termasuk Google Maps,
  dan memang dirancang begitu supaya pengguna selalu punya kendali penuh.
  Selama kamu tidak force-stop, service ini didesain `START_STICKY` sehingga
  Android akan mencoba menghidupkannya lagi jika sempat dibunuh karena
  kekurangan memori.
- Menghapus cache/data aplikasi menghapus riwayat check-in tersimpan (database
  lokal) dan mematikan layanan — sesuai yang kamu minta sebelumnya.

## Checklist pengujian
1. Install, buka aplikasi, tekan **Mulai** → izin lokasi & notifikasi diminta
   satu per satu, lalu (Android 10+) izin lokasi latar belakang.
2. Setelah disetujui semua, notifikasi "Check-in lokasi sedang aktif" muncul
   dan tidak bisa di-swipe hilang.
3. Pilih interval **5 menit** dulu untuk uji cepat, tunggu, pastikan riwayat
   baru muncul otomatis di daftar dan notifikasi ter-update ("Check-in
   terakhir HH:mm ...").
4. Minimalkan aplikasi (tombol Home, bukan swipe close) → tunggu satu siklus,
   pastikan tetap tercatat.
5. Tekan **Hentikan** di notifikasi → service berhenti, notifikasi hilang.
6. Tekan **Ekspor CSV** → pastikan share sheet Android muncul dan file bisa
   dibuka di Spreadsheet/Excel.
7. Uji dengan GPS/lokasi perangkat dimatikan → pastikan baris "lokasi tidak
   tersedia" tersimpan tanpa membuat aplikasi crash.

Belum saya uji langsung di perangkat fisik (tidak tersedia di lingkungan ini),
jadi mohon jalankan checklist di atas dan kabari kalau ada error saat build
atau perilaku yang tidak sesuai — saya bantu perbaiki.
