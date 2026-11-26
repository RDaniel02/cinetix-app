package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;

/** [MATERI: POLYMORPHISM] Pembayaran kartu kredit dengan limit tetap (simulasi). */
public class BayarKartu implements Pembayaran {
    private static final double LIMIT_KARTU = 5_000_000;
    private final String nomorKartu;

    public BayarKartu(String nomorKartu) {
        this.nomorKartu = nomorKartu;
    }

    @Override
    public String getNama() {
        return "Kartu Kredit";
    }

    @Override
    public void bayar(double jumlah) throws SaldoTidakCukupException {
        if (jumlah > LIMIT_KARTU) {
            throw new SaldoTidakCukupException(jumlah, LIMIT_KARTU);
        }
    }

    /** Menyembunyikan nomor kartu kecuali 4 digit terakhir (contoh penggunaan String). */
    public String getNomorTersamar() {
        return "**** **** **** " + nomorKartu.substring(nomorKartu.length() - 4);
    }
}
