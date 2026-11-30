package bioskop.gui;

import bioskop.exception.InputTidakValidException;
import bioskop.exception.KursiSudahDipesanException;
import bioskop.exception.PemesananGagalException;
import bioskop.exception.SaldoTidakCukupException;
import bioskop.model.Jadwal;
import bioskop.model.Pelanggan;
import bioskop.model.Penahanan;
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
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Halaman 4: data pelanggan, jenis tiket, metode bayar.
 * [MATERI: MULTITHREADING] KursiTimer (hitung mundur) dan PembayaranThread berjalan di thread terpisah;
 * perubahan tampilan dari thread lain harus lewat Platform.runLater().
 * Kursi yang dibayar adalah kursi yang ditahan (Penahanan), bukan sekadar daftar kode kursi.
 */
public class PembayaranView extends VBox {
    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final MainApp app;
    private final PemesananService service;
    private final Penahanan tahanan;
    private final Jadwal jadwal;
    private final List<String> kursi;
    private final int usiaMinimum;

    private final TextField fNama = new TextField();
    private final TextField fHp = new TextField();
    private final TextField fDana = new TextField();
    private final TextField fKartu = new TextField();
    private final TextField fKadaluarsa = new TextField();
    private final TextField fCvv = new TextField();
    private final TextField fLahir = new TextField();
    private final CheckBox cbUsia = new CheckBox();
    private final ComboBox<String> cJenis = new ComboBox<>(FXCollections.observableArrayList(PemesananService.PAKET_TAMBAHAN));
    private final ComboBox<String> cMetode = new ComboBox<>(FXCollections.observableArrayList("Tunai", "E-Wallet", "Kartu Kredit"));
    private final Label lTotal = new Label();
    private final Label lFasilitas = new Label();
    private final Label lTimer = new Label();
    private final Label lSaldo = new Label();
    private final Label lDana = new Label("Uang diterima (Rp)");
    private final Label lKartu = new Label("Nomor kartu (16 digit)");
    private final Label lKadaluarsa = new Label("Berlaku sampai (BB/TT)");
    private final Label lCvv = new Label("CVV (3 digit)");
    private final Label lLahir = new Label("Tanggal lahir pemesan");
    private final Button btnBayar = new Button("Bayar");
    private final Button btnBatal = new Button("Batal");

    private KursiTimer timer;
    private volatile boolean sedangProses = false;

    public PembayaranView(MainApp app, PemesananService service, Penahanan tahanan) {
        this.app = app;
        this.service = service;
        this.tahanan = tahanan;
        this.jadwal = tahanan.getJadwal();
        this.kursi = tahanan.getKursi();
        this.usiaMinimum = jadwal.getFilm().getUsiaMinimum();
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Pembayaran");
        judul.getStyleClass().add("judul-halaman");
        Label ringkasan = new Label(jadwal.getFilm().getJudul() + " | "
                + jadwal.getTanggal().format(FORMAT_TANGGAL) + " " + jadwal.getJam() + " | "
                + jadwal.getStudio().getNama() + " | Kursi: " + String.join(", ", kursi));
        lTimer.getStyleClass().add("timer");
        lTotal.getStyleClass().add("total");

        cJenis.getSelectionModel().selectFirst();
        cMetode.getSelectionModel().selectFirst();
        cJenis.setOnAction(e -> perbaruiTotal());
        cMetode.setOnAction(e -> perbaruiMetode());
        fNama.setPromptText("Nama lengkap");
        fHp.setPromptText("08xxxxxxxxxx atau +62...");
        fHp.textProperty().addListener((nilai, lama, baru) -> perbaruiSaldo());
        fKadaluarsa.setPromptText("08/29");
        fCvv.setPromptText("123");
        fLahir.setPromptText("hh-bb-tttt, contoh 17-08-2005");
        cbUsia.setText("Saya menyatakan semua penonton berusia minimal " + usiaMinimum
                + " tahun (diperiksa lagi di pintu studio)");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, new Label("Nama"), fNama);
        form.addRow(1, new Label("No. HP"), fHp);
        form.addRow(2, new Label("Tambahan"), cJenis, lFasilitas);
        form.addRow(3, new Label("Metode bayar"), cMetode, lSaldo);
        form.addRow(4, lDana, fDana);
        form.addRow(5, lKartu, fKartu);
        form.addRow(6, lKadaluarsa, fKadaluarsa);
        form.addRow(7, lCvv, fCvv);
        form.addRow(8, lLahir, fLahir);

        btnBayar.getStyleClass().add("tombol-utama");
        btnBayar.setOnAction(e -> bayar());
        btnBatal.setOnAction(e -> batal());

        getChildren().addAll(judul, ringkasan, lTimer, form);
        if (usiaMinimum > 0) {
            getChildren().add(cbUsia);
        }
        getChildren().addAll(lTotal, new HBox(10, btnBayar, btnBatal));
        perbaruiTotal();
        perbaruiMetode();
        tampil(usiaMinimum > 0, lLahir, fLahir);
        mulaiTimer(service.sisaDetik(tahanan));
    }

    /** Menampilkan atau menyembunyikan komponen (yang disembunyikan tidak memakan tempat). */
    private void tampil(boolean terlihat, Node... komponen) {
        for (Node n : komponen) {
            n.setVisible(terlihat);
            n.setManaged(terlihat);
        }
    }

    private void perbaruiTotal() {
        Tiket tiket = service.buatTiket(cJenis.getValue(), jadwal);
        double total = service.hitungTotal(tiket, kursi.size());
        lTotal.setText("Total: " + Format.rupiah(total) + "  (" + kursi.size() + " tiket x "
                + Format.rupiah(tiket.hitungHarga()) + ")");
        lFasilitas.setText(tiket.getDeskripsi()); // polymorphism: isi berbeda tiap paket
    }

    private void perbaruiMetode() {
        String metode = cMetode.getValue();
        boolean kartu = "Kartu Kredit".equals(metode);
        tampil(kartu, lKartu, fKartu, lKadaluarsa, fKadaluarsa, lCvv, fCvv);
        tampil("Tunai".equals(metode), lDana, fDana);
        perbaruiSaldo();
    }

    /** Untuk e-wallet, saldo diambil dari dompet milik nomor HP yang diketik. */
    private void perbaruiSaldo() {
        if (!"E-Wallet".equals(cMetode.getValue())) {
            lSaldo.setText("");
            return;
        }
        try {
            String hp = Validator.validasiHp(fHp.getText());
            lSaldo.setText("Saldo e-wallet: " + Format.rupiah(service.dompetUntuk(hp).getSaldo()));
        } catch (InputTidakValidException e) {
            lSaldo.setText("Isi No. HP untuk melihat saldo e-wallet");
        }
    }

    /** Polymorphism: variabel bertipe interface Pembayaran, isinya object berbeda-beda. */
    private Pembayaran buatPembayaran(Pelanggan pelanggan) throws InputTidakValidException {
        switch (cMetode.getValue()) {
            case "E-Wallet":
                return new BayarEWallet(service.dompetUntuk(pelanggan.getNoHp()));
            case "Kartu Kredit":
                String nomor = Validator.validasiKartu(fKartu.getText());
                Validator.validasiKadaluarsa(fKadaluarsa.getText(), YearMonth.now());
                Validator.validasiCvv(fCvv.getText());
                return new BayarKartu(nomor);
            default:
                return new BayarTunai(Validator.parseNominal(fDana.getText()));
        }
    }

    /** Untuk film dengan batas usia: tanggal lahir wajib dan pernyataan harus dicentang. */
    private LocalDate ambilTanggalLahir() throws InputTidakValidException {
        if (usiaMinimum == 0) {
            return null;
        }
        LocalDate lahir = Validator.parseTanggalLahir(fLahir.getText(), LocalDate.now());
        service.validasiUsia(jadwal.getFilm(), lahir, jadwal.getTanggal());
        if (!cbUsia.isSelected()) {
            throw new InputTidakValidException("Centang pernyataan batas usia penonton terlebih dahulu.");
        }
        return lahir; // tanggal lahir hanya dipakai untuk pemeriksaan, tidak disimpan
    }

    private void mulaiTimer(int detik) {
        timer = new KursiTimer(detik,
                sisa -> Platform.runLater(() -> lTimer.setText(String.format(
                        "Selesaikan pembayaran dalam %02d:%02d", sisa / 60, sisa % 60))),
                () -> Platform.runLater(this::waktuHabis));
        Thread t = new Thread(timer, "thread-timer-kursi");
        t.setDaemon(true);
        t.start();
    }

    private void waktuHabis() {
        if (sedangProses) {
            return; // pembayaran sudah berjalan, penahanan dilindungi oleh Jadwal
        }
        service.lepasTahan(tahanan);
        Dialogs.peringatan("Waktu Habis", "Kursi dilepas karena pembayaran belum selesai.");
        app.tampilKursi(jadwal);
    }

    private void batal() {
        timer.hentikan();
        service.lepasTahan(tahanan);
        app.tampilKursi(jadwal);
    }

    private void setSedangProses(boolean proses) {
        sedangProses = proses;
        btnBayar.setDisable(proses);
        btnBatal.setDisable(proses);
        btnBayar.setText(proses ? "Memproses..." : "Bayar");
    }

    private void bayar() {
        if (sedangProses) {
            return;
        }
        try {
            Pelanggan pelanggan = new Pelanggan(Validator.validasiNama(fNama.getText()),
                    Validator.validasiHp(fHp.getText()));
            Pembayaran pembayaran = buatPembayaran(pelanggan);
            LocalDate lahir = ambilTanggalLahir();
            String jenis = cJenis.getValue();

            // Kunci penahanan sekarang juga, supaya tidak kedaluwarsa selama pembayaran diproses.
            service.mulaiProses(tahanan);
            setSedangProses(true);
            timer.hentikan();

            new PembayaranThread(
                    () -> service.prosesPemesanan(tahanan, jenis, pelanggan, pembayaran, lahir),
                    hasil -> Platform.runLater(() -> app.tampilStruk(hasil, app::tampilFilm)),
                    galat -> Platform.runLater(() -> tanganiGalat(galat))).start();
        } catch (InputTidakValidException ex) {
            Dialogs.peringatan("Input Tidak Valid", ex.getMessage());
        } catch (KursiSudahDipesanException ex) {
            timer.hentikan();
            Dialogs.error("Waktu Habis", ex.getMessage());
            app.tampilKursi(jadwal);
        }
    }

    /**
     * Pembayaran gagal. Kesalahan yang bisa diperbaiki pembeli (uang kurang, saldo kurang, data
     * gagal tersimpan) membuat timer berjalan lagi. Selain itu kursi dilepas dan pembeli kembali
     * ke halaman sebelumnya.
     */
    private void tanganiGalat(Exception galat) {
        service.batalProses(tahanan);
        setSedangProses(false);
        Dialogs.error("Pembayaran Gagal", galat.getMessage());

        boolean bisaDiulang = galat instanceof SaldoTidakCukupException
                || galat instanceof InputTidakValidException
                || (galat instanceof PemesananGagalException
                && ((PemesananGagalException) galat).isBisaDicobaLagi());
        int sisa = service.sisaDetik(tahanan);
        if (bisaDiulang && sisa > 0) {
            perbaruiSaldo();
            mulaiTimer(sisa);
        } else if (bisaDiulang) {
            waktuHabis();
        } else {
            service.lepasTahan(tahanan);
            app.tampilJadwal(jadwal.getFilm(), jadwal.getTanggal());
        }
    }
}
