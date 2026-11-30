# CineTix

**Sistem Pemesanan Tiket Bioskop Berbasis Desktop**

![Java](https://img.shields.io/badge/Java-17%2B-orange)
![JavaFX](https://img.shields.io/badge/JavaFX-21.0.2-blue)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36)

CineTix merupakan aplikasi desktop untuk menyimulasikan proses pemesanan tiket bioskop, mulai dari memilih film dan jadwal tayang hingga melakukan pembayaran dan menerima e-ticket. Aplikasi ini dikembangkan menggunakan Java dan JavaFX sebagai proyek akhir mata kuliah Pemrograman Berorientasi Objek (PBO).

CineTix menerapkan konsep OOP pada pengelolaan film, studio, tiket, dan transaksi, serta menggunakan penyimpanan lokal berbasis file teks tanpa memerlukan database eksternal.

## Fitur Utama

- **Katalog film** — menampilkan poster, genre, durasi, dan rating film, dilengkapi pencarian judul dan filter genre.
- **Jadwal tayang** — menyediakan pilihan tanggal selama tujuh hari, jam tayang, serta studio Regular, IMAX, dan Premiere.
- **Reservasi kursi** — denah kursi interaktif, maksimal enam kursi per transaksi, dengan batas waktu reservasi dua menit.
- **Paket tiket** — tiket biasa, tiket dengan snack, serta tiket dengan snack dan merchandise.
- **Pembayaran** — simulasi pembayaran tunai, e-wallet, dan kartu, termasuk validasi nominal dan perhitungan uang kembalian.
- **E-ticket dan riwayat** — menampilkan detail transaksi, kode booking, ekspor struk TXT, serta riwayat pemesanan yang dapat dicari.
- **Keandalan transaksi** — validasi kursi, pencegahan double booking, sinkronisasi proses pembayaran, dan penyimpanan file dengan penggantian atomik.

## Alur Pemesanan

```mermaid
flowchart LR
    A[Katalog film] --> B[Pilih jadwal]
    B --> C[Pilih kursi]
    C --> D[Checkout]
    D --> E[Pembayaran]
    E --> F[E-ticket]
```

Pemesanan yang berhasil disimpan secara lokal dan dapat dilihat kembali melalui halaman riwayat transaksi.

> **Catatan:** Seluruh pembayaran merupakan simulasi akademik. Gunakan nama, nomor HP, dan data pembayaran fiktif. Untuk metode kartu, gunakan nomor kartu demo `0000000000000001`.

## Teknologi

| Teknologi | Penggunaan |
| --- | --- |
| Java 17+ | Bahasa pemrograman dan logika aplikasi |
| JavaFX 21.0.2 | Antarmuka desktop dan event handling |
| CSS | Tema antarmuka Dark & Gold |
| Maven | Manajemen dependency dan kompilasi |
| Java I/O | Penyimpanan data dan ekspor struk |
| jpackage | Pembuatan distribusi Windows dengan runtime Java bawaan |

## Menjalankan Aplikasi

### Opsi 1 — Melalui Source Code (Maven)

**Prasyarat:**

- [JDK 17 atau lebih baru](https://adoptium.net/) (JDK 21 merupakan pilihan yang sesuai).
- [Apache Maven](https://maven.apache.org/download.cgi), dengan folder `bin` tersedia di PATH.
- Git, jika mengambil proyek melalui repository.
- Koneksi internet untuk mengunduh dependency pada build pertama.

Periksa instalasi Java dan Maven:

```bash
java -version
javac -version
mvn -version
```

Clone repository, atau unduh dan ekstrak ZIP source code. Untuk repository private, pastikan akun GitHub memiliki akses.

```bash
git clone https://github.com/RDaniel02/cinetix-app.git
cd cinetix-app
mvn clean javafx:run
```

Jalankan perintah Maven dari direktori yang berisi `pom.xml`. Assertion diaktifkan melalui opsi `-ea` pada konfigurasi Maven.

### Opsi 2 — Distribusi Windows

Apabila paket aplikasi Windows sudah tersedia, ekstrak seluruh folder ke lokasi yang dapat ditulis, seperti Documents atau `D:\Projects`.

| Distribusi | Cara menjalankan | Kebutuhan runtime |
| --- | --- | --- |
| Standalone app-image | Buka `CineTix.exe` | Runtime Java disertakan |
| Portable JAR | Buka `CineTix.bat` | Java 17+ x64 terpasang |

Jangan memisahkan EXE atau JAR dari file pendampingnya. Aplikasi hasil distribusi dirancang untuk berjalan tanpa IDE dan Maven. Validasi runtime distribusi diperlukan sebelum paket dinyatakan siap dirilis.

### Opsi 3 — Melalui IDE tanpa Maven

1. Unduh [JavaFX SDK 21](https://gluonhq.com/products/javafx/) dan tambahkan folder `lib` ke library proyek.
2. Gunakan `bioskop.Main` sebagai main class dan tandai `src/main/resources` sebagai resources root.
3. Tambahkan VM options berikut, lalu sesuaikan lokasi SDK dengan komputer masing-masing.

```text
--module-path "path/ke/javafx-sdk/lib" --add-modules javafx.controls -ea
```

## Harga Tiket dan Jadwal

| Studio | Harga dasar | Kapasitas | Jam tayang |
| --- | ---: | ---: | --- |
| Regular | Rp35.000 | 60 (6 × 10) | 10:00, 12:30, 15:00, 17:30, 20:00, 22:30 |
| IMAX | Rp50.000 | 128 (8 × 16) | 13:00, 16:30, 20:00 |
| Premiere | Rp65.000 | 30 (5 × 6) | 14:00, 19:00 |

| Paket | Tambahan harga per tiket |
| --- | ---: |
| Tiket biasa | Rp0 |
| Snack | Rp25.000 |
| Snack + Merchandise | Rp75.000 |

Harga akhir merupakan harga dasar studio ditambah biaya paket, dikalikan jumlah tiket. Jadwal tersedia mulai dari hari ini hingga enam hari berikutnya berdasarkan waktu lokal komputer. Jadwal yang sudah lewat tidak dapat dipesan.

Untuk menyederhanakan simulasi, setiap film diasumsikan memiliki ruang studionya sendiri. Aplikasi belum menangani konflik jadwal antarfilm dalam ruang fisik yang sama.

## Struktur Proyek

```text
cinetix-app/
├── src/main/
│   ├── java/bioskop/
│   │   ├── Main.java
│   │   ├── model/          # Entitas film, studio, jadwal, kursi, reservasi
│   │   ├── tiket/          # Jenis dan perhitungan harga tiket
│   │   ├── pembayaran/     # Implementasi metode pembayaran
│   │   ├── service/        # Logika bisnis pemesanan
│   │   ├── io/             # Penyimpanan data dan ekspor struk
│   │   ├── thread/         # Timer dan proses pembayaran
│   │   ├── exception/      # Custom exceptions
│   │   ├── util/           # Validasi, repository, format, lokasi data
│   │   └── gui/            # Halaman dan navigasi JavaFX
│   └── resources/          # CSS dan poster film
├── data/                   # Katalog film dan data lokal
├── tests/                  # Automated regression tests
├── packaging/              # Script distribusi Windows
├── pom.xml
└── README.md
```

## Penerapan Konsep PBO

| Konsep | Implementasi |
| --- | --- |
| Class & Object | `Film`, `Kursi`, `Pelanggan`, `Pemesanan` |
| Variables | Variabel static, final, instance, dan lokal pada `Film` dan class lainnya |
| Encapsulation | Atribut private, validasi setter `Film`, dan defensive copy `Pemesanan` |
| Inheritance | `StudioRegular`, `StudioIMAX`, `StudioPremiere`; serta turunan `Tiket` |
| Abstraction & Interface | Abstract class `Studio` dan `Tiket`, interface `Pembayaran` |
| Polymorphism | Implementasi `hitungHarga()` dan berbagai metode pembayaran |
| Overriding & Overloading | `hitungHarga()`, `hitungHarga(int)`, serta `hitungTotal()` |
| String | Validasi input, pemformatan struk, dan serialisasi `toCsv()` |
| Generics & Collections | `Repository<T>`, `List`, `Set`, `Map`, dan `Comparator` |
| Exceptions & Assertions | Package `exception`, penanganan kegagalan I/O, serta `assert` |
| Java I/O | `FileManager` dan `StrukPrinter` |
| Java GUI | `MainApp` dan halaman JavaFX pada package `gui` |
| Multithreading & Synchronization | `KursiTimer`, `PembayaranThread`, dan method `synchronized` |

Urutan yang disarankan untuk mempelajari kode adalah `model` → `tiket` → `pembayaran` → `exception` → `util` → `io` → `service` → `thread` → `gui`.

## Penyimpanan dan Konfigurasi Data

CineTix menggunakan file teks UTF-8 dengan pemisah `|` untuk menyimpan data secara lokal.

| File / folder | Isi |
| --- | --- |
| `data/film.txt` | Katalog film |
| `data/pemesanan.txt` | Riwayat transaksi |
| `struk/` | Struk transaksi hasil ekspor |

Lokasi penyimpanan mengikuti direktori kerja pada mode development, direktori JAR pada mode portable, atau folder utama app-image. File yang diperlukan akan dibuat saat aplikasi membutuhkan data tersebut. Data transaksi dan hasil build lokal tidak disertakan dalam commit pengembangan.

<details>
<summary>Mengelola katalog, harga, dan jadwal</summary>

Tutup aplikasi dan cadangkan folder `data/` sebelum mengedit file. Format katalog versi V2:

```text
V2|UUID|judul|genre|durasi|rating
```

Pertahankan UUID saat memperbarui metadata film. Untuk menambahkan film, gunakan judul dan UUID yang unik. UUID dapat dibuat menggunakan PowerShell:

```powershell
[guid]::NewGuid().ToString()
```

Poster bawaan tersedia sebagai fallback untuk film baru. Harga dan kapasitas studio didefinisikan pada turunan `Studio`, biaya paket pada `TiketSnack` dan `TiketSnackMerchandise`, serta jam tayang pada konstanta `JAM_REGULAR`, `JAM_IMAX`, dan `JAM_PREMIERE` di `PemesananService.java`. Jangan mengubah harga atau jam tayang jika terdapat riwayat transaksi lama tanpa strategi kompatibilitas.

</details>

<details>
<summary>Migrasi data dan penanganan kegagalan</summary>

Data V1 dimigrasikan otomatis ke V2. Aplikasi membuat backup `film.txt.v1.bak` dan `pemesanan.txt.v1.bak` bila diperlukan sebelum mengganti masing-masing file secara atomik. Pemesanan lama tanpa tanggal dipertahankan sebagai arsip dan tidak mengunci kursi untuk jadwal baru.

Cadangkan seluruh folder `data/` sebelum menggunakan versi baru. Jangan membuka data V2 dengan versi lama; gunakan salinan backup terpisah apabila perlu rollback. Jangan mengedit data saat aplikasi berjalan.

Data rusak, konflik pemesanan, atau penggunaan direktori data yang sama oleh instance kedua dapat menyebabkan startup ditolak. File `.cinetix.lock` dapat tetap ada setelah aplikasi ditutup; lock OS dilepas secara otomatis. Jika status penyimpanan transaksi tidak pasti, jangan langsung mengulang pembayaran. Tutup aplikasi dan periksa riwayat serta backup terlebih dahulu.

Penggantian file secara atomik tidak menjamin ketahanan terhadap seluruh skenario kegagalan daya atau filesystem.

</details>

## Pengujian

Jalankan test suite berikut dari direktori utama proyek. Pengujian menggunakan direktori sementara sehingga tidak perlu mengubah data transaksi lokal.

**Windows**

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\tests\run-core-tests.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\tests\run-distribution-paths.ps1
mvn clean compile
```

**Linux**

```bash
bash tests/run-core-tests.sh
bash tests/run-distribution-paths.sh
```

### Hasil Validasi

Hasil pengujian release candidate pada 30 November 2026:

| Pengujian | Hasil |
| --- | --- |
| Core regression & functional tests | 45/45 lulus |
| Distribution path tests | 4/4 lulus |
| Total skenario otomatis | 49/49 lulus |
| Kompilasi Maven (40 file Java) | BUILD SUCCESS |
| JavaFX GUI dan transaksi tunai | Berhasil diuji pada Windows |
| Pembuatan portable JAR dan Windows app-image | Berhasil dibuat |

Pengujian otomatis di atas mencakup validasi input, perhitungan harga, reservasi, concurrency, migrasi data, pemulihan transaksi, serta penentuan lokasi penyimpanan. Pengujian source dari hasil clone repository juga berhasil pada Windows 11 x64 (JDK 25.0.2, Maven 3.10.2). Hasil path tests bukan pengganti pengujian runtime distribusi. Pengujian EXE/BAT hasil packaging dan clean-install pada komputer lain belum terkonfirmasi.

## Build Distribusi Windows

Gunakan Windows x64 dengan JDK lengkap dan Maven. Pastikan `jar` dan `jpackage` tersedia, lalu tutup aplikasi sebelum menjalankan perintah berikut:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\packaging\build-windows.ps1
```

Script membuat direktori rilis baru pada `dist/`, berisi portable JAR dan, jika jpackage berhasil, standalone app-image dengan runtime Java bawaan. Untuk menghasilkan portable saja, tambahkan parameter `-PortableOnly`.

Uji aplikasi hasil build, termasuk transaksi, ekspor struk, dan penyimpanan setelah restart. Distribusikan seluruh folder aplikasi yang telah tervalidasi, bukan hanya EXE atau JAR.

## Troubleshooting

| Kendala | Solusi |
| --- | --- |
| `java`, `javac`, atau `jar` tidak dikenali | Pastikan JDK lengkap terpasang dan folder `bin` tersedia di PATH. |
| `mvn` tidak dikenali | Tambahkan folder `bin` Maven ke PATH, lalu buka terminal baru. |
| `JAVA_HOME is not defined correctly` | Atur `JAVA_HOME` ke direktori instalasi JDK. |
| `invalid target release: 17` | Gunakan JDK 17 atau lebih baru. |
| `No POM in this directory` | Jalankan Maven dari direktori yang berisi `pom.xml`. |
| `JavaFX runtime components are missing` | Gunakan `mvn javafx:run` atau konfigurasikan JavaFX SDK pada IDE. |
| Dependency gagal diunduh | Periksa koneksi internet, lalu ulangi build. |
| Membutuhkan data demo baru | Gunakan salinan proyek atau distribusi terpisah dengan katalog bawaan. Jangan hapus data transaksi asli. |

---

CineTix dikembangkan sebagai proyek akhir mata kuliah Pemrograman Berorientasi Objek (PBO) 2026. Aplikasi ini ditujukan untuk pembelajaran dan demonstrasi, bukan untuk transaksi bioskop komersial.
