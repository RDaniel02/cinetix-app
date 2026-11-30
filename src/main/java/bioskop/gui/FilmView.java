package bioskop.gui;

import bioskop.model.Film;
import bioskop.service.PemesananService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

/** Katalog film lokal dengan pencarian dan filter genre. */
public class FilmView extends VBox {
    private final FlowPane cards = new FlowPane(10,10);
    private final TextField search = new TextField();
    private final ComboBox<String> genre = new ComboBox<>();
    private final Label count = new Label();

    public FilmView(MainApp app, PemesananService service) {
        setSpacing(10); setPadding(new Insets(16));
        Label eyebrow = new Label("CINETIX  /  PEMESANAN TIKET"); eyebrow.getStyleClass().add("eyebrow");
        Label heading = new Label("Cerita besar. Kursi terbaik."); heading.getStyleClass().add("hero-title");
        Label desc = new Label("Pilih film favoritmu, tentukan jadwal, dan pesan kursi dalam satu aplikasi.");
        VBox hero = new VBox(4, eyebrow, heading, desc); hero.getStyleClass().addAll("hero", "hero-compact"); desc.setWrapText(true);
        Label title = new Label("Sedang tayang"); title.getStyleClass().add("judul-halaman");
        search.setPromptText("Cari judul film...");
        genre.getItems().add("Semua genre");
        service.getDaftarFilm().stream().map(Film::getGenre).distinct().sorted().forEach(genre.getItems()::add);
        genre.getSelectionModel().selectFirst();
        HBox filters = new HBox(10, search, genre, count); filters.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(search,Priority.ALWAYS);
        cards.setAlignment(Pos.TOP_LEFT);
        ScrollPane scroll = new ScrollPane(cards); scroll.setFitToWidth(true); scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER); VBox.setVgrow(scroll,Priority.ALWAYS);
        Button history = new Button("Riwayat transaksi"); history.setOnAction(e -> app.tampilRiwayat());
        Button lookup = new Button("Cek pesanan"); lookup.getStyleClass().add("tombol-utama");
        lookup.setOnAction(e -> app.tampilCekPesanan());
        getChildren().addAll(hero,title,filters,scroll,new HBox(10,lookup,history));
        Runnable refresh = () -> {
            cards.getChildren().clear();
            var films = service.cariFilm(search.getText(), "Semua genre".equals(genre.getValue()) ? null : genre.getValue());
            count.setText(films.size()+" film");
            for (Film f:films) cards.getChildren().add(card(app,f));
            if (films.isEmpty()) cards.getChildren().add(new Label("Film tidak ditemukan. Coba kata kunci lain."));
        };
        search.textProperty().addListener((o,a,b)->refresh.run()); genre.setOnAction(e->refresh.run()); refresh.run();
    }
    private VBox card(MainApp app, Film f) {
        String file = switch(f.getJudul()) {
            case "Cinta di Ujung Senja" -> "senja";
            case "Galaksi Terakhir" -> "galaksi";
            case "Misteri Kota Tua" -> "misteri";
            case "Petualangan Nusantara" -> "nusantara";
            default -> "default";
        };
        ImageView image = new ImageView(new Image(getClass().getResourceAsStream("/posters/"+file+".png")));
        image.setFitWidth(132); image.setFitHeight(165); image.setPreserveRatio(true);
        Label title = new Label(f.getJudul()); title.setWrapText(true); title.setMinHeight(40); title.setMaxWidth(Double.MAX_VALUE); title.getStyleClass().add("card-title");
        Label info = new Label(f.getGenre()+"  •  Rating "+f.getRating()+"\n"+f.getDurasi()+" menit"); info.getStyleClass().add("muted"); info.setWrapText(true);
        Button pick = new Button("Pilih jadwal"); pick.getStyleClass().add("tombol-utama"); pick.setMaxWidth(Double.MAX_VALUE); pick.setOnAction(e->app.tampilJadwal(f));
        VBox card = new VBox(6,image,title,info,pick); card.setAlignment(Pos.TOP_CENTER); card.getStyleClass().add("movie-card"); card.setMinWidth(190); card.setPrefWidth(190); card.setMaxWidth(190); return card;
    }
}
