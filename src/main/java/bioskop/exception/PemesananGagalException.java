package bioskop.exception;

/**
 * [MATERI: EXCEPTIONS] Dilempar saat pemesanan tidak bisa dilanjutkan, misalnya film sudah mulai
 * tayang atau data gagal disimpan. bisaDicobaLagi menandakan apakah pembeli boleh mencoba lagi
 * dengan kursi yang sama.
 */
public class PemesananGagalException extends Exception {
    private final boolean bisaDicobaLagi;

    public PemesananGagalException(String pesan, boolean bisaDicobaLagi) {
        super(pesan);
        this.bisaDicobaLagi = bisaDicobaLagi;
    }

    public boolean isBisaDicobaLagi() {
        return bisaDicobaLagi;
    }
}
