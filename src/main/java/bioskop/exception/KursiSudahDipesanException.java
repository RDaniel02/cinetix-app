package bioskop.exception;

/**
 * [MATERI: EXCEPTIONS] Custom checked exception.
 * Dilempar saat kursi yang dipilih sudah dipesan / sedang ditahan orang lain,
 * atau saat penahanan kursi milik pembeli sudah habis waktunya.
 */
public class KursiSudahDipesanException extends Exception {
    private final String kodeKursi;

    public KursiSudahDipesanException(String kodeKursi) {
        super("Kursi " + kodeKursi + " sudah dipesan, pilih kursi lain.");
        this.kodeKursi = kodeKursi;
    }

    public KursiSudahDipesanException(String kodeKursi, String pesan) {
        super(pesan);
        this.kodeKursi = kodeKursi;
    }

    public String getKodeKursi() {
        return kodeKursi;
    }
}
