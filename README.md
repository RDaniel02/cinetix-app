# CineTix

Sistem pemesanan tiket bioskop berbasis desktop, dikembangkan sebagai proyek akhir Pemrograman Berorientasi Objek (PBO). CineTix menyimulasikan pemilihan film, jadwal, reservasi kursi, pembayaran dan penerbitan e-ticket menggunakan JavaFX. Data disimpan secara lokal, tanpa database eksternal.

## Fitur

- Katalog empat film fiktif, poster, pencarian judul dan filter genre.
- Jadwal tujuh hari pada empat ruangan fisik, berdasarkan durasi film dengan jeda persiapan 20 menit.
- Denah kursi sesuai penayangan, maksimal enam kursi, reservasi 120 detik.
- Informasi klasifikasi usia SU, 13+, 17+, dan 21+ pada katalog, jadwal, dan checkout tanpa meminta usia penonton.
- Simulasi pembayaran tunai, e-wallet persisten dan kartu dengan validasi Luhn.
- E-ticket, ekspor struk TXT, riwayat lokal serta pencarian pesanan berdasarkan kode booking dan nomor HP.
- Penyimpanan state V3 dengan atomic replacement, locking dan perlindungan migrasi data lama.

Seluruh pelanggan dan pembayaran harus menggunakan data fiktif. Wallet dan pencarian pesanan bukan sistem akun terautentikasi atau layanan keuangan nyata.

## Menjalankan aplikasi

Prasyarat pengembangan: JDK 17+ (JavaFX 21.0.2), Maven, dan internet untuk pengunduhan dependency pertama. Gunakan JDK yang sama untuk `java`, `javac`, `jar`, `jpackage` dan Maven. Setelah clone/ekstrak, buka terminal di folder berisi `pom.xml`.

```cmd
java -version
mvn -version
mvn clean compile
mvn javafx:run
```

Jika memakai distribusi Windows app-image, ekstrak seluruh folder lalu buka `CineTix.exe`; runtime sudah disertakan bila packaging berhasil. Alternatif portable: jalankan `CineTix.bat` dengan Java 17+ x64. Jangan memisahkan EXE/JAR dari file pendamping.

## Studio dan harga

| Ruangan | ID | Kapasitas | Harga dasar | Jam mulai pertama |
|---|---|---:|---:|---|
| Regular 1 | REG-1 | 60 | Rp35.000 | 10:00 |
| Regular 2 | REG-2 | 60 | Rp35.000 | 10:30 |
| IMAX 1 | IMAX-1 | 128 | Rp50.000 | 12:00 |
| Premiere 1 | PREM-1 | 30 | Rp65.000 | 13:00 |

Tambahan per tiket: snack Rp25.000 atau snack + merchandise Rp75.000. Jadwal dimulai paling lambat 22:30; akhir film boleh melewati tengah malam. Penayangan yang diterbitkan menggunakan snapshot tetap. Saldo awal wallet demo Rp500.000 per nomor HP kanonik, tanpa top-up. Nomor kartu uji tetap `4111111111111111`, limit simulasi Rp5.000.000. Luhn bukan verifikasi rekening/kartu bank. Klasifikasi usia ditampilkan sebagai informasi; pemeriksaan kelayakan masuk studio berada di luar cakupan aplikasi. Usia dan tanggal lahir tidak dikumpulkan.

## Struktur proyek

```text
src/main/java/bioskop/
  model/        Film, Jadwal, Studio, Reservasi, TransactionState, Pemesanan
  service/      JadwalPlanner, PemesananService
  pembayaran/   Pembayaran, BayarTunai, BayarEWallet, BayarKartu
  tiket/        Tiket dan turunannya
  io/           FileManager, StateCodec, StrukPrinter
  util/         Validator, Format, Repository, AppPaths
  thread/       KursiTimer, PembayaranThread
  gui/          JavaFX, termasuk CekPesananView
  exception/    Exception khusus aplikasi
src/main/resources/  CSS dan poster lokal
data/                Katalog awal, runtime state (diabaikan Git)
tests/               Regression suite dan path tests
packaging/           Windows build script dan launcher
```

## Penerapan PBO

| Konsep | Contoh |
|---|---|
| Encapsulation | `Film`, `Pemesanan`, `Jadwal`, getter dan validasi |
| Abstraction & inheritance | `Studio` dan `Tiket` beserta turunannya |
| Interface & polymorphism | `Pembayaran` dan tiga metode simulasi, perhitungan tiket |
| Generics & collections | `Repository<T>`, List, Set, Map |
| String & exception | `Validator`, `StateCodec`, custom exceptions |
| Assertion | Invariant transaksi di service |
| Java I/O | `FileManager`, `StateCodec`, `StrukPrinter` |
| GUI & multithreading | JavaFX, `KursiTimer`, `PembayaranThread`, synchronization |

## Pengujian

Windows CMD:

```cmd
powershell -NoProfile -ExecutionPolicy Bypass -File .\tests\run-core-tests.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\tests\run-distribution-paths.ps1
mvn clean compile
mvn javafx:run
```

Linux:

```bash
bash tests/run-core-tests.sh -ea
bash tests/run-core-tests.sh
bash tests/run-distribution-paths.sh
```

Final RC (4.5.6): 95/95 core tests dengan/tanpa assertion, 4/4 path tests lulus pada Linux. 44 file Java lolos pemeriksaan sintaks; kompilasi penuh Maven dan runtime GUI Final RC belum diuji. Baseline 4.5.3 telah lulus 76/76 core, 4/4 path, dan kompilasi 43 file di Windows berdasarkan log pengguna. Empat pemanggilan deprecated constructor wallet dalam test suite disengaja untuk menguji nominal caller tidak dipercaya.

## Distribusi Windows

Setelah source dan GUI terbaru lulus acceptance, tutup aplikasi dan jalankan:

```cmd
powershell -NoProfile -ExecutionPolicy Bypass -File .\packaging\build-windows.ps1
```

Output baru di `dist/release-.../`. `-PortableOnly` membuat versi JAR/BAT saja. Jalankan hasil distribusi, uji transaksi/restart/ekspor secara offline, lalu zip seluruh folder yang sudah diuji. Packaging Final RC belum dijalankan. Jangan menggunakan executable Sprint 4 sebagai hasil rilis V3.

## Data dan kompatibilitas

- `film.txt` menyimpan katalog V2 (UUID film, judul, genre, durasi 30–300 menit, rating wajib SU/13+/17+/21+).
- `state-v3.txt` menyimpan manifest penayangan, booking, saldo dan hubungan booking ke penayangan. `state-v3.guard` menandai state yang sudah dibuat.
- Data V1 tanpa tanggal dan V2 lampau diarsipkan, file lama dan backup dipertahankan. V2 hari ini/mendatang ditolak sampai rekonsiliasi. Format data branch lain tidak diimpor otomatis.
- Cadangkan seluruh folder `data/` saat kedua aplikasi tertutup. Jangan menghapus guard atau mengedit state untuk reset demo; gunakan direktori proyek/distribusi baru dengan data awal bersih.
- Cek Pesanan mencocokkan kode booking dan HP kanonik pada satu record. Riwayat lokal tidak dilindungi login. E-ticket hasil pencarian menyamarkan HP di layar; ekspor TXT mempertahankan data struk lengkap. Jangan membagikan data pelanggan nyata.
- Luhn berlaku untuk pembayaran kartu baru. Rating film tetap divalidasi sebagai metadata, bukan syarat pembayaran. Format state V3 tidak berubah.
- Apabila hasil commit tidak pasti, tutup aplikasi dan rekonsiliasi setelah restart. Jangan mencoba membayar lagi sebelum status transaksi jelas.

## Kontribusi

Pengembangan melanjutkan source awal proyek CineTix. Konsep studio fisik, wallet, Luhn, informasi klasifikasi usia dan pencarian pesanan terinspirasi dari branch `perbaikan-logika-pemesanan` (referensi commit `33d6db4`), dengan implementasi dan reliability layer berbasis Sprint 4/V3. Review kelompok diperlukan sebelum merge.
