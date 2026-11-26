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

    private final Set<String> kursiTerpesan = new HashSet<>();
    private final Set<String> kursiDitahan = new HashSet<>();

    public Jadwal(Film film, Studio studio, String jam) {
        this.film = film;
        this.studio = studio;
        this.jam = jam;
    }

    public Film getFilm() { return film; }
    public Studio getStudio() { return studio; }
    public String getJam() { return jam; }
    public double getHargaTiket() { return studio.getHargaTiket(); }

    public synchronized boolean isTerpesan(String kode) {
        return kursiTerpesan.contains(kode);
    }

    public synchronized boolean isDitahan(String kode) {
        return kursiDitahan.contains(kode);
    }

    public synchronized boolean isTersedia(String kode) {
        return !isTerpesan(kode) && !isDitahan(kode);
    }

    public synchronized int getJumlahTerpesan() {
        return kursiTerpesan.size();
    }

    /** Menahan kursi sementara (selama pembeli mengisi pembayaran). Semua atau tidak sama sekali. */
    public synchronized void tahanKursi(List<String> daftarKode) throws KursiSudahDipesanException {
        for (String kode : daftarKode) {
            if (!isTersedia(kode)) {
                throw new KursiSudahDipesanException(kode);
            }
        }
        kursiDitahan.addAll(daftarKode);
    }

    public synchronized void lepasTahan(List<String> daftarKode) {
        kursiDitahan.removeAll(daftarKode);
    }

    /** Mengubah kursi tertahan menjadi terpesan permanen (setelah pembayaran berhasil). */
    public synchronized void konfirmasiPesan(List<String> daftarKode) {
        kursiDitahan.removeAll(daftarKode);
        kursiTerpesan.addAll(daftarKode);
    }

    /** Dipakai saat memuat data pemesanan dari file. */
    public synchronized void tandaiTerpesan(List<String> daftarKode) {
        kursiTerpesan.addAll(daftarKode);
    }

    @Override
    public String toString() {
        int sisa = studio.getKapasitas() - getJumlahTerpesan();
        return String.format("%s  |  %s  |  %s  |  sisa %d kursi",
                jam, studio.getNama(), Format.rupiah(studio.getHargaTiket()), sisa);
    }
}
