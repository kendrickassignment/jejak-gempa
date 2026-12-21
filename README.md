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

`LegacyMigration.kt` membaca database lama, mengimpor lalu memeriksa seluruh baris sebelum menghapus file lama. Jangan hapus data aplikasi jika pembaruan gagal. Kehilangan kunci membuat data lokal tak dapat dipulihkan.

### TLS

`core/data/remote/BmkgTransport.kt` menggunakan OkHttp CertificatePinner untuk [www.bmkg.go.id](https://www.bmkg.go.id/publik/gempa/dirasakan), pin SPKI sertifikat server dan penerbit Google Trust Services WE1. Redirect dan HTTP tanpa TLS dinonaktifkan. Rotasi kedua kunci memerlukan pembaruan aplikasi.

### Obfuscation

`app/build.gradle.kts` dan `app/proguard-rules.pro` mengaktifkan R8, minifikasi dan penyusutan resource pada release. Simpan mapping.txt secara privat untuk menerjemahkan stack trace. Artefak rilis perlu ditandatangani pengembang untuk distribusi.

### Cadangan

Manifest dan `data_extraction_rules.xml` mengecualikan database dari backup cloud serta transfer perangkat.

## Verifikasi

[GitHub Actions](https://github.com/kendrickassignment/jejak-gempa/actions/workflows/android.yml) menjalankan unit test, laporan cakupan JaCoCo untuk core, ktlint, Android Lint, pemeriksaan kategori Performance, APK debug, dan bundel release. CI gagal jika laporan Android Lint memuat peringatan, error, atau temuan Performance dengan tingkat keparahan apa pun. Job kedua menguji kedua split pada emulator API 35. Laporan tersedia di bagian Artifacts masing-masing run.

LeakCanary aktif di debug. `JourneyTest.kt` memakai DetectLeaksAfterTestSuccess sesudah ActivityScenario ditutup. Pengujian mengisi database lama dengan data simulasi, menggunakan database aktual dan mengganti sinkronisasi jaringan agar hasil konsisten. Tes memeriksa migrasi, tampilan portrait dan landscape, detail, simpan, navigasi ke fitur favorit dan hapus. Gunakan emulator uji baru tanpa data aplikasi saat menjalankan tes. Tangkapan layar pengujian memakai data simulasi.

Untuk pemeriksaan tambahan di Android Studio, gunakan **Code → Inspect Code → Whole project** dan periksa kategori Performance. Jalankan juga skenario kehilangan koneksi, pembaruan manual, perbesaran font, dan tombol kembali sistem.
