package bioskop.exception;

import bioskop.util.Format;

/** [MATERI: EXCEPTIONS] Dilempar saat uang / saldo / limit tidak cukup. */
public class SaldoTidakCukupException extends Exception {
    private final double dibutuhkan;
    private final double tersedia;

    public SaldoTidakCukupException(double dibutuhkan, double tersedia) {
        super("Dana tidak cukup. Dibutuhkan " + Format.rupiah(dibutuhkan)
                + ", tersedia " + Format.rupiah(tersedia) + ".");
        this.dibutuhkan = dibutuhkan;
        this.tersedia = tersedia;
    }

    public double getKekurangan() {
        return dibutuhkan - tersedia;
    }
}
