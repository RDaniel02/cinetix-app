package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;

/** [MATERI: POLYMORPHISM] Pembayaran e-wallet: saldo dikurangi sesuai jumlah. */
public class BayarEWallet implements Pembayaran {
    private double saldo;

    public BayarEWallet(double saldo) {
        bioskop.util.Validator.cekNominal(saldo);
        this.saldo = saldo;
    }

    @Override
    public String getNama() {
        return "E-Wallet";
    }

    @Override
    public synchronized void bayar(double jumlah) throws SaldoTidakCukupException {
        cekSaldo(jumlah);
        saldo -= jumlah;
    }

    public synchronized void cekSaldo(double jumlah) throws SaldoTidakCukupException {
        bioskop.util.Validator.cekNominal(jumlah);
        if (saldo < jumlah) {
            throw new SaldoTidakCukupException(jumlah, saldo);
        }
    }

    public synchronized double getSaldo() {
        return saldo;
    }
}
