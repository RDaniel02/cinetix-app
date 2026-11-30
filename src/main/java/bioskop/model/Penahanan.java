package bioskop.model;

import java.time.Instant;
import java.util.List;

/**
 * Penahanan kursi atas nama satu transaksi, dengan batas waktu. Selama pembayaran diproses,
 * penahanan tidak kedaluwarsa. Hanya Jadwal yang boleh mengubah status penahanan.
 */
public final class Penahanan {
    private final Jadwal jadwal;
    private final List<String> kursi;
    private final Instant kedaluwarsa;
    private volatile boolean diproses;

    Penahanan(Jadwal jadwal, List<String> kursi, Instant kedaluwarsa) {
        this.jadwal = jadwal;
        this.kursi = List.copyOf(kursi);
        this.kedaluwarsa = kedaluwarsa;
    }

    public Jadwal getJadwal() { return jadwal; }
    public List<String> getKursi() { return kursi; }
    public Instant getKedaluwarsa() { return kedaluwarsa; }
    public boolean isDiproses() { return diproses; }

    void setDiproses(boolean diproses) { this.diproses = diproses; }
}
