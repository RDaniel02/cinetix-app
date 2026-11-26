package bioskop.exception;

/** [MATERI: EXCEPTIONS] Dilempar saat input pengguna tidak valid. */
public class InputTidakValidException extends Exception {
    public InputTidakValidException(String pesan) {
        super(pesan);
    }
}
