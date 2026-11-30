package bioskop.gui;

import bioskop.exception.InputTidakValidException;
import bioskop.service.PemesananService;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** Pencarian lokal: kode booking dan nomor HP harus cocok pada transaksi yang sama. */
public class CekPesananView extends VBox {
    public CekPesananView(MainApp app, PemesananService service) {
        setSpacing(14); setPadding(new Insets(24));
        Label heading = new Label("Cek pesanan"); heading.getStyleClass().add("judul-halaman");
        Label info = new Label("Masukkan kode booking dan nomor HP saat memesan tiket."); info.setWrapText(true);
        TextField code = new TextField(); code.setPromptText("BK0001");
        TextField phone = new TextField(); phone.setPromptText("08xxxxxxxxxx");
        Label status = new Label(); status.setWrapText(true);
        Button find = new Button("Cari pesanan"); find.getStyleClass().add("tombol-utama");
        Runnable search = () -> {
            try {
                var result = service.cekPesanan(code.getText(),phone.getText());
                if (result.isPresent()) app.tampilStrukLookup(result.get());
                else status.setText("Pesanan tidak ditemukan atau informasi tidak sesuai.");
            } catch (InputTidakValidException | IllegalStateException e) { status.setText(e.getMessage()); }
        };
        find.setOnAction(e -> search.run()); code.setOnAction(e -> search.run()); phone.setOnAction(e -> search.run());
        code.textProperty().addListener((o,a,b)->status.setText("")); phone.textProperty().addListener((o,a,b)->status.setText(""));
        VBox panel = new VBox(10,info,new Label("Kode booking"),code,new Label("Nomor HP"),phone,find,status);
        panel.setMaxWidth(600); panel.getStyleClass().add("panel");
        Button back = new Button("Kembali ke katalog"); back.setOnAction(e -> app.tampilFilm());
        Label note = new Label("Pencarian lokal untuk simulasi; bukan autentikasi akun."); note.getStyleClass().add("muted"); note.setWrapText(true);
        getChildren().addAll(heading,panel,note,back);
    }
}
