package bioskop.gui;

import bioskop.exception.InputTidakValidException;
import bioskop.model.Jadwal;
import bioskop.model.Reservasi;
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
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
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

    private final MainApp app;
    private final PemesananService service;
    private final Jadwal jadwal;
    private final List<String> kursi;
    private final Reservasi reservasi;

    private final TextField fNama = new TextField();
    private final TextField fHp = new TextField();
    private final TextField fDana = new TextField();
    private final TextField fKartu = new TextField();
    private final ComboBox<String> cJenis = new ComboBox<>(FXCollections.observableArrayList(PemesananService.PAKET_TAMBAHAN));
    private final ComboBox<String> cMetode = new ComboBox<>(FXCollections.observableArrayList("Tunai", "E-Wallet", "Kartu Kredit"));
    private final Label lTotal = new Label();
    private final Label lKembalian = new Label();
    private final Label lRincian = new Label();
    private final Label lFasilitas = new Label();
    private final Label lTimer = new Label();
    private final Label lSaldo = new Label();
    private final Label lWallet = new Label("Saldo e-wallet");
    private final Label lDana = new Label("Uang diterima (Rp)");
    private final Label lKartu = new Label("Kode kartu demo (16 digit)");
    private final Button btnBayar = new Button("Bayar");
    private final Button btnBatal = new Button("Batal");

    private KursiTimer timer;
    private int generasi;
    private boolean proses;
    private boolean aktif = true;

    public PembayaranView(MainApp app, PemesananService service, Reservasi reservasi) {
        this.app = app;
        this.service = service;
        this.reservasi = reservasi;
        this.jadwal = reservasi.getJadwal();
        this.kursi = reservasi.getKursi();
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Checkout & pembayaran");
        judul.getStyleClass().add("judul-halaman");
        Label ringkasan = new Label(jadwal.getFilm().getJudul() + " | " + jadwal.getTanggal()+" | "+jadwal.getJam()+" – "+jadwal.getSelesai().toLocalTime()+(jadwal.getSelesai().toLocalDate().equals(jadwal.getTanggal())?"":" (+1 hari)") + " | "
                + jadwal.getStudio().getNama() + " | Kursi: " + String.join(", ", kursi));
        ringkasan.setWrapText(true); ringkasan.getStyleClass().add("panel");
        lTimer.getStyleClass().add("timer");
        lTotal.getStyleClass().add("total");

        cJenis.getSelectionModel().selectFirst();
        cMetode.getSelectionModel().selectFirst();
        cJenis.setOnAction(e -> perbaruiTotal());
        cMetode.setOnAction(e -> perbaruiMetode());
        fNama.setPromptText("Nama lengkap");
        fHp.setPromptText("08xxxxxxxxxx");
        fKartu.setText("4111111111111111");
        fHp.textProperty().addListener((o,a,b)->perbaruiKembalian());
        lSaldo.setWrapText(true); lSaldo.getStyleClass().add("total");
        fKartu.setEditable(false);
        fDana.textProperty().addListener((o,a,b)->perbaruiKembalian());
        lFasilitas.setWrapText(true);
        lFasilitas.setMaxWidth(450);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10); form.getStyleClass().add("panel");
        form.addRow(0, new Label("Nama"), fNama);
        form.addRow(1, new Label("No. HP"), fHp);
        form.addRow(2, new Label("Tambahan"), cJenis);
        form.add(lFasilitas, 1, 3);
        form.addRow(4, new Label("Metode bayar"), cMetode);
        form.addRow(5, lDana, fDana);
        form.addRow(6, lWallet, lSaldo);
        form.addRow(7, lKartu, fKartu);
        int min = jadwal.getFilm().getUsiaMinimum();
        Label ratingNote = new Label(min == 0 ? "Klasifikasi SU — semua umur." :
                "Klasifikasi " + jadwal.getFilm().getRating() + " — film ini diperuntukkan bagi penonton berusia " + min +
                " tahun ke atas. Pastikan seluruh penonton memenuhi klasifikasi usia sebelum memasuki studio.");
        ratingNote.setWrapText(true);
        ratingNote.setMaxWidth(Double.MAX_VALUE);
        ratingNote.getStyleClass().add("panel");

        btnBayar.getStyleClass().add("tombol-utama");
        btnBayar.setOnAction(e -> bayar());
        btnBatal.setOnAction(e -> batal());

        VBox content = new VBox(12, new Label("Pembayaran simulasi — gunakan data fiktif."), ringkasan, lTimer, ratingNote, form, lRincian, lTotal, lKembalian);
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true); VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().addAll(judul, scroll, new HBox(10, btnBayar, btnBatal));
        perbaruiTotal();
        perbaruiMetode();
        mulaiTimer();
    }

    private void perbaruiTotal() {
        Tiket tiket = service.buatTiket(cJenis.getValue(), jadwal);
        double total = service.hitungTotal(tiket, kursi.size());
        lTotal.setText("Total: " + Format.rupiah(total) + "  (" + kursi.size() + " tiket x "
                + Format.rupiah(tiket.hitungHarga()) + ")");
        lRincian.setWrapText(true);
        lKembalian.setWrapText(true);
        lRincian.setText("Harga dasar: "+Format.rupiah(jadwal.getHargaTiket()*kursi.size())+"   |   Tambahan: "+Format.rupiah(total-jadwal.getHargaTiket()*kursi.size()));
        lFasilitas.setText(tiket.getDeskripsi());
        perbaruiKembalian(); // polymorphism: isi berbeda tiap paket
    }

    private void tampilkan(javafx.scene.Node node, boolean visible) {
        node.setVisible(visible); node.setManaged(visible);
    }

    private void perbaruiMetode() {
        boolean kartu = "Kartu Kredit".equals(cMetode.getValue());
        boolean tunai = "Tunai".equals(cMetode.getValue());
        boolean wallet = "E-Wallet".equals(cMetode.getValue());
        tampilkan(lKartu,kartu); tampilkan(fKartu,kartu);
        tampilkan(lDana,tunai); tampilkan(fDana,tunai);
        tampilkan(lWallet,wallet); tampilkan(lSaldo,wallet);
        perbaruiKembalian();
    }

    private void perbaruiKembalian() {
        lKembalian.setText("");
        if (cJenis.getValue()==null) return;
        double total = service.hitungTotal(cJenis.getValue(),jadwal,kursi.size());
        if ("E-Wallet".equals(cMetode.getValue())) {
            try {
                long saldo = service.getSaldoWallet(fHp.getText());
                lSaldo.setText(Format.rupiah(saldo));
                lKembalian.setText(saldo < total ? "Saldo kurang: "+Format.rupiah(total-saldo) : "Saldo setelah bayar: "+Format.rupiah(saldo-total));
            } catch (InputTidakValidException e) { lSaldo.setText("Masukkan nomor HP valid"); }
            catch (IllegalStateException e) { lSaldo.setText("Tidak tersedia"); lKembalian.setText(e.getMessage()); }
        } else if ("Tunai".equals(cMetode.getValue())) {
            try {
                double sisa=Validator.parseNominal(fDana.getText())-total;
                lKembalian.setText(sisa<0 ? "Dana kurang: "+Format.rupiah(-sisa) : "Kembalian: "+Format.rupiah(sisa));
            } catch (InputTidakValidException e) { lKembalian.setText("Masukkan nominal tunai yang valid."); }
        } else { lKembalian.setText("Kartu uji tetap — bukan kartu bank sungguhan."); }
    }

    /** Polymorphism: variabel bertipe interface Pembayaran, isinya object berbeda-beda. */
    private Pembayaran buatPembayaran() throws InputTidakValidException {
        switch (cMetode.getValue()) {
            case "E-Wallet":
                return new BayarEWallet();
            case "Kartu Kredit":
                return new BayarKartu(Validator.validasiKartu(fKartu.getText()));
            default:
                return new BayarTunai(Validator.parseNominal(fDana.getText()));
        }
    }

    private void mulaiTimer() {
        int versi = ++generasi;
        timer = new KursiTimer(() -> service.sisaDetik(reservasi),
                sisa -> Platform.runLater(() -> {
                    if (aktif && !proses && versi == generasi)
                        lTimer.setText(String.format("Selesaikan pembayaran dalam %02d:%02d", sisa / 60, sisa % 60));
                }),
                () -> Platform.runLater(() -> {
                    if (aktif && !proses && versi == generasi) waktuHabis();
                }));
        Thread t = new Thread(timer, "thread-timer-kursi");
        t.setDaemon(true);
        t.start();
    }

    private void hentikanTimer() {
        generasi++;
        if (timer != null) timer.hentikan();
    }

    private void waktuHabis() {
        if (!aktif || proses) return;
        service.expire(reservasi);
        if (service.masihDitahan(reservasi)) { mulaiTimer(); return; }
        bersihkan();
        app.tampilKursi(jadwal);
        Dialogs.peringatan("Reservasi berakhir", "Kursi sudah dilepas. Silakan pilih ulang.");
    }

    private void batal() {
        if (proses) return;
        bersihkan();
        app.tampilKursi(jadwal);
    }

    public boolean sedangProses() { return proses; }

    public void bersihkan() {
        if (!aktif || proses) return;
        aktif = false;
        hentikanTimer();
        service.lepasTahan(reservasi);
    }

    private void setSedangProses(boolean proses) {
        this.proses = proses;
        btnBayar.setDisable(proses);
        btnBatal.setDisable(proses);
        fNama.setDisable(proses); fHp.setDisable(proses); fDana.setDisable(proses);
        fKartu.setDisable(proses); cJenis.setDisable(proses); cMetode.setDisable(proses);
        btnBayar.setText(proses ? "Memproses..." : "Bayar");
    }

    private void bayar() {
        if (!aktif || proses) return;
        PemesananService.Attempt attempt;
        try {
            Pelanggan pelanggan = new Pelanggan(Validator.validasiNama(fNama.getText()),
                    Validator.validasiHp(fHp.getText()));
            Pembayaran pembayaran = buatPembayaran();
            attempt = service.mulaiPembayaran(reservasi, cJenis.getValue(), pelanggan, pembayaran);
        } catch (InputTidakValidException | RuntimeException ex) {
            if (!service.masihDitahan(reservasi)) waktuHabis();
            else Dialogs.peringatan("Input Tidak Valid", ex.getMessage());
            return;
        }
        setSedangProses(true);
        hentikanTimer();
        lTimer.setText("Pembayaran sedang diproses...");
        new PembayaranThread(
                () -> service.prosesPemesanan(attempt),
                hasil -> Platform.runLater(() -> {
                    setSedangProses(false);
                    if (aktif) app.tampilStruk(hasil, app::tampilFilm);
                }),
                galat -> Platform.runLater(() -> {
                    service.batalkanAttempt(attempt); // no-op jika sudah ditangani service
                    setSedangProses(false);
                    if (!aktif) return;
                    if (service.masihDitahan(reservasi)) {
                        perbaruiKembalian();
                        mulaiTimer();
                        Dialogs.error("Pembayaran Gagal", galat.getMessage());
                    } else {
                        bersihkan();
                        app.tampilKursi(jadwal);
                        Dialogs.error("Pembayaran Gagal", galat.getMessage());
                    }
                })).start();
    }
}
