package bioskop.gui;
import bioskop.model.Pemesanan;
import bioskop.service.PemesananService;
import bioskop.util.Format;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.Locale;
import java.util.function.Function;

public class RiwayatView extends VBox {
    public RiwayatView(MainApp app, PemesananService service) {
        setSpacing(14); setPadding(new Insets(24));
        Label title = new Label("Riwayat transaksi"); title.getStyleClass().add("judul-halaman");
        Label desc = new Label("Seluruh transaksi lokal, termasuk arsip V1/V2. Riwayat ini tidak dibatasi autentikasi."); desc.setWrapText(true);
        TextField search = new TextField(); search.setPromptText("Cari kode booking atau judul film...");
        TableView<Pemesanan> table = new TableView<>();
        table.getColumns().add(kolom("Kode",85,Pemesanan::getKode));
        table.getColumns().add(kolom("Film",185,Pemesanan::getJudulFilm));
        table.getColumns().add(kolom("Tanggal",165,Pemesanan::getTanggalLabel));
        table.getColumns().add(kolom("Jam",65,Pemesanan::getJam));
        table.getColumns().add(kolom("Studio",130,Pemesanan::getNamaStudio));
        table.getColumns().add(kolom("Kursi",100,p->String.join(", ",p.getKursi())));
        table.getColumns().add(kolom("Total",110,p->Format.rupiah(p.getTotal())));
        table.setPlaceholder(new Label("Tidak ada transaksi."));
        Runnable refresh=()->{String q=search.getText().strip().toLowerCase(Locale.ROOT); table.setItems(FXCollections.observableArrayList(service.getRiwayat().stream().filter(p->p.getKode().toLowerCase(Locale.ROOT).contains(q)||p.getJudulFilm().toLowerCase(Locale.ROOT).contains(q)).toList()));};
        search.textProperty().addListener((o,a,b)->refresh.run()); refresh.run(); VBox.setVgrow(table,Priority.ALWAYS);
        Button view=new Button("Lihat e-ticket"); view.getStyleClass().add("tombol-utama"); view.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull()); view.setOnAction(e->app.tampilStruk(table.getSelectionModel().getSelectedItem(),app::tampilRiwayat));
        Button back=new Button("Kembali"); back.setOnAction(e->app.tampilFilm()); getChildren().addAll(title,desc,search,table,new HBox(10,view,back));
    }
    private TableColumn<Pemesanan,String> kolom(String title,double width,Function<Pemesanan,String> get) {TableColumn<Pemesanan,String> c=new TableColumn<>(title);c.setCellValueFactory(x->new SimpleStringProperty(get.apply(x.getValue())));c.setPrefWidth(width);return c;}
}
