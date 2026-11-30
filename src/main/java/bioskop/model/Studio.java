package bioskop.model;

/**
 * [MATERI: ABSTRACTION + INHERITANCE]
 * Abstract class Studio: tidak bisa dibuat object langsung,
 * harus lewat class turunan (StudioRegular / StudioIMAX).
 */
public abstract class Studio {
    private final String nama;
    private final String id;
    private final int baris;
    private final int kolom;

    protected Studio(String nama, int baris, int kolom) {
        this(nama, nama, baris, kolom);
    }

    protected Studio(String id, String nama, int baris, int kolom) {
        this.id = id;
        this.nama = nama;
        this.baris = baris;
        this.kolom = kolom;
    }

    public String getId() { return id; }
    public String getNama() { return nama; }
    public int getBaris() { return baris; }
    public int getKolom() { return kolom; }

    public int getKapasitas() {
        return baris * kolom;
    }

    /** Method abstract: harga tiket per kursi, wajib di-override oleh child class. */
    public abstract double getHargaTiket();

    public abstract String getTipe();
}
