# CineTix - Sistem Pemesanan Tiket Bioskop (Java + JavaFX)

## Panduan Cepat untuk Anggota Kelompok (pemula)

Lakukan berurutan. Langkah 1 dan 2 cukup sekali per komputer.

**1. Pasang JDK 17 atau lebih baru**
- Unduh dari https://adoptium.net (pilih versi 17 atau 21), lalu pasang.
- Cek di terminal: `java -version` harus menampilkan angka 17 atau lebih.

**2. Pasang Maven**
- Unduh "Binary zip archive" dari https://maven.apache.org/download.cgi, ekstrak, lalu tambahkan folder `bin`-nya ke PATH
  (panduan resmi: https://maven.apache.org/install.html).
- Tutup dan buka lagi terminal, lalu cek: `mvn -version` harus menampilkan versi Maven dan Java 17+.

**3. Ambil proyek**
- Clone repository lewat GitHub Desktop (File > Clone repository), atau ekstrak zip.

**4. Jalankan**
- Buka terminal **di folder yang berisi file `pom.xml`**
  (di VS Code: menu Terminal > New Terminal setelah File > Open Folder).
- Ketik: `mvn javafx:run`
- Pertama kali butuh internet dan beberapa menit karena mengunduh JavaFX. Setelah itu jauh lebih cepat.
- Jendela aplikasi CineTix akan terbuka. Untuk menutup, tutup jendelanya.

## Kebutuhan
- JDK 17 atau lebih baru
- Maven (cara termudah), atau IDE + JavaFX SDK 21

## Cara menjalankan

### Opsi 1: Maven (disarankan)
```
mvn clean javafx:run
```
Assertion sudah aktif (opsi `-ea` di pom.xml).

### Opsi 2: IntelliJ / Eclipse / NetBeans tanpa Maven
1. Unduh JavaFX SDK dari https://gluonhq.com/products/javafx/
2. Tambahkan folder `lib` JavaFX ke library proyek
3. Main class: `bioskop.Main`
4. VM options:
   `--module-path /path/ke/javafx-sdk/lib --add-modules javafx.controls -ea`
5. Tandai `src/main/resources` sebagai Resources Root (agar style.css terbaca)

## Data
- `data/film.txt` dan `data/pemesanan.txt` dibuat otomatis di folder tempat program dijalankan
- Struk tersimpan di folder `struk/`

## Peta materi
| Materi | Lokasi |
|---|---|
| OOP Introduction | `model/*` |
| Variables | `Film` (static, final, instance), variabel lokal di seluruh kode |
| Inheritance | `Studio` -> `StudioRegular`/`StudioIMAX`/`StudioPremiere`; `Tiket` -> `TiketBiasa`/`TiketSnack`/`TiketSnackMerchandise` |
| Encapsulation | atribut private + getter/setter bervalidasi (`Film`, `Pemesanan`) |
| Polymorphism | overriding `hitungHarga()`, overloading `hitungTotal()`, `Pembayaran` |
| Abstraction | abstract class `Studio`, `Tiket`; interface `Pembayaran` |
| String | `Validator`, `StrukPrinter`, `Format`, `Pemesanan.toCsv()` |
| Generics & Collections | `Repository<T>`, `List`, `Set`, `HashMap`, `Comparator` |
| Exceptions & Assertions | paket `exception`, `try-catch-finally`, `assert` di `Tiket` dan `PemesananService` |
| Java IO | `FileManager`, `StrukPrinter` |
| Java GUI | paket `gui` (JavaFX) |
| Multithreading | `KursiTimer`, `PembayaranThread`, `synchronized` di `Jadwal` dan `PemesananService` |

## Alur dibaca untuk belajar
`model` -> `tiket` -> `pembayaran` -> `exception` -> `util` -> `io` -> `service` -> `thread` -> `gui`

## Mengubah daftar film (tanpa GUI admin)
Cadangkan data dan tutup aplikasi terlebih dahulu. Pada V2, format `film.txt` ialah `V2|UUID|judul|genre|durasi|rating`. Pertahankan UUID saat mengubah judul atau metadata. Untuk menambah film baru, buat UUID unik (PowerShell: `[guid]::NewGuid().ToString()`) dan satu baris V2. Judul dan UUID harus unik. Poster fallback lokal tersedia untuk film selain empat film asli. Jangan mengubah harga/jam ketika ada riwayat lama tanpa strategi kompatibilitas.

## Harga dan kapasitas
Harga tiket ditentukan oleh studio (satu tempat saja, jadi tampilan jadwal dan total pembayaran selalu sama):
| Studio | Harga | Kursi | Lokasi di kode |
|---|---|---|---|
| Regular | Rp35.000 | 6 x 10 = 60 | `model/StudioRegular.java` |
| IMAX | Rp50.000 | 8 x 16 = 128 | `model/StudioIMAX.java` |
| Premiere | Rp65.000 | 5 x 6 = 30 | `model/StudioPremiere.java` |

Paket tambahan (harga per tiket): snack Rp25.000, snack + merchandise Rp75.000.
Ubah di `tiket/TiketSnack.java` dan `tiket/TiketSnackMerchandise.java`.

## Jadwal
Tiap studio ada di ruangan berbeda, jadi boleh tayang di jam yang sama. Jam tayang per hari (per film):
| Studio | Jam tayang |
|---|---|
| Regular (paling sering) | 10:00, 12:30, 15:00, 17:30, 20:00, 22:30 |
| IMAX | 13:00, 16:30, 20:00 |
| Premiere (paling jarang) | 14:00, 19:00 |

Ubah jamnya lewat konstanta `JAM_REGULAR`, `JAM_IMAX`, dan `JAM_PREMIERE` di `service/PemesananService.java`
(tambah atau kurangi isi array untuk mengubah frekuensi tayang).
Catatan penyederhanaan: tiap film dianggap punya ruang studionya sendiri, jadi aplikasi tidak memeriksa bentrok antar film dalam satu ruangan.

Sprint 3 memakai jadwal hari lokal mesin hingga enam hari berikutnya. Jam yang sudah lewat ditolak di service. Sebelum menjalankan versi baru dengan data lama, cadangkan seluruh `data/`. Migrasi V1 otomatis, membuat `film.txt.v1.bak` dan `pemesanan.txt.v1.bak` bila diperlukan, kemudian mengganti masing-masing file secara atomik. Booking lama tanpa tanggal menjadi arsip dan tidak menahan kursi tanggal baru; kode booking dipertahankan. Jangan menghapus backup. Format lama tidak dapat dipakai oleh Sprint 2 setelah migrasi; gunakan salinan backup terpisah jika perlu rollback. Jika format rusak, konflik booking ditemukan, atau aplikasi kedua membuka direktori sama, startup ditolak.

## Masalah umum
| Pesan / gejala | Penyebab dan solusi |
|---|---|
| `mvn is not recognized` / `command not found: mvn` | Maven belum terpasang atau belum ada di PATH. Ulangi langkah 2, lalu buka terminal baru. |
| `java is not recognized` | JDK belum terpasang atau belum ada di PATH. Ulangi langkah 1. |
| `JAVA_HOME is not defined correctly` | Atur variabel lingkungan `JAVA_HOME` ke folder JDK (contoh: `C:\Program Files\Eclipse Adoptium\jdk-17...`). |
| `invalid target release: 17` atau `release version 17 not supported` | Versi JDK terlalu lama. Pasang JDK 17 atau lebih baru. |
| `No POM in this directory` | Terminal dibuka di folder yang salah. Pindah ke folder yang berisi `pom.xml`. |
| `JavaFX runtime components are missing` | Program dijalankan langsung dari tombol Run IDE tanpa pengaturan JavaFX. Jalankan lewat `mvn javafx:run`. |
| Gagal mengunduh dependency | Cek koneksi internet, lalu ulangi perintahnya. |
| Ingin data demo baru | Gunakan salinan proyek/direktori terpisah dengan data film bawaan; jangan menghapus data transaksi asli. |

## Sprint 3 — core dan feature regression
Jalankan `powershell -NoProfile -ExecutionPolicy Bypass -File .\tests\run-core-tests.ps1` (Windows) atau `bash tests/run-core-tests.sh` (Linux). Tidak memerlukan Maven/JavaFX; memakai direktori sementara. Suite meliputi 45 skenario: 32 regresi (R01 diperbarui dari 44 menjadi 308 slot teoritis), 13 fitur. Linux JDK 21: 45 PASS dengan dan tanpa assertion. Sprint 2 telah lulus 32/32, compile 39 file dan startup di Windows JDK 25.0.2/Maven 3.10.2. Sprint 3 belum dikompilasi penuh atau dijalankan di GUI Windows. Jalankan ulang tiga perintah pada bagian awal; panduan QA di docs paket.

Pembayaran hanya simulasi. Gunakan nama, nomor HP dan kode kartu fiktif (0000000000000001). Jangan edit data ketika aplikasi berjalan. `data/.cinetix.lock` boleh tetap ada setelah keluar; lock OS otomatis dilepas, keberadaan file bukan tanda instance aktif. Jika hasil commit ambigu, jangan langsung mengulang pembayaran; tutup aplikasi dan periksa riwayat serta backup. Tidak ada jaminan terhadap listrik mati atau filesystem yang tidak mendukung atomic move.

## Sprint 4 release candidate — Windows distribution

Source validation: `powershell -NoProfile -ExecutionPolicy Bypass -File .\tests\run-core-tests.ps1`, then `powershell -NoProfile -ExecutionPolicy Bypass -File .\tests\run-distribution-paths.ps1`, `mvn clean compile`, `mvn javafx:run`.
After closing the GUI, execute `powershell -NoProfile -ExecutionPolicy Bypass -File .\packaging\build-windows.ps1`. It creates a new release folder under `dist/`, portable JAR/BAT and optionally jpackage app-image. Portable requires Java 17+ x64. App-image contains its own runtime if successfully built. Run and validate the complete folder before submission. This script has not been executed on Windows RC yet. Data is relative to packaged JAR/application root or dev working directory; backup old data before copying. Feature freeze, no changes to business rules.
