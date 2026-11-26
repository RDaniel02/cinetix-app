package bioskop.thread;

import bioskop.model.Pemesanan;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * [MATERI: MULTITHREADING] Thread yang mensimulasikan proses pembayaran (jeda 2 detik)
 * di latar belakang agar tampilan tidak membeku. Hasil dikirim lewat callback.
 */
public class PembayaranThread extends Thread {
    private final Callable<Pemesanan> pekerjaan;
    private final Consumer<Pemesanan> saatSukses;
    private final Consumer<Exception> saatGagal;

    public PembayaranThread(Callable<Pemesanan> pekerjaan, Consumer<Pemesanan> saatSukses,
                            Consumer<Exception> saatGagal) {
        super("thread-pembayaran");
        this.pekerjaan = pekerjaan;
        this.saatSukses = saatSukses;
        this.saatGagal = saatGagal;
        setDaemon(true); // berhenti otomatis saat aplikasi ditutup
    }

    @Override
    public void run() {
        try {
            Thread.sleep(2000); // simulasi menghubungi server pembayaran
            Pemesanan hasil = pekerjaan.call();
            saatSukses.accept(hasil);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            saatGagal.accept(e);
        } catch (Exception e) {
            saatGagal.accept(e);
        }
    }
}
