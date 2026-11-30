package bioskop.gui;

import bioskop.exception.KursiSudahDipesanException;
import bioskop.model.Jadwal;
import bioskop.model.Reservasi;
import bioskop.model.Kursi;
import bioskop.model.Studio;
import bioskop.util.Format;
import bioskop.service.PemesananService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Halaman 3: denah kursi. Hijau = tersedia, merah = terpesan, kuning = dipilih. */
public class KursiView extends VBox {
    private static final int MAKS_KURSI = 6;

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
        setSpacing(13);
        setPadding(new Insets(20));
        setAlignment(Pos.TOP_CENTER);

        Label judul = new Label("Pilih kursi");
        Label detail = new Label(jadwal.getFilm().getJudul()+"  •  "+jadwal.getTanggal()+"  •  "+jadwal.getJam()+" – "+jadwal.getSelesai().toLocalTime()+(jadwal.getSelesai().toLocalDate().equals(jadwal.getTanggal())?"":" (+1 hari)")+"  •  "+jadwal.getStudio().getNama()+"  •  "+jadwal.getFilm().getRating());
        detail.setWrapText(true);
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
        btnKembali.setOnAction(e -> app.tampilJadwal(jadwal.getFilm()));
        HBox tombol = new HBox(10, btnLanjut, btnKembali);
        tombol.setAlignment(Pos.CENTER);

        getChildren().addAll(judul, detail, layar, grid, legenda, lInfo, tombol);
    }

    private Label legendaItem(String styleClass, String teks) {
        Label l = new Label(teks);
        l.getStyleClass().addAll("legenda", styleClass);
        return l;
    }

    private void gambarDenah() {
        grid.getChildren().clear();
        Studio studio = jadwal.getStudio();
        for (int r = 0; r < studio.getBaris(); r++) {
            for (int c = 0; c < studio.getKolom(); c++) {
                Kursi kursi = new Kursi((char) ('A' + r), c + 1);
                String kode = kursi.getKode();

                if (jadwal.isTerpesan(kode) || jadwal.isDitahan(kode)) {
                    kursi.setStatus(Kursi.Status.TERPESAN);
                } else if (dipilih.contains(kode)) {
                    kursi.setStatus(Kursi.Status.DIPILIH);
                }

                Button btn = new Button(kode);
                btn.setMinSize(40, 34);
                btn.setPrefSize(40, 34);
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
                grid.add(btn, c+(c >= studio.getKolom()/2 ? 1 : 0), r);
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
                : "Kursi dipilih ("+dipilih.size()+"/6): " + String.join(", ", dipilih)+"  •  Subtotal "+Format.rupiah(dipilih.size()*jadwal.getHargaTiket()));
        gambarDenah();
    }

    private void lanjut() {
        if (dipilih.isEmpty()) {
            Dialogs.peringatan("Belum Memilih", "Pilih minimal satu kursi.");
            return;
        }
        List<String> daftar = new ArrayList<>(dipilih);
        Reservasi reservasi = null;
        try {
            reservasi = service.tahanKursi(jadwal, daftar);
            app.tampilPembayaran(reservasi);
        } catch (KursiSudahDipesanException ex) {
            Dialogs.error("Kursi Tidak Tersedia", ex.getMessage());
            dipilih.remove(ex.getKodeKursi());
            gambarDenah();
        } catch (RuntimeException ex) {
            if (reservasi != null) service.lepasTahan(reservasi);
            Dialogs.error("Reservasi Gagal", ex.getMessage());
            gambarDenah();
        }
    }
}
