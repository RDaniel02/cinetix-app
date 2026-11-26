package bioskop;

import bioskop.gui.MainApp;
import javafx.application.Application;

/** Titik masuk program. Dipisah dari MainApp agar mudah dijalankan dari IDE maupun Maven. */
public class Main {
    public static void main(String[] args) {
        Application.launch(MainApp.class, args);
    }
}
