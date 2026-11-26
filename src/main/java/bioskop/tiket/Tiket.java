package bioskop.tiket;

/**
 * [MATERI: ABSTRACTION + POLYMORPHISM + ASSERTION]
 * Abstract class Tiket. Harga tiket dasar ditentukan oleh studio (Regular / IMAX / Premiere),
 * lalu tiap paket tambahan (tanpa tambahan, snack, snack + merchandise) menghitung harga akhirnya sendiri.
 */
public abstract class Tiket {
    private final String paket;
    private final double hargaStudio;

    protected Tiket(String paket, double hargaStudio) {
        // Assertion: aktif jika program dijalankan dengan opsi -ea
        assert hargaStudio >= 0 : "Harga tiket studio tidak boleh negatif";
        this.paket = paket;
        this.hargaStudio = hargaStudio;
    }

    public String getPaket() { return paket; }
    protected double getHargaStudio() { return hargaStudio; }

    /** Method abstract: diimplementasikan berbeda di tiap child (OVERRIDING). */
    public abstract double hitungHarga();

    public abstract String getDeskripsi();

    /** OVERLOADING: nama sama, parameter berbeda. */
    public double hitungHarga(int jumlah) {
        return hitungHarga() * jumlah;
    }
}
