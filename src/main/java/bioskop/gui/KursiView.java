package bioskop.gui;

import bioskop.exception.KursiSudahDipesanException;
import bioskop.exception.PemesananGagalException;
import bioskop.model.Jadwal;
import bioskop.model.Kursi;
import bioskop.model.Penahanan;
import bioskop.model.Studio;
import bioskop.service.PemesananService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Halaman 3: denah kursi. Hijau = tersedia, merah = terpesan atau ditahan, kuning = dipilih. */
public class KursiView extends VBox {
    private static final int MAKS_KURSI = 6;
    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final MainApp app;
    private final PemesananService service;
    private final Jadwal jadwal;
    private final Set<String> dipilih = new TreeSet<>(); // TreeSet: otomatis terurut
    private final GridPane grid = new GridPane();
    private final Label lInfo = new Label("Belum ada kursi dipilih");

    public KursiView(MainApp app, PemesananService service, Jadwal jadwal) {
        this.app = app;
        this.service = service;
        this.jadwal = jadwal;
        setSpacing(8);
        setPadding(new Insets(20));
        setAlignment(Pos.TOP_CENTER);

        Label judul = new Label("Pilih Kursi: " + jadwal.getFilm().getJudul() + " ("
                + jadwal.getTanggal().format(FORMAT_TANGGAL) + ", " + jadwal.getJam() + ") - "
                + jadwal.getStudio().getNama());
        judul.getStyleClass().add("judul-halaman");

        Label layar = new Label("LAYAR");
        layar.getStyleClass().add("layar");
        layar.setMaxWidth(Double.MAX_VALUE);
        layar.setAlignment(Pos.CENTER);

        grid.setHgap(5);
        grid.setVgap(5);
        grid.setAlignment(Pos.CENTER);
        gambarDenah();

        HBox legenda = new HBox(16, legendaItem("kursi-tersedia", "Tersedia"),
                legendaItem("kursi-terpesan", "Terpesan"), legendaItem("kursi-dipilih", "Dipilih"));
        legenda.setAlignment(Pos.CENTER);

        Button btnLanjut = new Button("Lanjut");
        btnLanjut.getStyleClass().add("tombol-utama");
        btnLanjut.setOnAction(e -> lanjut());
        Button btnKembali = new Button("Kembali");
        btnKembali.setOnAction(e -> kembaliKeJadwal());
        HBox tombol = new HBox(10, btnLanjut, btnKembali);
        tombol.setAlignment(Pos.CENTER);

        getChildren().addAll(judul, layar, grid, legenda, lInfo, tombol);
    }

    private Label legendaItem(String styleClass, String teks) {
        Label l = new Label(teks);
        l.getStyleClass().addAll("legenda", styleClass);
        return l;
    }

    private void kembaliKeJadwal() {
        app.tampilJadwal(jadwal.getFilm(), jadwal.getTanggal());
    }

    private void gambarDenah() {
        grid.getChildren().clear();
        Studio studio = jadwal.getStudio();
        for (int r = 0; r < studio.getBaris(); r++) {
            for (int c = 0; c < studio.getKolom(); c++) {
                Kursi kursi = new Kursi((char) ('A' + r), c + 1);
                String kode = kursi.getKode();

                if (service.isKursiTerisi(jadwal, kode)) {
                    kursi.setStatus(Kursi.Status.TERPESAN);
                } else if (dipilih.contains(kode)) {
                    kursi.setStatus(Kursi.Status.DIPILIH);
                }

                Button btn = new Button(kode);
                btn.setMinSize(46, 34);
                btn.setPrefSize(46, 34);
                btn.setStyle("-fx-padding: 0;"); // tanpa padding agar label (mis. B1, E8) tidak terpotong jadi "..."
                switch (kursi.getStatus()) {
                    case TERPESAN:
                        btn.getStyleClass().add("kursi-terpesan");
                        btn.setDisable(true);
                        break;
                    case DIPILIH:
                        btn.getStyleClass().add("kursi-dipilih");
                        break;
                    default:
                        btn.getStyleClass().add("kursi-tersedia");
                }
                btn.setOnAction(e -> klikKursi(kode));
                grid.add(btn, c, r);
            }
        }
    }

    private void klikKursi(String kode) {
        if (dipilih.contains(kode)) {
            dipilih.remove(kode);
        } else if (dipilih.size() >= MAKS_KURSI) {
            Dialogs.peringatan("Batas Kursi", "Maksimal " + MAKS_KURSI + " kursi per pemesanan.");
        } else {
            dipilih.add(kode);
        }
        lInfo.setText(dipilih.isEmpty() ? "Belum ada kursi dipilih"
                : "Kursi dipilih: " + String.join(", ", dipilih));
        gambarDenah();
    }

    private void lanjut() {
        if (dipilih.isEmpty()) {
            Dialogs.peringatan("Belum Memilih", "Pilih minimal satu kursi.");
            return;
        }
        List<String> daftar = new ArrayList<>(dipilih);
        if (!PemesananService.kursiBerdampingan(daftar)
                && !Dialogs.konfirmasi("Kursi Tidak Berdampingan",
                "Kursi yang dipilih tidak berdampingan dalam satu baris. Tetap lanjutkan?")) {
            return;
        }
        try {
            Penahanan tahanan = service.tahanKursi(jadwal, daftar);
            app.tampilPembayaran(tahanan);
        } catch (KursiSudahDipesanException ex) {
            Dialogs.error("Kursi Tidak Tersedia", ex.getMessage());
            dipilih.remove(ex.getKodeKursi());
            lInfo.setText(dipilih.isEmpty() ? "Belum ada kursi dipilih"
                    : "Kursi dipilih: " + String.join(", ", dipilih));
            gambarDenah();
        } catch (PemesananGagalException ex) {
            Dialogs.error("Tidak Bisa Memesan", ex.getMessage());
            kembaliKeJadwal();
        }
    }
}
