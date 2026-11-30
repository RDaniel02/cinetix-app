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

    /** Membatalkan pembayaran yang sudah berhasil (misalnya data gagal disimpan). */
    default void batalkan(double jumlah) { }

    /** Jumlah uang yang diserahkan pembeli. Bawaan: sama dengan total. */
    default long getDibayar(double jumlah) {
        return Math.round(jumlah);
    }

    /** Kembalian (tunai) atau sisa saldo (e-wallet). Bawaan: 0. */
    default long getSisa(double jumlah) {
        return 0;
    }
}
