package bioskop.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** [MATERI: OOP + STRING + IO] Satu transaksi pemesanan. Bisa diubah ke/dari satu baris teks. */
public class Pemesanan {
    private final String kode;
    private final String namaPelanggan;
    private final String noHp;
    private final String judulFilm;
    private final String tanggalTayang; // format yyyy-MM-dd, kosong untuk data lama
    private final String jam;
    private final String namaStudio;
    private final List<String> kursi;
    private final String jenisTiket;
    private final double total;
    private final String metode;
    private final String waktu;
    private final long dibayar;   // uang yang diserahkan (tunai) atau sama dengan total
    private final long kembalian; // kembalian (tunai) atau sisa saldo (e-wallet), 0 untuk kartu

    public Pemesanan(String kode, String namaPelanggan, String noHp, String judulFilm,
                     String tanggalTayang, String jam, String namaStudio, List<String> kursi,
                     String jenisTiket, double total, String metode, String waktu,
                     long dibayar, long kembalian) {
        this.kode = kode;
        this.namaPelanggan = namaPelanggan;
        this.noHp = noHp;
        this.judulFilm = judulFilm;
        this.tanggalTayang = tanggalTayang;
        this.jam = jam;
        this.namaStudio = namaStudio;
        this.kursi = new ArrayList<>(kursi);
        this.jenisTiket = jenisTiket;
        this.total = total;
        this.metode = metode;
        this.waktu = waktu;
        this.dibayar = dibayar;
        this.kembalian = kembalian;
    }

    public String getKode() { return kode; }
    public String getNamaPelanggan() { return namaPelanggan; }
    public String getNoHp() { return noHp; }
    public String getJudulFilm() { return judulFilm; }
    public String getTanggalTayang() { return tanggalTayang; }
    public String getJam() { return jam; }
    public String getNamaStudio() { return namaStudio; }
    public List<String> getKursi() { return new ArrayList<>(kursi); }
    public String getJenisTiket() { return jenisTiket; }
    public double getTotal() { return total; }
    public String getMetode() { return metode; }
    public String getWaktu() { return waktu; }
    public long getDibayar() { return dibayar; }
    public long getKembalian() { return kembalian; }

    /**
     * Format file: kode|nama|hp|film|tanggal|jam|studio|kursi(A1,A2)|jenis|total|metode|waktu|dibayar|kembalian
     */
    public String toCsv() {
        return String.join("|", kode, namaPelanggan, noHp, judulFilm, tanggalTayang, jam, namaStudio,
                String.join(",", kursi), jenisTiket, String.valueOf((long) total), metode, waktu,
                String.valueOf(dibayar), String.valueOf(kembalian));
    }

    /** Membaca format baru (14 kolom) dan format lama tanpa tanggal (11 kolom). */
    public static Pemesanan fromCsv(String baris) {
        String[] p = baris.split("\\|", -1);
        if (p.length == 14) {
            return new Pemesanan(p[0], p[1], p[2], p[3], p[4], p[5], p[6],
                    Arrays.asList(p[7].split(",")), p[8], Double.parseDouble(p[9]), p[10], p[11],
                    Long.parseLong(p[12]), Long.parseLong(p[13]));
        }
        if (p.length == 11) {
            double total = Double.parseDouble(p[8]);
            return new Pemesanan(p[0], p[1], p[2], p[3], "", p[4], p[5],
                    Arrays.asList(p[6].split(",")), p[7], total, p[9], p[10], (long) total, 0);
        }
        throw new IllegalArgumentException("Format baris pemesanan tidak dikenal: " + baris);
    }
}
