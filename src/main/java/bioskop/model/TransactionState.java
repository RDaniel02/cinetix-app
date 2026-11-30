package bioskop.model;

import java.time.LocalDate;
import java.util.*;

/** Snapshot transaksi; map/list tidak bisa dimodifikasi oleh pemanggil. */
public record TransactionState(String legacyHash, Set<LocalDate> published, List<Jadwal> shows,
        Map<String,Pemesanan> bookings, Map<String,String> showIds, Map<String,Long> wallets) {
    public TransactionState {
        published=Set.copyOf(published); shows=List.copyOf(shows); bookings=Map.copyOf(bookings);
        showIds=Map.copyOf(showIds); wallets=Map.copyOf(wallets);
    }
    public static final long INITIAL_BALANCE=500_000L;
}
