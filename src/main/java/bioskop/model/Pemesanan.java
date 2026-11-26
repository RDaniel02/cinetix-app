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
    private final String jam;
    private final String namaStudio;
    private final List<String> kursi;
    private final String jenisTiket;
    private final double total;
    private final String metode;
    private final String waktu;

    public Pemesanan(String kode, String namaPelanggan, String noHp, String judulFilm, String jam,
                     String namaStudio, List<String> kursi, String jenisTiket, double total,
                     String metode, String waktu) {
        this.kode = kode;
        this.namaPelanggan = namaPelanggan;
        this.noHp = noHp;
        this.judulFilm = judulFilm;
        this.jam = jam;
        this.namaStudio = namaStudio;
        this.kursi = new ArrayList<>(kursi);
        this.jenisTiket = jenisTiket;
        this.total = total;
        this.metode = metode;
        this.waktu = waktu;
    }

    public String getKode() { return kode; }
    public String getNamaPelanggan() { return namaPelanggan; }
    public String getNoHp() { return noHp; }
    public String getJudulFilm() { return judulFilm; }
    public String getJam() { return jam; }
    public String getNamaStudio() { return namaStudio; }
    public List<String> getKursi() { return new ArrayList<>(kursi); }
    public String getJenisTiket() { return jenisTiket; }
    public double getTotal() { return total; }
    public String getMetode() { return metode; }
    public String getWaktu() { return waktu; }

    /** Format file: kode|nama|hp|film|jam|studio|kursi(A1,A2)|jenis|total|metode|waktu */
    public String toCsv() {
        return String.join("|", kode, namaPelanggan, noHp, judulFilm, jam, namaStudio,
                String.join(",", kursi), jenisTiket, String.valueOf((long) total), metode, waktu);
    }

    public static Pemesanan fromCsv(String baris) {
        String[] p = baris.split("\\|", -1);
        List<String> daftarKursi = Arrays.asList(p[6].split(","));
        return new Pemesanan(p[0], p[1], p[2], p[3], p[4], p[5], daftarKursi, p[7],
                Double.parseDouble(p[8]), p[9], p[10]);
    }
}
