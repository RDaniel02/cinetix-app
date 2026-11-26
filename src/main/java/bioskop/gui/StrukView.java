package bioskop.gui;

import bioskop.io.StrukPrinter;
import bioskop.model.Pemesanan;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.file.Path;

/** Halaman 5: struk pemesanan. */
public class StrukView extends VBox {
    public StrukView(Pemesanan pemesanan, Runnable aksiKembali) {
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Struk Pemesanan");
        judul.getStyleClass().add("judul-halaman");

        TextArea area = new TextArea(StrukPrinter.buatTeks(pemesanan));
        area.setEditable(false);
        area.setStyle("-fx-font-family: 'monospaced'; -fx-font-size: 14px;");
        VBox.setVgrow(area, Priority.ALWAYS);

        Button btnSimpan = new Button("Simpan Struk");
        btnSimpan.getStyleClass().add("tombol-utama");
        btnSimpan.setOnAction(e -> {
            try {
                Path file = StrukPrinter.simpan(pemesanan);
                Dialogs.info("Struk Tersimpan", "Disimpan di: " + file.toAbsolutePath());
            } catch (IOException ex) {
                Dialogs.error("Gagal Menyimpan", ex.getMessage());
            }
        });
        Button btnKembali = new Button("Kembali");
        btnKembali.setOnAction(e -> aksiKembali.run());

        getChildren().addAll(judul, area, new HBox(10, btnSimpan, btnKembali));
    }
}
