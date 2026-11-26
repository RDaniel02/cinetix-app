# CineTix - Sistem Pemesanan Tiket Bioskop (Java + JavaFX)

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
