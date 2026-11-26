package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;

/** [MATERI: POLYMORPHISM] Pembayaran e-wallet: saldo dikurangi sesuai jumlah. */
public class BayarEWallet implements Pembayaran {
    private double saldo;

    public BayarEWallet(double saldo) {
        this.saldo = saldo;
    }

    @Override
    public String getNama() {
        return "E-Wallet";
    }

    @Override
    public void bayar(double jumlah) throws SaldoTidakCukupException {
        if (saldo < jumlah) {
            throw new SaldoTidakCukupException(jumlah, saldo);
        }
        saldo -= jumlah;
    }

    public double getSaldo() {
        return saldo;
    }
}
