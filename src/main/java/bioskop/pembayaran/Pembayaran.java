package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;
import bioskop.util.Format;

/**
 * [MATERI: ABSTRACTION] Interface Pembayaran: kontrak yang harus dipenuhi
 * semua metode pembayaran (tunai, e-wallet, kartu).
 */
public interface Pembayaran {
    String getNama();

    void bayar(double jumlah) throws SaldoTidakCukupException;

    /** Default method (Java 8+): implementasi bawaan yang boleh dipakai langsung. */
    default String getRingkasan(double jumlah) {
        return "Pembayaran " + getNama() + " sebesar " + Format.rupiah(jumlah);
    }
}
