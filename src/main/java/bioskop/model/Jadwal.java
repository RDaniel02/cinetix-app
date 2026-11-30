package bioskop.model;

import bioskop.exception.KursiSudahDipesanException;
import bioskop.util.Format;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Satu tayangan: film + studio + tanggal + jam. Kursi terjual dan kursi yang sedang ditahan
 * dicatat per tayangan. Semua method yang mengubah atau membaca status kursi disinkronkan,
 * karena timer dan thread pembayaran berjalan di thread lain.
 */
public class Jadwal {
    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm");

    private final Film film;
    private final Studio studio;
    private final LocalDate tanggal;
    private final String jam;
    private final LocalDateTime mulai;

    private final Set<String> kursiTerpesan = new HashSet<>();
    private final Set<Penahanan> daftarTahanan = new HashSet<>();

    public Jadwal(Film film, Studio studio, LocalDate tanggal, LocalTime jamMulai) {
        this.film = film;
        this.studio = studio;
        this.tanggal = tanggal;
        this.jam = jamMulai.format(FORMAT_JAM);
        this.mulai = LocalDateTime.of(tanggal, jamMulai);
    }

    public Film getFilm() { return film; }
    public Studio getStudio() { return studio; }
    public LocalDate getTanggal() { return tanggal; }
    public String getJam() { return jam; }
    public LocalDateTime getMulai() { return mulai; }
    public double getHargaTiket() { return studio.getHargaTiket(); }

    /** Tiket hanya dijual sebelum film mulai. */
    public boolean isBisaDibeli(LocalDateTime sekarang) {
        return sekarang.isBefore(mulai);
    }

    /** Buang penahanan yang sudah kedaluwarsa (kecuali yang sedang diproses pembayarannya). */
    private void bersihkan(Instant sekarang) {
        daftarTahanan.removeIf(t -> !t.isDiproses() && !sekarang.isBefore(t.getKedaluwarsa()));
    }

    public synchronized boolean isTerpesan(String kode) {
        return kursiTerpesan.contains(kode);
    }

    public synchronized boolean isDitahan(String kode, Instant sekarang) {
        bersihkan(sekarang);
        for (Penahanan t : daftarTahanan) {
            if (t.getKursi().contains(kode)) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean isTersedia(String kode, Instant sekarang) {
        return !isTerpesan(kode) && !isDitahan(kode, sekarang);
    }

    public synchronized int getJumlahTerpesan() {
        return kursiTerpesan.size();
    }

    /** Sisa kursi yang masih bisa dipilih (tidak terjual dan tidak ditahan). */
    public synchronized int getSisa(Instant sekarang) {
        bersihkan(sekarang);
        int ditahan = 0;
        for (Penahanan t : daftarTahanan) {
            ditahan += t.getKursi().size();
        }
        return Math.max(0, studio.getKapasitas() - kursiTerpesan.size() - ditahan);
    }

    private boolean kodeAda(String kode) {
        if (kode == null || kode.length() < 2) {
            return false;
        }
        char baris = kode.charAt(0);
        int nomor;
        try {
            nomor = Integer.parseInt(kode.substring(1));
        } catch (NumberFormatException e) {
            return false;
        }
        return baris >= 'A' && baris < 'A' + studio.getBaris()
                && nomor >= 1 && nomor <= studio.getKolom();
    }

    /**
     * Tahan semua kursi sekaligus (semua-atau-tidak). Kursi yang sudah terjual atau ditahan
     * orang lain membuat seluruh penahanan ditolak.
     */
    public synchronized Penahanan tahanKursi(List<String> daftarKode, Instant sekarang, Duration lama)
            throws KursiSudahDipesanException {
        if (daftarKode.isEmpty() || new HashSet<>(daftarKode).size() != daftarKode.size()) {
            throw new IllegalArgumentException("Daftar kursi kosong atau ada kursi ganda.");
        }
        for (String kode : daftarKode) {
            if (!kodeAda(kode)) {
                throw new IllegalArgumentException("Kursi tidak ada di studio ini: " + kode);
            }
        }
        bersihkan(sekarang);
        for (String kode : daftarKode) {
            if (!isTersedia(kode, sekarang)) {
                throw new KursiSudahDipesanException(kode);
            }
        }
        Penahanan tahanan = new Penahanan(this, daftarKode, sekarang.plus(lama));
        daftarTahanan.add(tahanan);
        return tahanan;
    }

    /** Lepas penahanan. Penahanan yang sedang diproses pembayarannya tidak bisa dilepas. */
    public synchronized void lepasTahan(Penahanan tahanan) {
        if (!tahanan.isDiproses()) {
            daftarTahanan.remove(tahanan);
        }
    }

    /**
     * Tandai penahanan sedang diproses pembayarannya sehingga tidak kedaluwarsa di tengah jalan.
     * Gagal kalau penahanan sudah habis waktunya atau sudah dilepas. Aman dipanggil berulang.
     */
    public synchronized void tandaiDiproses(Penahanan tahanan, Instant sekarang)
            throws KursiSudahDipesanException {
        bersihkan(sekarang);
        if (!daftarTahanan.contains(tahanan)) {
            throw new KursiSudahDipesanException(tahanan.getKursi().get(0),
                    "Waktu penahanan kursi sudah habis. Silakan pilih kursi lagi.");
        }
        tahanan.setDiproses(true);
    }

    /** Pembayaran gagal: penahanan kembali berjalan menurut batas waktunya semula. */
    public synchronized void batalProses(Penahanan tahanan) {
        tahanan.setDiproses(false);
    }

    /** Pembayaran sukses dan data tersimpan: kursi resmi terjual. */
    public synchronized void konfirmasi(Penahanan tahanan) throws KursiSudahDipesanException {
        if (!daftarTahanan.remove(tahanan)) {
            throw new KursiSudahDipesanException(tahanan.getKursi().get(0),
                    "Penahanan kursi tidak ditemukan. Silakan pilih kursi lagi.");
        }
        kursiTerpesan.addAll(tahanan.getKursi());
    }

    /** Dipakai saat memuat data dari file. */
    public synchronized void tandaiTerpesan(List<String> daftarKode) {
        kursiTerpesan.addAll(daftarKode);
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | %s", tanggal, jam, studio.getNama(),
                Format.rupiah(studio.getHargaTiket()));
    }
}
