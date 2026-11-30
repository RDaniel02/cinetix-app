package bioskop.gui;

import bioskop.model.Film;
import bioskop.model.Jadwal;
import bioskop.model.Pemesanan;
import bioskop.model.Penahanan;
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

import java.time.LocalDate;

/**
 * [MATERI: JAVA GUI - JAVAFX]
 * Jendela utama. Berfungsi sebagai "pengatur navigasi" antar halaman (view).
 * Alur: Film -> Jadwal -> Kursi -> Pembayaran -> Struk. Dari halaman Film juga bisa ke Cek Pesanan.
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
        tampilJadwal(film, null);
    }

    /** tanggal boleh null: tanggal pertama yang dijual yang dipilih. */
    public void tampilJadwal(Film film, LocalDate tanggal) {
        tampil(new JadwalView(this, service, film, tanggal));
    }

    public void tampilKursi(Jadwal jadwal) {
        tampil(new KursiView(this, service, jadwal));
    }

    public void tampilPembayaran(Penahanan tahanan) {
        tampil(new PembayaranView(this, service, tahanan));
    }

    public void tampilStruk(Pemesanan pemesanan, Runnable aksiKembali) {
        tampil(new StrukView(pemesanan, aksiKembali));
    }

    public void tampilCekPesanan() {
        tampil(new CekPesananView(this, service));
    }
}
