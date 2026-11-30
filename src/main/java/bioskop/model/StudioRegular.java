package bioskop.model;

/** [MATERI: INHERITANCE] Studio Regular: kapasitas normal (6 baris x 10 kolom = 60 kursi). */
public class StudioRegular extends Studio {
    private static final double HARGA_TIKET = 35000;

    public StudioRegular(String nama) {
        super(nama, 6, 10);
    }

    public StudioRegular(String id, String nama) { super(id, nama, 6, 10); }

    @Override
    public double getHargaTiket() {
        return HARGA_TIKET;
    }

    @Override
    public String getTipe() {
        return "Regular";
    }
}
