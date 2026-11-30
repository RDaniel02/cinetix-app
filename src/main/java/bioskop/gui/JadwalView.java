package bioskop.gui;

import bioskop.model.Film;
import bioskop.model.Jadwal;
import bioskop.service.PemesananService;
import bioskop.util.Format;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Pilih tanggal, studio dan slot tayang yang masih tersedia. */
public class JadwalView extends VBox {
    public JadwalView(MainApp app, PemesananService service, Film film) {
        setSpacing(16); setPadding(new Insets(24));
        Label step = new Label("01  FILM   /   02  JADWAL   /   03  KURSI   /   04  BAYAR"); step.getStyleClass().add("eyebrow");
        Label title = new Label(film.getJudul()); title.getStyleClass().add("judul-halaman"); title.setWrapText(true);
        Label desc = new Label("Katalog: "+film.getGenre()+"  •  "+film.getDurasi()+" menit  •  "+"Rating "+film.getRating()); desc.setWrapText(true);
        ToggleGroup dates = new ToggleGroup(); FlowPane datesRow = new FlowPane(8,8);
        VBox slots = new VBox(12); ScrollPane scroll = new ScrollPane(slots); scroll.setFitToWidth(true); VBox.setVgrow(scroll,Priority.ALWAYS);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEE, dd MMM",new Locale("id","ID"));
        for (LocalDate date : service.getTanggalTayang()) {
            ToggleButton b = new ToggleButton(date.format(fmt)); b.setToggleGroup(dates); b.setUserData(date); datesRow.getChildren().add(b);
        }
        Runnable refresh = () -> {
            slots.getChildren().clear();
            if (dates.getSelectedToggle()==null) return;
            LocalDate date = (LocalDate) dates.getSelectedToggle().getUserData();
            java.util.List<Jadwal> schedules;
            try { schedules = service.getJadwal(film,date); }
            catch (RuntimeException e) {
                Label error = new Label("Jadwal tidak dapat dimuat. " + e.getMessage()); error.setWrapText(true);
                slots.getChildren().add(error); return;
            }
            for(var room: bioskop.service.JadwalPlanner.rooms()) {
                var list = schedules.stream().filter(s->s.getStudio().getId().equals(room.getId())).toList();
                VBox panel = new VBox(10); panel.getStyleClass().add("panel");
                Label name = new Label(room.getNama()+"  /  "+room.getId()); name.getStyleClass().add("card-title"); panel.getChildren().add(name);
                FlowPane times = new FlowPane(10,10);
                for(Jadwal s:list) {
                    int left=s.getJumlahTersedia();
                    String end = s.getSelesai().toLocalTime()+(s.getSelesai().toLocalDate().equals(date)?"":" (+1 hari)");
                    Button b=new Button(s.getJam()+" – "+end+"  •  "+Format.rupiah(s.getHargaTiket())+"\n"+s.getFilm().getRating()+"  •  "+s.getFilm().getDurasi()+" menit  •  "+left+" kursi tersedia"+(s.getFilm().getJudul().equals(film.getJudul())?"":"\n"+s.getFilm().getJudul())); b.setDisable(left==0); b.setOnAction(e->app.tampilKursi(s)); times.getChildren().add(b);
                }
                if (list.isEmpty()) times.getChildren().add(new Label("Tidak ada jadwal tersisa."));
                panel.getChildren().add(times); slots.getChildren().add(panel);
            }
        };
        dates.selectedToggleProperty().addListener((o,a,b)->{if(b==null && a!=null) dates.selectToggle(a); else refresh.run();});
        dates.selectToggle(dates.getToggles().get(0));
        Button back = new Button("Kembali ke film"); back.setOnAction(e->app.tampilFilm());
        getChildren().addAll(step,title,desc,new Label("Tanggal tayang"),datesRow,scroll,back);
    }
}
