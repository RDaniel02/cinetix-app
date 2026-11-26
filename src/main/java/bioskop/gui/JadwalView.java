package bioskop.gui;

import bioskop.model.Film;
import bioskop.model.Jadwal;
import bioskop.service.PemesananService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Halaman 2: memilih jam tayang. */
public class JadwalView extends VBox {
    public JadwalView(MainApp app, PemesananService service, Film film) {
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Pilih Jadwal: " + film.getJudul());
        judul.getStyleClass().add("judul-halaman");

        ListView<Jadwal> daftar = new ListView<>(FXCollections.observableArrayList(service.getJadwal(film)));
        VBox.setVgrow(daftar, Priority.ALWAYS);

        Button btnLanjut = new Button("Lanjut");
        btnLanjut.getStyleClass().add("tombol-utama");
        btnLanjut.setOnAction(e -> {
            Jadwal dipilih = daftar.getSelectionModel().getSelectedItem();
            if (dipilih == null) {
                Dialogs.peringatan("Belum Memilih", "Pilih salah satu jam tayang.");
                return;
            }
            app.tampilKursi(dipilih);
        });

        Button btnKembali = new Button("Kembali");
        btnKembali.setOnAction(e -> app.tampilFilm());

        getChildren().addAll(judul, daftar, new HBox(10, btnLanjut, btnKembali));
    }
}
