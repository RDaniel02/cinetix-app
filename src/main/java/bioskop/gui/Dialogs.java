package bioskop.gui;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;

/** Helper kecil untuk menampilkan kotak pesan. */
public final class Dialogs {
    private Dialogs() { }

    private static void tampil(AlertType tipe, String judul, String pesan) {
        Alert alert = new Alert(tipe);
        alert.setTitle(judul);
        alert.setHeaderText(judul);
        alert.setContentText(pesan);
        alert.showAndWait();
    }

    public static void info(String judul, String pesan) {
        tampil(AlertType.INFORMATION, judul, pesan);
    }

    public static void peringatan(String judul, String pesan) {
        tampil(AlertType.WARNING, judul, pesan);
    }

    public static void error(String judul, String pesan) {
        tampil(AlertType.ERROR, judul, pesan);
    }

    /** Kotak pertanyaan Ya/Tidak. Mengembalikan true kalau pengguna memilih Ya. */
    public static boolean konfirmasi(String judul, String pesan) {
        Alert alert = new Alert(AlertType.CONFIRMATION, pesan, ButtonType.YES, ButtonType.NO);
        alert.setTitle(judul);
        alert.setHeaderText(judul);
        return alert.showAndWait().filter(tombol -> tombol == ButtonType.YES).isPresent();
    }
}
