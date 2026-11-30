package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;

/** [MATERI: POLYMORPHISM] Pembayaran tunai: uang yang diberikan harus cukup. */
public class BayarTunai implements Pembayaran {
    private final double uangDiterima;

    public BayarTunai(double uangDiterima) {
        bioskop.util.Validator.cekNominal(uangDiterima);
        this.uangDiterima = uangDiterima;
    }

    @Override
    public String getNama() {
        return "Tunai";
    }

    @Override
    public void bayar(double jumlah) throws SaldoTidakCukupException {
        bioskop.util.Validator.cekNominal(jumlah);
        if (uangDiterima < jumlah) {
            throw new SaldoTidakCukupException(jumlah, uangDiterima);
        }
    }

    public double getUangDiterima() { return uangDiterima; }

    public double hitungKembalian(double jumlah) {
        return uangDiterima - jumlah;
    }
}
