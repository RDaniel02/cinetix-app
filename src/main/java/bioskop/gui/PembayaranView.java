package bioskop.gui;

import bioskop.exception.InputTidakValidException;
import bioskop.model.Jadwal;
import bioskop.model.Pelanggan;
import bioskop.pembayaran.BayarEWallet;
import bioskop.pembayaran.BayarKartu;
import bioskop.pembayaran.BayarTunai;
import bioskop.pembayaran.Pembayaran;
import bioskop.service.PemesananService;
import bioskop.thread.KursiTimer;
import bioskop.thread.PembayaranThread;
import bioskop.tiket.Tiket;
import bioskop.util.Format;
import bioskop.util.Validator;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Halaman 4: data pelanggan, jenis tiket, metode bayar.
 * [MATERI: MULTITHREADING] KursiTimer (hitung mundur) dan PembayaranThread berjalan di thread terpisah;
 * perubahan tampilan dari thread lain harus lewat Platform.runLater().
 */
public class PembayaranView extends VBox {
    private static final int BATAS_DETIK = 120;

    private final MainApp app;
    private final PemesananService service;
    private final Jadwal jadwal;
    private final List<String> kursi;

    private final TextField fNama = new TextField();
    private final TextField fHp = new TextField();
    private final TextField fDana = new TextField();
    private final TextField fKartu = new TextField();
    private final ComboBox<String> cJenis = new ComboBox<>(FXCollections.observableArrayList(PemesananService.PAKET_TAMBAHAN));
    private final ComboBox<String> cMetode = new ComboBox<>(FXCollections.observableArrayList("Tunai", "E-Wallet", "Kartu Kredit"));
    private final Label lTotal = new Label();
    private final Label lFasilitas = new Label();
    private final Label lTimer = new Label();
    private final Label lDana = new Label("Uang diterima (Rp)");
    private final Label lKartu = new Label("Nomor kartu (16 digit)");
    private final Button btnBayar = new Button("Bayar");
    private final Button btnBatal = new Button("Batal");

    private KursiTimer timer;
    private volatile int sisaDetik = BATAS_DETIK;

    public PembayaranView(MainApp app, PemesananService service, Jadwal jadwal, List<String> kursi) {
        this.app = app;
        this.service = service;
        this.jadwal = jadwal;
        this.kursi = kursi;
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Pembayaran");
        judul.getStyleClass().add("judul-halaman");
        Label ringkasan = new Label(jadwal.getFilm().getJudul() + " | " + jadwal.getJam() + " | "
                + jadwal.getStudio().getNama() + " | Kursi: " + String.join(", ", kursi));
        lTimer.getStyleClass().add("timer");
        lTotal.getStyleClass().add("total");

        cJenis.getSelectionModel().selectFirst();
        cMetode.getSelectionModel().selectFirst();
        cJenis.setOnAction(e -> perbaruiTotal());
        cMetode.setOnAction(e -> perbaruiMetode());
        fNama.setPromptText("Nama lengkap");
        fHp.setPromptText("08xxxxxxxxxx");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, new Label("Nama"), fNama);
        form.addRow(1, new Label("No. HP"), fHp);
        form.addRow(2, new Label("Tambahan"), cJenis, lFasilitas);
        form.addRow(3, new Label("Metode bayar"), cMetode);
        form.addRow(4, lDana, fDana);
        form.addRow(5, lKartu, fKartu);

        btnBayar.getStyleClass().add("tombol-utama");
        btnBayar.setOnAction(e -> bayar());
        btnBatal.setOnAction(e -> batal());

        getChildren().addAll(judul, ringkasan, lTimer, form, lTotal, new HBox(10, btnBayar, btnBatal));
        perbaruiTotal();
        perbaruiMetode();
        mulaiTimer(BATAS_DETIK);
    }

    private void perbaruiTotal() {
        Tiket tiket = service.buatTiket(cJenis.getValue(), jadwal);
        double total = service.hitungTotal(tiket, kursi.size());
        lTotal.setText("Total: " + Format.rupiah(total) + "  (" + kursi.size() + " tiket x "
                + Format.rupiah(tiket.hitungHarga()) + ")");
        lFasilitas.setText(tiket.getDeskripsi()); // polymorphism: isi berbeda tiap paket
    }

    private void perbaruiMetode() {
        boolean kartu = "Kartu Kredit".equals(cMetode.getValue());
        lKartu.setVisible(kartu);
        fKartu.setVisible(kartu);
        lDana.setVisible(!kartu);
        fDana.setVisible(!kartu);
        lDana.setText("Tunai".equals(cMetode.getValue()) ? "Uang diterima (Rp)" : "Saldo e-wallet (Rp)");
    }

    /** Polymorphism: variabel bertipe interface Pembayaran, isinya object berbeda-beda. */
    private Pembayaran buatPembayaran() throws InputTidakValidException {
        switch (cMetode.getValue()) {
            case "E-Wallet":
                return new BayarEWallet(Validator.parseNominal(fDana.getText()));
            case "Kartu Kredit":
                return new BayarKartu(Validator.validasiKartu(fKartu.getText()));
            default:
                return new BayarTunai(Validator.parseNominal(fDana.getText()));
        }
    }

    private void mulaiTimer(int detik) {
        timer = new KursiTimer(detik,
                sisa -> {
                    sisaDetik = sisa;
                    Platform.runLater(() -> lTimer.setText(String.format(
                            "Selesaikan pembayaran dalam %02d:%02d", sisa / 60, sisa % 60)));
                },
                () -> Platform.runLater(this::waktuHabis));
        Thread t = new Thread(timer, "thread-timer-kursi");
        t.setDaemon(true);
        t.start();
    }

    private void waktuHabis() {
        service.lepasTahan(jadwal, kursi);
        Dialogs.peringatan("Waktu Habis", "Kursi dilepas karena pembayaran belum selesai.");
        app.tampilKursi(jadwal);
    }

    private void batal() {
        timer.hentikan();
        service.lepasTahan(jadwal, kursi);
        app.tampilKursi(jadwal);
    }

    private void setSedangProses(boolean proses) {
        btnBayar.setDisable(proses);
        btnBatal.setDisable(proses);
        btnBayar.setText(proses ? "Memproses..." : "Bayar");
    }

    private void bayar() {
        try {
            Pelanggan pelanggan = new Pelanggan(Validator.validasiNama(fNama.getText()),
                    Validator.validasiHp(fHp.getText()));
            Pembayaran pembayaran = buatPembayaran();
            String jenis = cJenis.getValue();

            setSedangProses(true);
            timer.hentikan(); // pembayaran sedang diproses, timer dijeda

            new PembayaranThread(
                    () -> service.prosesPemesanan(jadwal, kursi, jenis, pelanggan, pembayaran),
                    hasil -> Platform.runLater(() -> app.tampilStruk(hasil, app::tampilFilm)),
                    galat -> Platform.runLater(() -> {
                        setSedangProses(false);
                        Dialogs.error("Pembayaran Gagal", galat.getMessage());
                        if (sisaDetik > 0) {
                            mulaiTimer(sisaDetik);
                        } else {
                            waktuHabis();
                        }
                    })).start();
        } catch (InputTidakValidException ex) {
            Dialogs.peringatan("Input Tidak Valid", ex.getMessage());
        }
    }
}
