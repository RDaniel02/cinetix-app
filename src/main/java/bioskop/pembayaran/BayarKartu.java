package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;

/** [MATERI: POLYMORPHISM] Pembayaran kartu kredit dengan limit tetap (simulasi). */
public class BayarKartu implements Pembayaran {
    private static final double LIMIT_KARTU = 5_000_000;
    private final String nomorKartu;

    public BayarKartu(String nomorKartu) {
        // Constructor juga menjaga invariant ketika pembayaran dibuat tanpa GUI.
        try {
            String digit = bioskop.util.Validator.validasiKartu(nomorKartu);
            this.nomorKartu = digit.substring(12);
        } catch (bioskop.exception.InputTidakValidException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    @Override
    public String getNama() {
        return "Kartu Kredit";
    }

    @Override
    public void bayar(double jumlah) throws SaldoTidakCukupException {
        bioskop.util.Validator.cekNominal(jumlah);
        if (jumlah > LIMIT_KARTU) {
            throw new SaldoTidakCukupException(jumlah, LIMIT_KARTU);
        }
    }

    /** Menyembunyikan nomor kartu kecuali 4 digit terakhir (contoh penggunaan String). */
    public String getNomorTersamar() {
        return "**** **** **** " + nomorKartu.substring(nomorKartu.length() - 4);
    }
}
