package bioskop.tiket;

import bioskop.util.Format;

/** [MATERI: INHERITANCE + POLYMORPHISM] Tiket + paket snack. */
public class TiketSnack extends Tiket {
    private static final double HARGA_SNACK = 25000; // per tiket

    public TiketSnack(double hargaStudio) {
        super("Tambah Snack", hargaStudio);
    }

    @Override
    public double hitungHarga() {
        return getHargaStudio() + HARGA_SNACK;
    }

    @Override
    public String getDeskripsi() {
        return "Termasuk snack (+" + Format.rupiah(HARGA_SNACK) + " per tiket)";
    }
}
