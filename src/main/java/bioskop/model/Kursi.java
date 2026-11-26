package bioskop.model;

/** [MATERI: OOP INTRODUCTION] Representasi satu kursi, dengan status berupa enum. */
public class Kursi {
    public enum Status { TERSEDIA, TERPESAN, DIPILIH }

    private final char baris;
    private final int nomor;
    private Status status = Status.TERSEDIA;

    public Kursi(char baris, int nomor) {
        this.baris = baris;
        this.nomor = nomor;
    }

    /** Contoh kode: A1, B7, H10 */
    public String getKode() {
        return baris + String.valueOf(nomor);
    }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    @Override
    public String toString() {
        return getKode();
    }
}
