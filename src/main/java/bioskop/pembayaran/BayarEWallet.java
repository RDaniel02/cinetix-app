package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;
import bioskop.model.TransactionState;
import bioskop.util.Validator;

/** Intent pembayaran; saldo otoritatif hanya berada pada state milik service. */
public final class BayarEWallet implements Pembayaran {
    public BayarEWallet() {}

    /** Kompatibilitas sementara GUI lama; nominal pengguna tidak menjadi saldo. */
    @Deprecated
    public BayarEWallet(double ignored) { Validator.cekNominal(ignored); }

    @Override public String getNama() { return "E-Wallet"; }

    @Override public void bayar(double jumlah) {
        Validator.cekNominal(jumlah);
        throw new IllegalStateException("Pembayaran wallet harus melalui PemesananService.");
    }

    public long saldoSetelahBayar(long saldo, double jumlah) throws SaldoTidakCukupException {
        Validator.cekNominal(jumlah);
        if(saldo<0 || saldo>TransactionState.INITIAL_BALANCE)throw new IllegalArgumentException("Saldo wallet tidak valid.");
        if(saldo<jumlah)throw new SaldoTidakCukupException(jumlah,saldo);
        return saldo-(long)jumlah;
    }
}
