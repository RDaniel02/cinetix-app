package bioskop.model;

/** [MATERI: INHERITANCE] Studio Premiere: sofa kulit besar, kapasitas terbatas (5 baris x 6 kolom = 30 kursi). */
public class StudioPremiere extends Studio {
    private static final double HARGA_TIKET = 65000;

    public StudioPremiere(String nama) {
        super(nama, 5, 6);
    }

    public StudioPremiere(String id, String nama) { super(id, nama, 5, 6); }

    @Override
    public double getHargaTiket() {
        return HARGA_TIKET;
    }

    @Override
    public String getTipe() {
        return "Premiere";
    }
}
