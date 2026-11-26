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

## Menambah / mengubah daftar film (tanpa mengubah kode)
Aplikasi ini dari sudut pandang pelanggan, jadi tidak ada tombol tambah/hapus film.
Daftar film dibaca dari file `data/film.txt` yang dibuat otomatis saat program pertama kali dijalankan.
1. Jalankan aplikasi sekali, lalu tutup.
2. Buka `data/film.txt` dengan teks editor. Satu baris = satu film, format:
   `judul|genre|durasi(menit)|rating`
   Contoh: `Bintang Jatuh|Drama|110|13+`
3. Simpan, lalu jalankan aplikasi lagi. Setiap film otomatis mendapat jadwal di ketiga studio (lihat bagian Jadwal di bawah).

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

Jika sebelumnya sudah ada data pemesanan dari versi lama, hapus `data/pemesanan.txt` agar kursi tidak tercampur.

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
| Data pemesanan ingin dikosongkan | Tutup aplikasi, hapus file `data/pemesanan.txt`, lalu jalankan lagi. |
