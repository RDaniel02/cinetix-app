package bioskop.io;

import bioskop.model.Film;
import bioskop.model.Pemesanan;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * [MATERI: JAVA IO] Membaca dan menulis data ke file teks (format mirip CSV)
 * memakai BufferedReader / BufferedWriter dan try-with-resources.
 */
public final class FileManager {
    private static final Path FOLDER = Paths.get("data");
    private static final Path FILE_FILM = FOLDER.resolve("film.txt");
    private static final Path FILE_PEMESANAN = FOLDER.resolve("pemesanan.txt");

    private FileManager() { }

    public static void simpanFilm(Collection<Film> daftar) throws IOException {
        Files.createDirectories(FOLDER);
        try (BufferedWriter out = Files.newBufferedWriter(FILE_FILM, StandardCharsets.UTF_8)) {
            for (Film film : daftar) {
                out.write(film.toCsv());
                out.newLine();
            }
        }
    }

    public static List<Film> bacaFilm() throws IOException {
        List<Film> hasil = new ArrayList<>();
        if (!Files.exists(FILE_FILM)) {
            return hasil;
        }
        try (BufferedReader in = Files.newBufferedReader(FILE_FILM, StandardCharsets.UTF_8)) {
            String baris;
            while ((baris = in.readLine()) != null) {
                if (baris.trim().isEmpty()) {
                    continue;
                }
                try {
                    hasil.add(Film.fromCsv(baris));
                } catch (RuntimeException e) {
                    System.err.println("Baris film rusak dilewati: " + baris);
                }
            }
        }
        return hasil;
    }

    public static void simpanPemesanan(Collection<Pemesanan> daftar) throws IOException {
        Files.createDirectories(FOLDER);
        try (BufferedWriter out = Files.newBufferedWriter(FILE_PEMESANAN, StandardCharsets.UTF_8)) {
            for (Pemesanan p : daftar) {
                out.write(p.toCsv());
                out.newLine();
            }
        }
    }

    public static List<Pemesanan> bacaPemesanan() throws IOException {
        List<Pemesanan> hasil = new ArrayList<>();
        if (!Files.exists(FILE_PEMESANAN)) {
            return hasil;
        }
        try (BufferedReader in = Files.newBufferedReader(FILE_PEMESANAN, StandardCharsets.UTF_8)) {
            String baris;
            while ((baris = in.readLine()) != null) {
                if (baris.trim().isEmpty()) {
                    continue;
                }
                try {
                    hasil.add(Pemesanan.fromCsv(baris));
                } catch (RuntimeException e) {
                    System.err.println("Baris pemesanan rusak dilewati: " + baris);
                }
            }
        }
        return hasil;
    }
}
