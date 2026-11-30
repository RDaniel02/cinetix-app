package bioskop.gui;

import bioskop.exception.InputTidakValidException;
import bioskop.model.Pemesanan;
import bioskop.service.PemesananService;
import bioskop.util.Validator;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.Optional;

/**
 * Halaman Cek Pesanan. Tanpa login, pesanan dicari dengan kode booking dan nomor HP yang dipakai
 * saat memesan, jadi pembeli tidak bisa melihat data pembeli lain.
 */
public class CekPesananView extends VBox {
    private final TextField fKode = new TextField();
    private final TextField fHp = new TextField();

    public CekPesananView(MainApp app, PemesananService service) {
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Cek Pesanan");
        judul.getStyleClass().add("judul-halaman");
        Label petunjuk = new Label("Masukkan kode booking dan nomor HP yang dipakai saat memesan.");

        fKode.setPromptText("Contoh: BK0001");
        fHp.setPromptText("08xxxxxxxxxx");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        form.addRow(0, new Label("Kode booking"), fKode);
        form.addRow(1, new Label("No. HP"), fHp);

        Button btnCari = new Button("Cari Pesanan");
        btnCari.getStyleClass().add("tombol-utama");
        btnCari.setOnAction(e -> {
            try {
                String kode = Validator.validasiTeks(fKode.getText(), "Kode booking");
                String hp = Validator.validasiHp(fHp.getText());
                Optional<Pemesanan> hasil = service.cariPesanan(kode, hp);
                if (hasil.isPresent()) {
                    app.tampilStruk(hasil.get(), app::tampilCekPesanan);
                } else {
                    // Sengaja tidak menyebut bagian mana yang salah, supaya kode orang lain tidak bisa ditebak.
                    Dialogs.peringatan("Tidak Ditemukan",
                            "Pesanan tidak ditemukan. Periksa kode booking dan nomor HP.");
                }
            } catch (InputTidakValidException ex) {
                Dialogs.peringatan("Input Tidak Valid", ex.getMessage());
            }
        });

        Button btnKembali = new Button("Kembali");
        btnKembali.setOnAction(e -> app.tampilFilm());

        getChildren().addAll(judul, petunjuk, form, new HBox(10, btnCari, btnKembali));
    }
}
