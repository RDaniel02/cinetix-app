package bioskop.gui;

import bioskop.model.Film;
import bioskop.model.Jadwal;
import bioskop.model.Pemesanan;
import bioskop.model.Reservasi;
import bioskop.service.PemesananService;
import bioskop.util.Konstanta;
import bioskop.util.AppPaths;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.io.IOException;
/**
 * [MATERI: JAVA GUI - JAVAFX]
 * Jendela utama. Berfungsi sebagai "pengatur navigasi" antar halaman (view).
 * Alur: Film -> Jadwal -> Kursi -> Pembayaran -> Struk.
 */
public class MainApp extends Application {
    private PemesananService service;
    private BorderPane root;

    @Override
    public void start(Stage stage) {
        try { service = new PemesananService(AppPaths.home().resolve("data")); }
        catch (IOException e) {
            Dialogs.error("Data CineTix tidak dapat dibuka", e.getMessage());
            Platform.exit();
            return;
        }
        root = new BorderPane();

        Label judul = new Label(Konstanta.NAMA_BIOSKOP);
        judul.getStyleClass().add("judul-aplikasi");
        Label subtitle = new Label("  /  Sistem pemesanan tiket bioskop");
        subtitle.getStyleClass().add("muted");
        HBox header = new HBox(10, judul, subtitle);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14,24,14,24));
        header.getStyleClass().add("header");
        root.setTop(header);

        tampilFilm();

        Scene scene = new Scene(root, 960, 720);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle(Konstanta.NAMA_BIOSKOP + " - Sistem Pemesanan Tiket");
        stage.setScene(scene);
        stage.setMinWidth(900); stage.setMinHeight(680);
        stage.setOnCloseRequest(e -> {
            if (root.getCenter() instanceof PembayaranView view && view.sedangProses()) {
                e.consume();
                Dialogs.peringatan("Pembayaran berlangsung", "Tunggu proses selesai sebelum menutup aplikasi.");
            }
        });
        stage.show();
    }

    private void tampil(Node halaman) {
        if (root.getCenter() instanceof PembayaranView view) view.bersihkan();
        root.setCenter(halaman);
    }

    public void tampilFilm() {
        tampil(new FilmView(this, service));
    }

    public void tampilJadwal(Film film) {
        // Penayangan menggunakan snapshot; navigasi katalog perlu objek film terdaftar.
        Film catalog = service.getDaftarFilm().stream().filter(f -> f.getId().equals(film.getId())).findFirst().orElse(null);
        if (catalog == null) { tampilFilm(); return; }
        tampil(new JadwalView(this, service, catalog));
    }

    public void tampilKursi(Jadwal jadwal) {
        tampil(new KursiView(this, service, jadwal));
    }

    public void tampilPembayaran(Reservasi reservasi) {
        tampil(new PembayaranView(this, service, reservasi));
    }

    public void tampilStruk(Pemesanan pemesanan, Runnable aksiKembali) {
        tampil(new StrukView(pemesanan, service.getSelesaiPesanan(pemesanan), false, aksiKembali));
    }

    @Override public void stop() throws IOException {
        if (root != null && root.getCenter() instanceof PembayaranView view) view.bersihkan();
        if (service != null) service.close();
    }

    public void tampilCekPesanan() { tampil(new CekPesananView(this,service)); }

    public void tampilStrukLookup(Pemesanan pemesanan) {
        tampil(new StrukView(pemesanan, service.getSelesaiPesanan(pemesanan), true, this::tampilCekPesanan));
    }

    public void tampilRiwayat() {
        tampil(new RiwayatView(this, service));
    }
}
