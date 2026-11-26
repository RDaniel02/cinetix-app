package bioskop.model;

/** [MATERI: ENCAPSULATION] Data pelanggan yang memesan tiket. */
public class Pelanggan {
    private final String nama;
    private final String noHp;

    public Pelanggan(String nama, String noHp) {
        this.nama = nama;
        this.noHp = noHp;
    }

    public String getNama() { return nama; }
    public String getNoHp() { return noHp; }
}
