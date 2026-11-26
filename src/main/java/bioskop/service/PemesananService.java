package bioskop.service;

import bioskop.exception.KursiSudahDipesanException;
import bioskop.exception.SaldoTidakCukupException;
import bioskop.io.FileManager;
import bioskop.model.Film;
import bioskop.model.Jadwal;
import bioskop.model.Pelanggan;
import bioskop.model.Pemesanan;
import bioskop.model.StudioIMAX;
import bioskop.model.StudioPremiere;
import bioskop.model.StudioRegular;
import bioskop.pembayaran.Pembayaran;
import bioskop.tiket.Tiket;
import bioskop.tiket.TiketBiasa;
import bioskop.tiket.TiketSnack;
import bioskop.tiket.TiketSnackMerchandise;
import bioskop.util.Repository;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lapisan logika bisnis. GUI hanya menampilkan data dan memanggil class ini.
 * [MATERI: COLLECTIONS] Repository<Film> (generics), List<Jadwal>, HashMap<String, Pemesanan>.
 */
public class PemesananService {
    public static final String[] PAKET_TAMBAHAN = {"Tanpa tambahan", "Tambah Snack", "Tambah Snack + Merchandise"};
    // Jam tayang per studio. Studio berada di ruangan berbeda, jadi boleh tayang di jam yang sama.
    private static final String[] JAM_REGULAR = {"10:00", "12:30", "15:00", "17:30", "20:00", "22:30"}; // sering
    private static final String[] JAM_IMAX = {"13:00", "16:30", "20:00"};                              // beberapa kali
    private static final String[] JAM_PREMIERE = {"14:00", "19:00"};                                   // paling jarang

    private final Repository<Film> repoFilm = new Repository<>();
    private final List<Jadwal> daftarJadwal = new ArrayList<>();
    private final Map<String, Pemesanan> daftarPemesanan = new HashMap<>();
    private int urutan = 0;

    public PemesananService() {
        muatData();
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

        for (Film f : repoFilm.semua()) {
            buatJadwal(f);
        }

        try {
            for (Pemesanan p : FileManager.bacaPemesanan()) {
                daftarPemesanan.put(p.getKode(), p);
                cariJadwal(p.getJudulFilm(), p.getJam(), p.getNamaStudio()).ifPresent(j -> j.tandaiTerpesan(p.getKursi()));
                urutan = Math.max(urutan, ambilUrutan(p.getKode()));
            }
        } catch (IOException e) {
            System.err.println("Gagal membaca data pemesanan: " + e.getMessage());
        }
    }

    private void buatJadwal(Film film) {
        // Polymorphism: Jadwal menerima tipe Studio, object-nya bisa Regular, IMAX, atau Premiere
        for (String jam : JAM_REGULAR) {
            daftarJadwal.add(new Jadwal(film, new StudioRegular("Studio Regular"), jam));
        }
        for (String jam : JAM_IMAX) {
            daftarJadwal.add(new Jadwal(film, new StudioIMAX("Studio IMAX"), jam));
        }
        for (String jam : JAM_PREMIERE) {
            daftarJadwal.add(new Jadwal(film, new StudioPremiere("Studio Premiere"), jam));
        }
    }

    private java.util.Optional<Jadwal> cariJadwal(String judul, String jam, String namaStudio) {
        return daftarJadwal.stream()
                .filter(j -> j.getFilm().getJudul().equals(judul) && j.getJam().equals(jam)
                        && j.getStudio().getNama().equals(namaStudio))
                .findFirst();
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

    public List<Jadwal> getJadwal(Film film) {
        return daftarJadwal.stream()
                .filter(j -> j.getFilm() == film)
                .sorted(Comparator.comparing(Jadwal::getJam)
                        .thenComparing(j -> j.getStudio().getNama()))
                .collect(Collectors.toList());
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
    public void tahanKursi(Jadwal jadwal, List<String> kursi) throws KursiSudahDipesanException {
        jadwal.tahanKursi(kursi);
    }

    public void lepasTahan(Jadwal jadwal, List<String> kursi) {
        jadwal.lepasTahan(kursi);
    }

    // --------------------------------------------------------------- pemesanan
    /**
     * Memproses pembayaran lalu mengonfirmasi kursi. synchronized supaya dua pembayaran
     * tidak berjalan bersamaan dan menghasilkan kode booking yang sama.
     */
    public synchronized Pemesanan prosesPemesanan(Jadwal jadwal, List<String> kursi, String jenis,
                                                  Pelanggan pelanggan, Pembayaran pembayaran)
            throws SaldoTidakCukupException {
        double total = hitungTotal(jenis, jadwal, kursi.size());
        assert total > 0 : "Total harus lebih dari 0";

        pembayaran.bayar(total); // bisa melempar SaldoTidakCukupException
        jadwal.konfirmasiPesan(kursi);

        String kode = String.format("BK%04d", ++urutan);
        String waktu = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        Pemesanan pemesanan = new Pemesanan(kode, pelanggan.getNama(), pelanggan.getNoHp(),
                jadwal.getFilm().getJudul(), jadwal.getJam(), jadwal.getStudio().getNama(),
                kursi, jenis, total, pembayaran.getNama(), waktu);
        daftarPemesanan.put(kode, pemesanan);

        try {
            FileManager.simpanPemesanan(daftarPemesanan.values());
        } catch (IOException e) {
            System.err.println("Gagal menyimpan pemesanan: " + e.getMessage());
        } finally {
            System.out.println("[LOG] Pemesanan " + kode + " diproses.");
        }
        return pemesanan;
    }

    /** Riwayat diurutkan dari yang terbaru (Comparator + reversed). */
    public List<Pemesanan> getRiwayat() {
        List<Pemesanan> hasil = new ArrayList<>(daftarPemesanan.values());
        hasil.sort(Comparator.comparing(Pemesanan::getWaktu).reversed());
        return hasil;
    }
}
