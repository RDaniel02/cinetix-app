package bioskop.tiket;

import bioskop.util.Format;

/** [MATERI: INHERITANCE + POLYMORPHISM] Tiket + paket snack + merchandise. */
public class TiketSnackMerchandise extends Tiket {
    private static final double HARGA_SNACK = 25000;       // per tiket
    private static final double HARGA_MERCHANDISE = 50000; // per tiket

    public TiketSnackMerchandise(double hargaStudio) {
        super("Tambah Snack + Merchandise", hargaStudio);
    }

    @Override
    public double hitungHarga() {
        return getHargaStudio() + HARGA_SNACK + HARGA_MERCHANDISE;
    }

    @Override
    public String getDeskripsi() {
        return "Termasuk snack + merchandise (+" + Format.rupiah(HARGA_SNACK + HARGA_MERCHANDISE) + " per tiket)";
    }
}
