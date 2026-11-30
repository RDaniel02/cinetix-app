package bioskop.gui;

import bioskop.model.Film;
import bioskop.model.Jadwal;
import bioskop.service.PemesananService;
import bioskop.util.Format;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Halaman 2: memilih tanggal lalu jam tayang. Tayangan yang sudah mulai atau penuh tidak bisa dipilih. */
public class JadwalView extends VBox {
    private static final DateTimeFormatter FORMAT_HARI =
            DateTimeFormatter.ofPattern("EEE d MMM", Locale.forLanguageTag("id-ID"));

    private final MainApp app;
    private final PemesananService service;
    private final Film film;
    private final ListView<Jadwal> daftar = new ListView<>();
    private final ToggleGroup grupTanggal = new ToggleGroup();

    public JadwalView(MainApp app, PemesananService service, Film film, LocalDate tanggalAwal) {
        this.app = app;
        this.service = service;
        this.film = film;
        setSpacing(12);
        setPadding(new Insets(20));

        Label judul = new Label("Pilih Jadwal: " + film.getJudul());
        judul.getStyleClass().add("judul-halaman");
        Label info = new Label("Rating " + film.getRating() + "  |  " + film.getDurasi() + " menit");

        List<LocalDate> tanggal = service.getTanggalTayang();
        LocalDate awal = (tanggalAwal != null && tanggal.contains(tanggalAwal)) ? tanggalAwal : tanggal.get(0);

        HBox barisTanggal = new HBox(8);
        for (LocalDate t : tanggal) {
            ToggleButton tombol = new ToggleButton(FORMAT_HARI.format(t));
            tombol.setToggleGroup(grupTanggal);
            tombol.setUserData(t);
            if (t.equals(awal)) {
                tombol.setSelected(true);
            }
            barisTanggal.getChildren().add(tombol);
        }
        // Tanggal yang sedang dipilih tidak boleh "dilepas" tanpa memilih tanggal lain.
        grupTanggal.selectedToggleProperty().addListener((nilai, lama, baru) -> {
            if (baru == null) {
                if (lama != null) {
                    lama.setSelected(true);
                }
                return;
            }
            isiDaftar((LocalDate) baru.getUserData());
        });

        daftar.setCellFactory(lv -> new ListCell<Jadwal>() {
            @Override
            protected void updateItem(Jadwal j, boolean kosong) {
                super.updateItem(j, kosong);
                if (kosong || j == null) {
                    setText(null);
                    setDisable(false);
                    return;
                }
                boolean bisaDibeli = service.isBisaDibeli(j);
                int sisa = service.getSisaKursi(j);
                String status = !bisaDibeli ? "Sudah tayang" : (sisa == 0 ? "Habis" : "sisa " + sisa + " kursi");
                setText(j.getJam() + "   |   " + j.getStudio().getNama() + "   |   "
                        + Format.rupiah(j.getHargaTiket()) + "   |   " + status);
                setDisable(!bisaDibeli || sisa == 0);
            }
        });
        VBox.setVgrow(daftar, Priority.ALWAYS);
        isiDaftar(awal);

        Button btnLanjut = new Button("Lanjut");
        btnLanjut.getStyleClass().add("tombol-utama");
        btnLanjut.setOnAction(e -> lanjut());

        Button btnKembali = new Button("Kembali");
        btnKembali.setOnAction(e -> app.tampilFilm());

        getChildren().addAll(judul, info, barisTanggal, daftar, new HBox(10, btnLanjut, btnKembali));
    }

    private void isiDaftar(LocalDate tanggal) {
        daftar.setItems(FXCollections.observableArrayList(service.getJadwal(film, tanggal)));
    }

    private void lanjut() {
        Jadwal dipilih = daftar.getSelectionModel().getSelectedItem();
        if (dipilih == null) {
            Dialogs.peringatan("Belum Memilih", "Pilih salah satu jam tayang.");
            return;
        }
        if (!service.isBisaDibeli(dipilih)) {
            Dialogs.peringatan("Sudah Tayang", "Film ini sudah mulai tayang. Pilih jam tayang lain.");
            isiDaftar(dipilih.getTanggal());
            return;
        }
        if (service.getSisaKursi(dipilih) == 0) {
            Dialogs.peringatan("Kursi Habis", "Semua kursi pada tayangan ini sudah terpesan atau sedang ditahan.");
            isiDaftar(dipilih.getTanggal());
            return;
        }
        app.tampilKursi(dipilih);
    }
}
