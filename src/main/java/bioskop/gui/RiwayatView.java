package bioskop.gui;

import bioskop.model.Pemesanan;
import bioskop.service.PemesananService;
import bioskop.util.Format;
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

import java.util.function.Function;

/** Halaman riwayat pemesanan (dibaca dari file saat aplikasi dibuka). */
public class RiwayatView extends VBox {
    public RiwayatView(MainApp app, PemesananService service) {
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Tiket Saya");
        judul.getStyleClass().add("judul-halaman");

        TableView<Pemesanan> tabel = new TableView<>();
        tabel.getColumns().add(kolom("Kode", 80, Pemesanan::getKode));
        tabel.getColumns().add(kolom("Film", 190, Pemesanan::getJudulFilm));
        tabel.getColumns().add(kolom("Jam", 60, Pemesanan::getJam));
        tabel.getColumns().add(kolom("Kursi", 110, p -> String.join(", ", p.getKursi())));
        tabel.getColumns().add(kolom("Tambahan", 190, Pemesanan::getJenisTiket));
        tabel.getColumns().add(kolom("Total", 100, p -> Format.rupiah(p.getTotal())));
        tabel.getColumns().add(kolom("Waktu", 150, Pemesanan::getWaktu));
        tabel.setItems(FXCollections.observableArrayList(service.getRiwayat()));
        VBox.setVgrow(tabel, Priority.ALWAYS);

        Button btnLihat = new Button("Lihat Struk");
        btnLihat.getStyleClass().add("tombol-utama");
        btnLihat.setOnAction(e -> {
            Pemesanan p = tabel.getSelectionModel().getSelectedItem();
            if (p == null) {
                Dialogs.peringatan("Belum Memilih", "Pilih satu pemesanan di tabel.");
                return;
            }
            app.tampilStruk(p, app::tampilRiwayat);
        });
        Button btnKembali = new Button("Kembali");
        btnKembali.setOnAction(e -> app.tampilFilm());

        getChildren().addAll(judul, tabel, new HBox(10, btnLihat, btnKembali));
    }

    private TableColumn<Pemesanan, String> kolom(String judul, double lebar, Function<Pemesanan, String> isi) {
        TableColumn<Pemesanan, String> k = new TableColumn<>(judul);
        k.setCellValueFactory(d -> new SimpleStringProperty(isi.apply(d.getValue())));
        k.setPrefWidth(lebar);
        return k;
    }
}
