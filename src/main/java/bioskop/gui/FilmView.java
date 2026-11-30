package bioskop.gui;

import bioskop.model.Film;
import bioskop.service.PemesananService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Halaman 1 (sudut pandang pelanggan): daftar film yang sedang tayang. */
public class FilmView extends VBox {
    private final MainApp app;
    private final TableView<Film> tabel = new TableView<>();

    public FilmView(MainApp app, PemesananService service) {
        this.app = app;
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Sedang Tayang");
        judul.getStyleClass().add("judul-halaman");

        TableColumn<Film, String> cJudul = new TableColumn<>("Judul");
        cJudul.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getJudul()));
        cJudul.setPrefWidth(320);
        TableColumn<Film, String> cGenre = new TableColumn<>("Genre");
        cGenre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGenre()));
        cGenre.setPrefWidth(160);
        TableColumn<Film, String> cDurasi = new TableColumn<>("Durasi");
        cDurasi.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDurasi() + " menit"));
        cDurasi.setPrefWidth(120);
        TableColumn<Film, String> cRating = new TableColumn<>("Rating");
        cRating.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRating()));
        cRating.setPrefWidth(90);
        tabel.getColumns().add(cJudul);
        tabel.getColumns().add(cGenre);
        tabel.getColumns().add(cDurasi);
        tabel.getColumns().add(cRating);
        tabel.setItems(FXCollections.observableArrayList(service.getDaftarFilm()));
        VBox.setVgrow(tabel, Priority.ALWAYS);

        Button btnPilih = new Button("Pilih Film");
        btnPilih.getStyleClass().add("tombol-utama");
        btnPilih.setOnAction(e -> pilihFilm());

        Button btnCekPesanan = new Button("Cek Pesanan");
        btnCekPesanan.setOnAction(e -> app.tampilCekPesanan());

        getChildren().addAll(judul, tabel, new HBox(10, btnPilih, btnCekPesanan));
    }

    private void pilihFilm() {
        Film film = tabel.getSelectionModel().getSelectedItem();
        if (film == null) {
            Dialogs.peringatan("Belum Memilih", "Klik salah satu film di tabel terlebih dahulu.");
            return;
        }
        app.tampilJadwal(film);
    }
}
