package bioskop.thread;

import java.util.function.Consumer;

/**
 * [MATERI: MULTITHREADING] Timer hitung mundur (Runnable). Jika waktu habis dan pembayaran
 * belum selesai, kursi yang ditahan dilepas kembali lewat callback saatHabis.
 */
public class KursiTimer implements Runnable {
    private final int detikAwal;
    private final Consumer<Integer> saatTick;
    private final Runnable saatHabis;
    private volatile boolean aktif = true; // volatile: terlihat oleh semua thread

    public KursiTimer(int detikAwal, Consumer<Integer> saatTick, Runnable saatHabis) {
        this.detikAwal = detikAwal;
        this.saatTick = saatTick;
        this.saatHabis = saatHabis;
    }

    @Override
    public void run() {
        int sisa = detikAwal;
        while (aktif && sisa > 0) {
            saatTick.accept(sisa);
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            sisa--;
        }
        if (aktif) {
            saatTick.accept(0);
            saatHabis.run();
        }
    }

    public void hentikan() {
        aktif = false;
    }
}
