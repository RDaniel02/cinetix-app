package bioskop.gui;

import bioskop.io.StrukPrinter;
import bioskop.model.Pemesanan;
import bioskop.util.AppPaths;
import bioskop.util.Format;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.io.IOException;

/** E-ticket menggunakan snapshot transaksi, termasuk transaksi arsip. */
public class StrukView extends VBox {
    public StrukView(Pemesanan p, java.util.Optional<java.time.LocalDateTime> selesai, boolean lookup, Runnable kembali) {
        setSpacing(14); setPadding(new Insets(20));
        Label title = new Label("E-ticket"); title.getStyleClass().add("judul-halaman");
        Label confirmed = new Label("TRANSAKSI TERSIMPAN  /  PEMBAYARAN SIMULASI");
        confirmed.getStyleClass().add("eyebrow"); confirmed.setWrapText(true);
        Label film = new Label(p.getJudulFilm()); film.getStyleClass().add("judul-halaman"); film.setWrapText(true);
        Label seats = new Label(String.join(", ", p.getKursi())); seats.getStyleClass().add("ticket-seats"); seats.setWrapText(true);
        VBox details = new VBox(8, confirmed, film, new Separator(),
                field("TANGGAL & JAM", p.getTanggalLabel()+"  •  "+p.getJam()),
                field("SELESAI", selesai.map(t -> t.toLocalDate()+"  •  "+t.toLocalTime()).orElse("Tidak tersedia (arsip)")),
                field("STUDIO", p.getNamaStudio()), new Label("Kursi"), seats,
                field("PAKET", p.getJenisTiket()),
                field("PELANGGAN", p.getNamaPelanggan()+"  •  "+(lookup ? "****"+p.getNoHp().substring(Math.max(0,p.getNoHp().length()-4)) : p.getNoHp())));
        details.setMinWidth(0); HBox.setHgrow(details, Priority.ALWAYS);

        Label code = new Label(p.getKode()); code.getStyleClass().add("booking-code");
        Label total = new Label(Format.rupiah(p.getTotal())); total.getStyleClass().add("total"); total.setWrapText(true);
        VBox payment = new VBox(10, field("KODE BOOKING", ""), code, new Separator(),
                field("METODE", p.getMetode()), field("WAKTU TRANSAKSI", p.getWaktu()),
                new Label("Total pembayaran"), total);
        if (p.getDiterima()!=null) {
            payment.getChildren().addAll(field("DITERIMA", Format.rupiah(p.getDiterima())),
                    field("KEMBALIAN", Format.rupiah(p.getKembalian())));
        }
        payment.getStyleClass().add("ticket-payment"); payment.setPrefWidth(265); payment.setMinWidth(235);
        HBox ticket = new HBox(18, details, payment); ticket.getStyleClass().add("ticket-panel");
        ticket.setMaxWidth(860); ticket.setAlignment(Pos.TOP_LEFT);
        Label note = new Label("Terima kasih, selamat menonton!  •  Bukti pemesanan simulasi");
        note.getStyleClass().add("muted"); note.setWrapText(true);
        Button save = new Button("Simpan struk TXT"); save.getStyleClass().add("tombol-utama");
        save.setOnAction(e -> {
            try { Dialogs.info("Struk tersimpan", StrukPrinter.simpan(p, AppPaths.home().resolve("struk")).toAbsolutePath().toString()); }
            catch (IOException ex) { Dialogs.error("Gagal menyimpan", ex.getMessage()); }
        });
        Button back = new Button("Kembali"); back.setOnAction(e -> kembali.run());
        HBox actions = new HBox(10, save, back); actions.setAlignment(Pos.CENTER);
        VBox content = new VBox(12, ticket, note, actions); content.setAlignment(Pos.TOP_CENTER); content.setPadding(new Insets(4));
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true); VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().addAll(title, scroll);
    }

    private VBox field(String caption, String value) {
        Label name = new Label(caption); name.getStyleClass().add("muted");
        VBox field = new VBox(2, name);
        if (!value.isEmpty()) { Label text = new Label(value); text.setWrapText(true); field.getChildren().add(text); }
        return field;
    }
}
