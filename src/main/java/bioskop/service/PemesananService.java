package bioskop.service;

import bioskop.exception.InputTidakValidException;
import bioskop.exception.KursiSudahDipesanException;
import bioskop.exception.PemesananGagalException;
import bioskop.exception.SaldoTidakCukupException;
import bioskop.io.FileManager;
import bioskop.model.Dompet;
import bioskop.model.Film;
import bioskop.model.Jadwal;
import bioskop.model.Pelanggan;
import bioskop.model.Pemesanan;
import bioskop.model.Penahanan;
import bioskop.model.Studio;
import bioskop.model.StudioIMAX;
import bioskop.model.StudioPremiere;
import bioskop.model.StudioRegular;
import bioskop.pembayaran.Pembayaran;
import bioskop.tiket.Tiket;
import bioskop.tiket.TiketBiasa;
import bioskop.tiket.TiketSnack;
import bioskop.tiket.TiketSnackMerchandise;
import bioskop.util.Konstanta;
import bioskop.util.Repository;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Lapisan logika bisnis. GUI hanya menampilkan data dan memanggil class ini.
 * [MATERI: COLLECTIONS] Repository<Film> (generics), List<Jadwal>, HashMap<String, Pemesanan>.
 *
 * Aturan utama (meniru bioskop sungguhan):
 * - Studio adalah ruangan fisik. Satu studio memutar satu film per slot, dengan jeda bersih-bersih.
 * - Jadwal berlaku per tanggal dan kursinya dihitung per tayangan, jadi besok kursi kembali kosong.
 * - Tiket hanya dijual sebelum film mulai.
 * - Kursi ditahan atas nama satu transaksi dengan batas waktu. Pembayaran hanya diproses kalau
 *   penahanannya masih sah, dan dibatalkan kalau data gagal tersimpan.
 */
public class PemesananService {
    public static final String[] PAKET_TAMBAHAN = {"Tanpa tambahan", "Tambah Snack", "Tambah Snack + Merchandise"};

    // Studio fisik beserta jam buka slot pertamanya.
    private static final LocalTime[] JAM_BUKA = {
            LocalTime.of(10, 0), LocalTime.of(10, 30), LocalTime.of(12, 0), LocalTime.of(13, 0)};
    // Tayangan terakhir boleh mulai paling lambat jam ini.
    private static final LocalTime MULAI_TERAKHIR = LocalTime.of(22, 30);

    private final Clock clock;
    private final List<Studio> daftarStudio = List.of(
            new StudioRegular("Studio Regular 1"),
            new StudioRegular("Studio Regular 2"),
            new StudioIMAX("Studio IMAX 1"),
            new StudioPremiere("Studio Premiere 1"));

    private final Repository<Film> repoFilm = new Repository<>();
    private final Map<LocalDate, List<Jadwal>> jadwalPerTanggal = new HashMap<>();
    private final Map<String, Pemesanan> daftarPemesanan = new HashMap<>();
    private final Map<String, Dompet> daftarDompet = new HashMap<>();
    private int urutan = 0;

    public PemesananService() {
        this(Clock.systemDefaultZone());
    }

    /** Clock bisa diganti saat pengujian supaya waktu bisa dimajukan. */
    public PemesananService(Clock clock) {
        this.clock = clock;
        muatData();
    }

    // ------------------------------------------------------------------ waktu
    public LocalDateTime sekarang() {
        return LocalDateTime.now(clock);
    }

    public Instant sekarangInstant() {
        return clock.instant();
    }

    // ---------------------------------------------------------------- data awal
    private void muatData() {
        try {
            for (Film f : FileManager.bacaFilm()) {
                repoFilm.tambah(f);
            }
        } catch (IOException e) {
            System.err.println("Gagal membaca data film: " + e.getMessage());
        }

        if (repoFilm.jumlah() == 0) {
            repoFilm.tambah(new Film("Petualangan Nusantara", "Petualangan", 118, "SU"));
            repoFilm.tambah(new Film("Misteri Kota Tua", "Misteri", 105, "13+"));
            repoFilm.tambah(new Film("Cinta di Ujung Senja", "Drama", 112, "13+"));
            repoFilm.tambah(new Film("Galaksi Terakhir", "Fiksi Ilmiah", 135, "17+"));
            simpanFilm();
        }

        try {
            for (Pemesanan p : FileManager.bacaPemesanan()) {
                daftarPemesanan.put(p.getKode(), p);
                urutan = Math.max(urutan, ambilUrutan(p.getKode()));
            }
        } catch (IOException e) {
            System.err.println("Gagal membaca data pemesanan: " + e.getMessage());
        }

        try {
            for (Dompet d : FileManager.bacaDompet()) {
                daftarDompet.put(d.getNoHp(), d);
            }
        } catch (IOException e) {
            System.err.println("Gagal membaca data dompet: " + e.getMessage());
        }
    }

    private int ambilUrutan(String kode) {
        try {
            return Integer.parseInt(kode.substring(2));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    // --------------------------------------------------------------------- film
    public List<Film> getDaftarFilm() {
        return repoFilm.urutkan(Comparator.comparing(Film::getJudul));
    }

    private void simpanFilm() {
        try {
            FileManager.simpanFilm(repoFilm.semua());
        } catch (IOException e) {
            System.err.println("Gagal menyimpan film: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ jadwal
    /** Tanggal yang jadwalnya dijual: hari ini sampai HARI_PENJUALAN hari ke depan. */
    public List<LocalDate> getTanggalTayang() {
        LocalDate hariIni = sekarang().toLocalDate();
        List<LocalDate> hasil = new ArrayList<>();
        for (int i = 0; i < Konstanta.HARI_PENJUALAN; i++) {
            hasil.add(hariIni.plusDays(i));
        }
        return hasil;
    }

    public synchronized List<Jadwal> getJadwal(Film film, LocalDate tanggal) {
        return jadwalTanggal(tanggal).stream()
                .filter(j -> j.getFilm() == film)
                .sorted(Comparator.comparing(Jadwal::getMulai)
                        .thenComparing(j -> j.getStudio().getNama()))
                .collect(Collectors.toList());
    }

    private List<Jadwal> jadwalTanggal(LocalDate tanggal) {
        List<Jadwal> daftar = jadwalPerTanggal.get(tanggal);
        if (daftar == null) {
            daftar = siapkanTanggal(tanggal);
            jadwalPerTanggal.put(tanggal, daftar);
        }
        return daftar;
    }

    /** Membuat jadwal satu tanggal, lalu menandai kursi yang sudah terjual pada tanggal itu. */
    private List<Jadwal> siapkanTanggal(LocalDate tanggal) {
        List<Jadwal> daftar = bangunJadwal(tanggal);
        for (Pemesanan p : daftarPemesanan.values()) {
            if (!tanggal.toString().equals(p.getTanggalTayang())) {
                continue;
            }
            for (Jadwal j : daftar) {
                if (j.getFilm().getJudul().equals(p.getJudulFilm()) && j.getJam().equals(p.getJam())
                        && j.getStudio().getNama().equals(p.getNamaStudio())) {
                    j.tandaiTerpesan(p.getKursi());
                }
            }
        }
        return daftar;
    }

    /**
     * Susunan jadwal ditentukan sepenuhnya oleh tanggal, jadi hasilnya sama setiap kali aplikasi
     * dibuka. Tiap studio memutar satu film per slot, slot berikutnya dimulai setelah film selesai
     * ditambah jeda bersih-bersih (dibulatkan ke kelipatan 5 menit).
     */
    private List<Jadwal> bangunJadwal(LocalDate tanggal) {
        List<Film> films = getDaftarFilm();
        List<Jadwal> hasil = new ArrayList<>();
        if (films.isEmpty()) {
            return hasil;
        }
        for (int s = 0; s < daftarStudio.size(); s++) {
            LocalTime mulai = JAM_BUKA[s];
            int urutSlot = 0;
            while (!mulai.isAfter(MULAI_TERAKHIR)) {
                int indeks = Math.floorMod(tanggal.toEpochDay() + s + urutSlot, films.size());
                Film film = films.get(indeks);
                hasil.add(new Jadwal(film, daftarStudio.get(s), tanggal, mulai));
                LocalTime berikut = bulatkan5(mulai.plusMinutes(film.getDurasi() + Konstanta.JEDA_BERSIH_MENIT));
                if (!berikut.isAfter(mulai)) {
                    break; // lewat tengah malam
                }
                mulai = berikut;
                urutSlot++;
            }
        }
        return hasil;
    }

    private static LocalTime bulatkan5(LocalTime waktu) {
        int sisa = waktu.getMinute() % 5;
        return sisa == 0 ? waktu : waktu.plusMinutes(5 - sisa);
    }

    public boolean isBisaDibeli(Jadwal jadwal) {
        return jadwal.isBisaDibeli(sekarang());
    }

    public int getSisaKursi(Jadwal jadwal) {
        return jadwal.getSisa(sekarangInstant());
    }

    /** True kalau kursi sudah terjual atau sedang ditahan pembeli lain. */
    public boolean isKursiTerisi(Jadwal jadwal, String kode) {
        return !jadwal.isTersedia(kode, sekarangInstant());
    }

    // ------------------------------------------------------------ tiket & harga
    /** Factory method: mengembalikan object child sesuai paket tambahan (polymorphism). */
    public Tiket buatTiket(String paket, Jadwal jadwal) {
        double hargaStudio = jadwal.getStudio().getHargaTiket();
        switch (paket) {
            case "Tambah Snack":
                return new TiketSnack(hargaStudio);
            case "Tambah Snack + Merchandise":
                return new TiketSnackMerchandise(hargaStudio);
            default:
                return new TiketBiasa(hargaStudio);
        }
    }

    /** OVERLOADING: dua versi hitungTotal dengan parameter berbeda. */
    public double hitungTotal(Tiket tiket, int jumlah) {
        return tiket.hitungHarga(jumlah);
    }

    public double hitungTotal(String paket, Jadwal jadwal, int jumlah) {
        return hitungTotal(buatTiket(paket, jadwal), jumlah);
    }

    // ------------------------------------------------------------------- kursi
    /**
     * Menahan kursi atas nama satu transaksi selama DURASI_TAHAN_DETIK. Tayangan yang sudah mulai
     * tidak bisa dipesan lagi.
     */
    public Penahanan tahanKursi(Jadwal jadwal, List<String> kursi)
            throws KursiSudahDipesanException, PemesananGagalException {
        if (!isBisaDibeli(jadwal)) {
            throw new PemesananGagalException("Film ini sudah mulai tayang. Penjualan tiket ditutup.", false);
        }
        return jadwal.tahanKursi(kursi, sekarangInstant(), Duration.ofSeconds(Konstanta.DURASI_TAHAN_DETIK));
    }

    public void lepasTahan(Penahanan tahanan) {
        tahanan.getJadwal().lepasTahan(tahanan);
    }

    /** Tandai penahanan sedang diproses (tidak kedaluwarsa selama pembayaran berjalan). */
    public void mulaiProses(Penahanan tahanan) throws KursiSudahDipesanException {
        tahanan.getJadwal().tandaiDiproses(tahanan, sekarangInstant());
    }

    public void batalProses(Penahanan tahanan) {
        tahanan.getJadwal().batalProses(tahanan);
    }

    /** Sisa waktu penahanan dalam detik (0 kalau sudah habis). */
    public int sisaDetik(Penahanan tahanan) {
        long milidetik = Duration.between(sekarangInstant(), tahanan.getKedaluwarsa()).toMillis();
        return (int) Math.max(0, (milidetik + 999) / 1000);
    }

    /** Kursi dianggap berdampingan kalau semuanya satu baris dan nomornya berurutan. */
    public static boolean kursiBerdampingan(List<String> kursi) {
        if (kursi.size() <= 1) {
            return true;
        }
        char baris = kursi.get(0).charAt(0);
        List<Integer> nomor = new ArrayList<>();
        for (String k : kursi) {
            if (k.charAt(0) != baris) {
                return false;
            }
            nomor.add(Integer.parseInt(k.substring(1)));
        }
        Collections.sort(nomor);
        for (int i = 1; i < nomor.size(); i++) {
            if (nomor.get(i) - nomor.get(i - 1) != 1) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------- batas usia
    /** Usia dihitung pada tanggal tayang. Film SU tidak memeriksa apa pun. */
    public void validasiUsia(Film film, LocalDate lahir, LocalDate tanggalTayang) throws InputTidakValidException {
        int minimum = film.getUsiaMinimum();
        if (minimum == 0) {
            return;
        }
        if (lahir == null) {
            throw new InputTidakValidException("Tanggal lahir wajib diisi untuk film rating " + film.getRating() + ".");
        }
        int usia = Period.between(lahir, tanggalTayang).getYears();
        if (usia < minimum) {
            throw new InputTidakValidException("Film ini untuk usia " + minimum
                    + " tahun ke atas. Usia pemesan pada tanggal tayang baru " + usia + " tahun.");
        }
    }

    // ------------------------------------------------------------------ dompet
    /** Dompet e-wallet simulasi milik satu nomor HP. Dompet baru berisi saldo awal. */
    public synchronized Dompet dompetUntuk(String noHp) {
        Dompet dompet = daftarDompet.get(noHp);
        if (dompet == null) {
            dompet = new Dompet(noHp, Konstanta.SALDO_AWAL_EWALLET);
            daftarDompet.put(noHp, dompet);
        }
        return dompet;
    }

    // --------------------------------------------------------------- pemesanan
    /**
     * Memproses pemesanan. Urutannya: periksa usia, kunci penahanan, periksa jam, bayar, simpan
     * ke file, baru kursi resmi terjual. Kalau penyimpanan gagal, pembayaran dibatalkan.
     * synchronized supaya dua pembayaran tidak berjalan bersamaan.
     */
    public synchronized Pemesanan prosesPemesanan(Penahanan tahanan, String jenis, Pelanggan pelanggan,
                                                  Pembayaran pembayaran, LocalDate tanggalLahir)
            throws SaldoTidakCukupException, KursiSudahDipesanException, InputTidakValidException,
            PemesananGagalException {
        Jadwal jadwal = tahanan.getJadwal();
        List<String> kursi = tahanan.getKursi();

        validasiUsia(jadwal.getFilm(), tanggalLahir, jadwal.getTanggal());
        jadwal.tandaiDiproses(tahanan, sekarangInstant());

        boolean berhasil = false;
        try {
            if (!isBisaDibeli(jadwal)) {
                throw new PemesananGagalException("Film ini sudah mulai tayang. Penjualan tiket ditutup.", false);
            }

            double total = hitungTotal(jenis, jadwal, kursi.size());
            assert total > 0 : "Total harus lebih dari 0";

            pembayaran.bayar(total); // bisa melempar SaldoTidakCukupException

            String kode = String.format("BK%04d", ++urutan);
            String waktu = sekarang().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            Pemesanan pemesanan = new Pemesanan(kode, pelanggan.getNama(), pelanggan.getNoHp(),
                    jadwal.getFilm().getJudul(), jadwal.getTanggal().toString(), jadwal.getJam(),
                    jadwal.getStudio().getNama(), kursi, jenis, total, pembayaran.getNama(), waktu,
                    pembayaran.getDibayar(total), pembayaran.getSisa(total));
            daftarPemesanan.put(kode, pemesanan);

            try {
                simpanSemuaData();
            } catch (IOException e) {
                daftarPemesanan.remove(kode);
                --urutan;
                pembayaran.batalkan(total);
                try {
                    simpanSemuaData();
                } catch (IOException ignored) {
                    // file memang sedang bermasalah, data di file tetap yang lama
                }
                throw new PemesananGagalException("Data pemesanan gagal disimpan. Pembayaran dibatalkan "
                        + "dan tidak ada uang yang terpotong. Silakan coba lagi.", true);
            }

            jadwal.konfirmasi(tahanan);
            System.out.println("[LOG] Pemesanan " + kode + " diproses.");
            berhasil = true;
            return pemesanan;
        } finally {
            if (!berhasil) {
                jadwal.batalProses(tahanan);
            }
        }
    }

    private void simpanSemuaData() throws IOException {
        FileManager.simpanPemesanan(daftarPemesanan.values());
        FileManager.simpanDompet(daftarDompet.values());
    }

    /**
     * Mencari pesanan berdasarkan kode booking dan nomor HP (keduanya harus cocok), seperti
     * "cek pesanan" di loket mandiri tanpa login.
     */
    public synchronized Optional<Pemesanan> cariPesanan(String kode, String noHp) {
        if (kode == null || noHp == null) {
            return Optional.empty();
        }
        Pemesanan p = daftarPemesanan.get(kode.trim().toUpperCase());
        if (p != null && p.getNoHp().equals(noHp)) {
            return Optional.of(p);
        }
        return Optional.empty();
    }
}
