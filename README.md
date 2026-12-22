# Jejak Gempa

[![Android CI](https://github.com/kendrickassignment/jejak-gempa/actions/workflows/android.yml/badge.svg)](https://github.com/kendrickassignment/jejak-gempa/actions/workflows/android.yml)

Jejak Gempa membantu pembaca mencari [laporan gempa dirasakan dari BMKG](https://www.bmkg.go.id/data/gempabumi) berdasarkan lokasi pusat gempa atau wilayah yang merasakan guncangan. Daftar memuat hingga 15 laporan terakhir. Favorit tetap bisa dibaca ketika laporan keluar dari daftar atau perangkat offline. Aplikasi ini bukan layanan peringatan dini.

## Menjalankan aplikasi

Buka folder yang berisi `settings.gradle.kts` di Android Studio yang mendukung AGP 9.5.3. Gunakan Gradle JDK 21, Android SDK Platform 37.2 dan Build Tools 37.0.0. Jalankan konfigurasi **app** dengan **favorite** di *Dynamic features to deploy* pada Android 8.0 (API 26) atau lebih baru. Koneksi diperlukan saat pertama kali memuat katalog. Tidak ada token API atau izin lokasi.

Di Windows gunakan `.\gradlew.bat`. Di Linux atau macOS gunakan `./gradlew` atau `sh gradlew`.

```sh
./gradlew styleCheck :app:testDebugUnitTest :core:testDebugUnitTest :core:createDebugUnitTestCoverageReport
./gradlew assembleDebug :app:lintDebug :app:bundleRelease
python3 ci/check-performance.py
```

`assembleDebug` menghasilkan dua APK yang dipasang bersamaan. Jika memasang dari terminal, gunakan perangkat uji dan jalankan perintah berikut dari akar proyek.

```sh
adb install-multiple -r app/build/outputs/apk/debug/app-debug.apk favorite/build/outputs/apk/debug/favorite-debug.apk
```

## Alur data

- **core/domain** berisi model Quake, kontrak repository, filter dan use case Kotlin. Domain tidak mengenal Android maupun implementasi data.
- **core/data** mengubah QuakeDto dari Retrofit menjadi QuakeEntity. Transaksi Room mempertahankan favorit dan data terakhir saat koneksi gagal. ID dinormalisasi dari waktu kejadian UTC karena API tidak menyediakan ID. Koreksi waktu sumber dapat menghasilkan entri baru.
- **core/di** mendaftarkan API, penyimpanan terenkripsi, dan repository sebagai singleton Koin. Use case menggunakan factory. ViewModel memiliki scope fragment.
- **app** memetakan Quake ke QuakeUi, mengoleksi StateFlow sesuai lifecycle serta mengelola daftar, detail dan navigasi. SavedStateHandle menyimpan kata pencarian dan filter.
- **favorite** adalah dynamic feature install-time. DynamicNavHostFragment mengenali moduleName favorite. ReportRoute memusatkan argumen ID laporan untuk kedua tab.
- Tampilan mengikuti tema terang atau gelap perangkat. Ketuk kartu untuk melihat detail, menyimpan atau menghapus favorit, membuka koordinat di peta dan membagikan laporan beserta tanggal dan sumber. Aplikasi eksternal hanya dibuka atas tindakan pengguna.

## Perlindungan data

### Enkripsi

`core/data/local/EncryptedStore.kt` memasang SQLCipher di Room pada dispatcher IO. `DatabaseKey.kt` membungkus 32 byte acak per instalasi dengan AES-256-GCM Android Keystore. Hanya hasil pembungkusan yang ditulis ke direktori noBackupFilesDir.

### Pembaruan dari 1.0

`LegacyMigration.kt` membaca database lama, mengimpor lalu memeriksa seluruh baris sebelum menghapus file lama. Jangan hapus data aplikasi jika pembaruan gagal. Jika kunci tidak bisa digunakan, daftar dan favorit menunggu pemulihan. **Coba lagi** tidak menghapus apa pun. Pengguna dapat membatalkan dialog. Jika pengguna menyetujui, aplikasi memeriksa ulang kerusakan sebelum bertindak. Kunci yang hilang membutuhkan penyimpanan terenkripsi baru. Bila impor gagal, pilihan lanjut tanpa data lama hanya menghapus sumber lama. Kegagalan sementara tidak menawarkan penghapusan.

### TLS dan rotasi pin

OkHttp CertificatePinner di `core/data/remote/BmkgTransport.kt` memeriksa SHA-256 SPKI untuk [www.bmkg.go.id](https://www.bmkg.go.id/publik/gempa/dirasakan) setelah validasi TLS dan nama host. Redirect dinonaktifkan. Pada 22 Desember 2026 server menyediakan dua rantai dengan kunci berbeda, ECDSA melalui [WE1](https://i.pki.goog/we1.pem) dan GTS Root R4, serta RSA melalui [WR1](https://i.pki.goog/wr1.pem) dan GTS Root R1. Keduanya dikelola Google Trust Services. Pin alternatif hanya berlaku saat server menyajikan jalur yang cocok. Aplikasi tidak memaksa negosiasi ulang dengan algoritme lebih lemah.

1. Periksa kedua rantai setiap minggu, sebelum rilis, dan saat ada pemberitahuan rotasi. Jalankan `python3 ci/check-pins.py` di Ubuntu atau mulai Android CI melalui menu Actions. Bandingkan kunci dengan sertifikat penerbit resmi dan konfirmasi jalur baru dengan pengelola layanan.
2. Sebelum pergantian, tambahkan pin terverifikasi untuk jalur baru dan pertahankan pin lama. Sesuaikan daftar pin transisi dan pengujian di CI. Rilis dengan masa tumpang tindih dan uji APK teroptimasi di perangkat.
3. Setelah migrasi server dan adopsi aplikasi terkonfirmasi, hapus pin usang sambil mempertahankan cadangan independen. Jika server berubah mendadak ke jalur lain, pertahankan validasi, gunakan data lokal, verifikasi jalur baru dan kirim pembaruan. Jangan menerima pin otomatis dari koneksi yang gagal.

### Obfuscation

`app/build.gradle.kts` dan `app/proguard-rules.pro` mengaktifkan R8, minifikasi dan penyusutan resource pada release. Simpan mapping.txt secara privat untuk menerjemahkan stack trace. Artefak rilis perlu ditandatangani pengembang untuk distribusi.

### Cadangan

Manifest dan `data_extraction_rules.xml` mengecualikan database dari backup cloud serta transfer perangkat.

## Verifikasi

[GitHub Actions](https://github.com/kendrickassignment/jejak-gempa/actions/workflows/android.yml) menjalankan unit test, laporan cakupan JaCoCo untuk core, ktlint, Android Lint, pemeriksaan kategori Performance, APK debug, dan bundel release. CI gagal jika laporan Android Lint memuat peringatan, error, atau temuan Performance dengan tingkat keparahan apa pun. CodeQL memeriksa Kotlin dan Java dengan kueri security-extended. Job perangkat menguji kedua split pada emulator API 35. Laporan tersedia di bagian Artifacts masing-masing run.

LeakCanary aktif di debug. `JourneyTest.kt` memakai DetectLeaksAfterTestSuccess sesudah ActivityScenario ditutup. Pengujian mengisi database lama dengan data simulasi, menggunakan database aktual dan mengganti sinkronisasi jaringan agar hasil konsisten. Tes memeriksa migrasi, tampilan portrait dan landscape, detail, simpan, navigasi ke fitur favorit dan hapus. Gunakan emulator uji baru tanpa data aplikasi saat menjalankan tes. Tes juga memeriksa pembatalan dan persetujuan pemulihan, serta navigation rail di landscape.

Setelah uji debug, CI memasang kedua APK release dengan tanda tangan sementara pada emulator bersih. `ci/release.sh` memeriksa laporan, magnitudo dan waktu sinkron dari jaringan nyata. Uji ini memerlukan akses ke BMKG. Gambar release berasal dari layanan nyata. Gambar debug memakai data simulasi.

Untuk pemeriksaan tambahan di Android Studio, gunakan **Code → Inspect Code → Whole project** dan periksa kategori Performance. Jalankan juga skenario kehilangan koneksi, pembaruan manual, perbesaran font, dan tombol kembali sistem.
