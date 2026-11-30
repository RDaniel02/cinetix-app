package bioskop.model;

import java.util.List;
import java.util.UUID;

/** Token reservasi immutable; status dikelola oleh PemesananService. */
public final class Reservasi {
    private final UUID token = UUID.randomUUID();
    private final Jadwal jadwal;
    private final List<String> kursi;
    private final long deadline;

    public Reservasi(Jadwal jadwal, List<String> kursi, long deadline) {
        this.jadwal = jadwal;
        this.kursi = List.copyOf(kursi);
        this.deadline = deadline;
    }
    public UUID getToken() { return token; }
    public Jadwal getJadwal() { return jadwal; }
    public List<String> getKursi() { return kursi; }
    public long getDeadline() { return deadline; }
}
