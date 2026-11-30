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
        setDaemon(false); // transaksi aktif tidak dipotong saat jendela ditutup
    }

    @Override
    public void run() {
        Pemesanan hasil;
        try {
            Thread.sleep(2000); // simulasi menghubungi server pembayaran
            hasil = pekerjaan.call();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            saatGagal.accept(e);
            return;
        } catch (Exception e) {
            saatGagal.accept(e);
            return;
        }
        saatSukses.accept(hasil);
    }
}
