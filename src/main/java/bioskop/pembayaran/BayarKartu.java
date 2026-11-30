package bioskop.pembayaran;

import bioskop.exception.SaldoTidakCukupException;

/**
 * [MATERI: POLYMORPHISM] Pembayaran kartu kredit (simulasi). Nomor, masa berlaku, dan CVV sudah
 * divalidasi oleh Validator sebelum object ini dibuat.
 */
public class BayarKartu implements Pembayaran {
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
        // Simulasi: kartu yang valid selalu disetujui bank.
    }

    /** Menyembunyikan nomor kartu kecuali 4 digit terakhir (contoh penggunaan String). */
    public String getNomorTersamar() {
        return "**** **** **** " + nomorKartu.substring(nomorKartu.length() - 4);
    }
}
