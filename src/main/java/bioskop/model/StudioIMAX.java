package bioskop.model;

/** [MATERI: INHERITANCE] Studio IMAX: layar paling besar, kursi paling banyak (8 baris x 16 kolom = 128 kursi). */
public class StudioIMAX extends Studio {
    private static final double HARGA_TIKET = 50000;

    public StudioIMAX(String nama) {
        super(nama, 8, 16);
    }

    public StudioIMAX(String id, String nama) { super(id, nama, 8, 16); }

    @Override
    public double getHargaTiket() {
        return HARGA_TIKET;
    }

    @Override
    public String getTipe() {
        return "IMAX";
    }
}
