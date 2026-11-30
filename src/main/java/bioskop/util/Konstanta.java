package bioskop.util;

/** Konstanta aplikasi. Ganti NAMA_BIOSKOP di sini untuk mengubah nama di seluruh aplikasi dan struk. */
public final class Konstanta {
    private Konstanta() { }

    public static final String NAMA_BIOSKOP = "CineTix";

    /** Berapa hari ke depan (termasuk hari ini) jadwal dijual. */
    public static final int HARI_PENJUALAN = 7;

    /** Lama kursi ditahan selama pembeli mengisi data dan membayar. */
    public static final int DURASI_TAHAN_DETIK = 120;

    /** Jeda antar tayangan di satu studio (bersih-bersih dan iklan). */
    public static final int JEDA_BERSIH_MENIT = 20;

    /** Saldo awal dompet e-wallet simulasi untuk setiap nomor HP baru. */
    public static final double SALDO_AWAL_EWALLET = 500_000;
}
