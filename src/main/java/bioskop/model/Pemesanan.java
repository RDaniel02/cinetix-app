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
    private final String filmId;
    private final java.time.LocalDate tanggal;
    private final Long diterima;

    public Pemesanan(String kode, String namaPelanggan, String noHp, String judulFilm, String jam,
                     String namaStudio, List<String> kursi, String jenisTiket, double total,
                     String metode, String waktu) {
        this(kode,namaPelanggan,noHp,judulFilm,jam,namaStudio,kursi,jenisTiket,total,metode,waktu,null,null,null);
    }

    public Pemesanan(String kode, String namaPelanggan, String noHp, String judulFilm, String jam,
                     String namaStudio, List<String> kursi, String jenisTiket, double total,
                     String metode, String waktu, String filmId, java.time.LocalDate tanggal, Long diterima) {
        this.filmId = filmId;
        this.tanggal = tanggal;
        this.diterima = diterima;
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

    public String getFilmId() { return filmId; }
    public java.time.LocalDate getTanggal() { return tanggal; }
    public String getTanggalLabel() { return tanggal == null ? "Arsip (tanpa tanggal)" : tanggal.toString(); }
    public Long getDiterima() { return diterima; }
    public Long getKembalian() { return diterima == null ? null : diterima - (long)total; }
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

    /** Format V2: V2|kode|nama|hp|film|jam|studio|kursi|jenis|total|metode|waktu|filmId|tanggal|diterima */
    public String toCsv() {
        return String.join("|", "V2", kode, namaPelanggan, noHp, judulFilm, jam, namaStudio,
                String.join(",", kursi), jenisTiket, String.valueOf((long) total), metode, waktu, filmId == null ? "" : filmId, tanggal == null ? "" : tanggal.toString(), diterima == null ? "" : diterima.toString());
    }

    public static Pemesanan fromCsv(String baris) {
        String[] p = baris.split("\\|", -1);
        if (p.length == 15 && p[0].equals("V2")) {
            if (!p[9].matches("[0-9]+") || (!p[14].isEmpty() && !p[14].matches("[0-9]+"))) throw new IllegalArgumentException("Nominal record tidak valid.");
            return new Pemesanan(p[1],p[2],p[3],p[4],p[5],p[6],Arrays.asList(p[7].split(",",-1)),p[8],Double.parseDouble(p[9]),p[10],p[11],
                p[12].isEmpty()?null:java.util.UUID.fromString(p[12]).toString(),p[13].isEmpty()?null:java.time.LocalDate.parse(p[13]),p[14].isEmpty()?null:Long.valueOf(p[14]));
        }
        if (p.length != 11 || !p[8].matches("[0-9]+")) throw new IllegalArgumentException("Format pemesanan tidak valid.");
        List<String> daftarKursi = Arrays.asList(p[6].split(",", -1));
        return new Pemesanan(p[0], p[1], p[2], p[3], p[4], p[5], daftarKursi, p[7],
                Double.parseDouble(p[8]), p[9], p[10]);
    }
}
