package bioskop.gui;

import bioskop.model.Film;
import bioskop.model.Jadwal;
import bioskop.model.Pemesanan;
import bioskop.service.PemesananService;
import bioskop.util.Konstanta;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.util.List;

/**
 * [MATERI: JAVA GUI - JAVAFX]
 * Jendela utama. Berfungsi sebagai "pengatur navigasi" antar halaman (view).
 * Alur: Film -> Jadwal -> Kursi -> Pembayaran -> Struk.
 */
public class MainApp extends Application {
    private final PemesananService service = new PemesananService();
    private BorderPane root;

    @Override
    public void start(Stage stage) {
        root = new BorderPane();

        Label judul = new Label(Konstanta.NAMA_BIOSKOP);
        judul.getStyleClass().add("judul-aplikasi");
        HBox header = new HBox(judul);
        header.setAlignment(Pos.CENTER);
        header.setPadding(new Insets(14));
        header.getStyleClass().add("header");
        root.setTop(header);

        tampilFilm();

        Scene scene = new Scene(root, 960, 720);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle(Konstanta.NAMA_BIOSKOP + " - Sistem Pemesanan Tiket");
        stage.setScene(scene);
        stage.show();
    }

    private void tampil(Node halaman) {
        root.setCenter(halaman);
    }

    public void tampilFilm() {
        tampil(new FilmView(this, service));
    }

    public void tampilJadwal(Film film) {
        tampil(new JadwalView(this, service, film));
    }

    public void tampilKursi(Jadwal jadwal) {
        tampil(new KursiView(this, service, jadwal));
    }

    public void tampilPembayaran(Jadwal jadwal, List<String> kursi) {
        tampil(new PembayaranView(this, service, jadwal, kursi));
    }

    public void tampilStruk(Pemesanan pemesanan, Runnable aksiKembali) {
        tampil(new StrukView(pemesanan, aksiKembali));
    }

    public void tampilRiwayat() {
        tampil(new RiwayatView(this, service));
    }
}
