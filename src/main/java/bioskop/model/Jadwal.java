package bioskop.model;

import bioskop.exception.KursiSudahDipesanException;
import bioskop.util.Format;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * [MATERI: COLLECTIONS + MULTITHREADING]
 * Jadwal tayang satu film di satu studio. Menyimpan kursi terpesan dan kursi ditahan
 * memakai Set. Method dibuat synchronized agar aman diakses beberapa thread
 * (thread timer, thread pembayaran, thread GUI) tanpa kursi ganda.
 */
public class Jadwal {
    private final Film film;
    private final Studio studio;
    private final String jam;
    private final java.time.LocalDate tanggal;
    private final Object pemilik;

    private final Set<String> kursiTerpesan = new HashSet<>();
    private final Set<String> kursiDitahan = new HashSet<>();

    public Jadwal(Film film, Studio studio, String jam) {
        this(film, studio, jam, new Object());
    }

    public Jadwal(Film film, Studio studio, String jam, Object pemilik) {
        this(film, studio, jam, java.time.LocalDate.now(), pemilik);
    }

    public Jadwal(Film film, Studio studio, String jam, java.time.LocalDate tanggal, Object pemilik) {
        this.tanggal = java.util.Objects.requireNonNull(tanggal);
        this.pemilik = java.util.Objects.requireNonNull(pemilik);
        this.film = film;
        this.studio = studio;
        this.jam = jam;
    }

    public Film getFilm() { return film; }
    public Studio getStudio() { return studio; }
    public java.time.LocalDate getTanggal() { return tanggal; }
    public String getId() { return studio.getId() + "@" + getMulai(); }
    public java.time.LocalDateTime getMulai() { return tanggal.atTime(java.time.LocalTime.parse(jam)); }
    public java.time.LocalDateTime getSelesai() { return getMulai().plusMinutes(film.getDurasi()); }
    public java.time.LocalDateTime getSiap() { return getSelesai().plusMinutes(20); }
    public String getJam() { return jam; }
    public double getHargaTiket() { return studio.getHargaTiket(); }

    public synchronized boolean isTerpesan(String kode) {
        return kursiTerpesan.contains(kode);
    }

    public synchronized boolean isDitahan(String kode) {
        return kursiDitahan.contains(kode);
    }

    public synchronized boolean isTersedia(String kode) {
        return kodeValid(kode) && !isTerpesan(kode) && !isDitahan(kode);
    }

    public synchronized int getJumlahTersedia() {
        return studio.getKapasitas()-kursiTerpesan.size()-kursiDitahan.size();
    }

    public synchronized int getJumlahTerpesan() {
        return kursiTerpesan.size();
    }

    public boolean kodeValid(String kode) {
        if (kode == null || !kode.matches("[A-Z][1-9][0-9]?")) return false;
        return kode.charAt(0) - 'A' < studio.getBaris()
                && Integer.parseInt(kode.substring(1)) <= studio.getKolom();
    }

    private void cekPemilik(Object kunci) {
        if (kunci != pemilik) throw new IllegalArgumentException("Akses kursi tidak sah.");
    }

    private void cekKode(List<String> kode) {
        if (kode == null || kode.isEmpty() || kode.size() > 6
                || new HashSet<>(kode).size() != kode.size() || !kode.stream().allMatch(this::kodeValid))
            throw new IllegalArgumentException("Daftar kursi tidak valid.");
    }

    /** Menahan kursi sementara (selama pembeli mengisi pembayaran). Semua atau tidak sama sekali. */
    public synchronized void tahanKursi(Object kunci, List<String> daftarKode) throws KursiSudahDipesanException {
        cekPemilik(kunci);
        cekKode(daftarKode);
        for (String kode : daftarKode) {
            if (!isTersedia(kode)) {
                throw new KursiSudahDipesanException(kode);
            }
        }
        kursiDitahan.addAll(daftarKode);
    }

    public synchronized void lepasTahan(Object kunci, List<String> daftarKode) {
        cekPemilik(kunci);
        cekKode(daftarKode);
        kursiDitahan.removeAll(daftarKode);
    }

    /** Mengubah kursi tertahan menjadi terpesan permanen (setelah pembayaran berhasil). */
    public synchronized void konfirmasiPesan(Object kunci, List<String> daftarKode) {
        cekPemilik(kunci);
        cekKode(daftarKode);
        if (!kursiDitahan.containsAll(daftarKode) || daftarKode.stream().anyMatch(kursiTerpesan::contains))
            throw new IllegalStateException("Status kursi tidak konsisten.");
        kursiDitahan.removeAll(daftarKode);
        kursiTerpesan.addAll(daftarKode);
    }

    /** Dipakai saat memuat data pemesanan dari file. */
    public synchronized void tandaiTerpesan(Object kunci, List<String> daftarKode) {
        cekPemilik(kunci);
        cekKode(daftarKode);
        if (daftarKode.stream().anyMatch(kursiTerpesan::contains)) throw new IllegalArgumentException("Kursi ganda dalam data.");
        kursiTerpesan.addAll(daftarKode);
    }

    @Override
    public String toString() {
        int sisa = studio.getKapasitas() - getJumlahTerpesan();
        return String.format("%s  |  %s  |  %s  |  sisa %d kursi",
                jam, studio.getNama(), Format.rupiah(studio.getHargaTiket()), sisa);
    }
}
