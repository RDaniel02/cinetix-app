package bioskop.tiket;

/** [MATERI: INHERITANCE + POLYMORPHISM] Hanya tiket masuk, tanpa tambahan. */
public class TiketBiasa extends Tiket {
    public TiketBiasa(double hargaStudio) {
        super("Tanpa tambahan", hargaStudio);
    }

    @Override
    public double hitungHarga() {
        return getHargaStudio();
    }

    @Override
    public String getDeskripsi() {
        return "Hanya tiket masuk";
    }
}
