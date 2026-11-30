package bioskop.thread;

import java.util.function.Consumer;
import java.util.function.IntSupplier;

/** Timer mengambil sisa waktu dari deadline service; retry tidak memperpanjang hold. */
public class KursiTimer implements Runnable {
    private final IntSupplier sisaWaktu;
    private final Consumer<Integer> saatTick;
    private final Runnable saatHabis;
    private volatile boolean aktif = true;
    private volatile Thread thread;

    public KursiTimer(IntSupplier sisaWaktu, Consumer<Integer> saatTick, Runnable saatHabis) {
        this.sisaWaktu = sisaWaktu; this.saatTick = saatTick; this.saatHabis = saatHabis;
    }
    @Override public void run() {
        thread = Thread.currentThread();
        try {
            while (aktif) {
                int sisa = sisaWaktu.getAsInt();
                if (!aktif) return;
                saatTick.accept(sisa);
                if (sisa <= 0) { if (aktif) saatHabis.run(); return; }
                Thread.sleep(200);
            }
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        finally { thread = null; }
    }
    public void hentikan() {
        aktif = false;
        Thread t = thread;
        if (t != null) t.interrupt();
    }
}
