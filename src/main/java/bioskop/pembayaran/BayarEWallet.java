package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;
import bioskop.model.Dompet;

/** [MATERI: POLYMORPHISM] Pembayaran e-wallet: saldo diambil dari dompet milik nomor HP pembeli. */
public class BayarEWallet implements Pembayaran {
    private final Dompet dompet;

    public BayarEWallet(Dompet dompet) {
        this.dompet = dompet;
    }

    @Override
    public String getNama() {
        return "E-Wallet";
    }

    @Override
    public void bayar(double jumlah) throws SaldoTidakCukupException {
        dompet.kurangi(jumlah);
    }

    @Override
    public void batalkan(double jumlah) {
        dompet.tambah(jumlah);
    }

    @Override
    public long getSisa(double jumlah) {
        return Math.round(dompet.getSaldo());
    }

    public double getSaldo() {
        return dompet.getSaldo();
    }
}
