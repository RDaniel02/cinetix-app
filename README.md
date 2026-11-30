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
- `data/film.txt`, `data/pemesanan.txt`, dan `data/dompet.txt` (saldo e-wallet simulasi) dibuat otomatis di folder tempat program dijalankan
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

## Menambah / mengubah daftar film (tanpa mengubah kode)
Aplikasi ini dari sudut pandang pelanggan, jadi tidak ada tombol tambah/hapus film.
Daftar film dibaca dari file `data/film.txt` yang dibuat otomatis saat program pertama kali dijalankan.
1. Jalankan aplikasi sekali, lalu tutup.
2. Buka `data/film.txt` dengan teks editor. Satu baris = satu film, format:
   `judul|genre|durasi(menit)|rating`
   Contoh: `Bintang Jatuh|Drama|110|13+`
3. Simpan, lalu jalankan aplikasi lagi. Setiap film otomatis mendapat jadwal (lihat bagian Jadwal di bawah).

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
Jadwal dibuat per tanggal untuk 7 hari ke depan (hari ini dan 6 hari berikutnya). Kursi dihitung per tayangan, jadi besok kursi kembali kosong.

Studio adalah ruangan fisik, dan tiap slot hanya memutar satu film:
| Studio | Slot pertama | Harga |
|---|---|---|
| Studio Regular 1 | 10:00 | Rp35.000 |
| Studio Regular 2 | 10:30 | Rp35.000 |
| Studio IMAX 1 | 12:00 | Rp50.000 |
| Studio Premiere 1 | 13:00 | Rp65.000 |

Slot berikutnya dimulai setelah film selesai ditambah jeda 20 menit (dibulatkan ke kelipatan 5 menit). Tayangan terakhir mulai paling lambat 22:30.
Film bergilir antar studio dan antar hari menurut aturan tetap, jadi jadwalnya sama setiap kali aplikasi dibuka.

Pengaturan ada di `service/PemesananService.java` (`daftarStudio`, `JAM_BUKA`, `MULAI_TERAKHIR`) dan `util/Konstanta.java` (`HARI_PENJUALAN`, `JEDA_BERSIH_MENIT`).

## Aturan pemesanan
- Tiket hanya dijual sebelum film mulai. Tayangan yang sudah mulai tampil "Sudah tayang" dan tidak bisa dipilih.
- Kursi ditahan 120 detik atas nama satu transaksi (`Konstanta.DURASI_TAHAN_DETIK`), lalu otomatis lepas. Selama pembayaran diproses, penahanan tidak kedaluwarsa.
- Pembayaran hanya diproses kalau penahanan masih sah, jadi satu kursi tidak bisa terjual dua kali. Kalau data gagal tersimpan, pembayaran dibatalkan.
- Film rating 13+ atau 17+ meminta tanggal lahir pemesan. Usia dihitung pada tanggal tayang dan tanggal lahir tidak disimpan. Usia semua penonton tetap diperiksa di pintu studio.
- Kursi yang tidak berdampingan diberi peringatan, tetapi tetap boleh dilanjutkan.
- Tiket tidak dapat dibatalkan atau dikembalikan (tertulis di struk), jadi tidak ada fitur pembatalan.
- Cek Pesanan: pesanan dicari dengan kode booking dan nomor HP yang cocok.

## Pembayaran (simulasi)
- Tunai: kembalian dihitung dan tampil di struk.
- E-Wallet: saldo milik nomor HP pemesan, tersimpan di `data/dompet.txt`. Nomor baru mulai dengan Rp500.000 (`Konstanta.SALDO_AWAL_EWALLET`). Untuk mengatur ulang, tutup aplikasi lalu hapus file itu.
- Kartu Kredit: nomor diperiksa (16 digit dan rumus Luhn), masa berlaku BB/TT, dan CVV 3 digit. Kartu uji: `4111 1111 1111 1111`.

Data pemesanan dari versi lama tetap terbaca, tetapi tidak punya tanggal tayang sehingga tidak lagi menghalangi kursi. Hapus `data/pemesanan.txt` kalau ingin mulai bersih.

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
| Data pemesanan ingin dikosongkan | Tutup aplikasi, hapus file `data/pemesanan.txt` (dan `data/dompet.txt` untuk mengembalikan saldo e-wallet), lalu jalankan lagi. |
