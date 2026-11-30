package bioskop.io;

import bioskop.model.Dompet;
import bioskop.model.Film;
import bioskop.model.Pemesanan;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * [MATERI: JAVA IO] Membaca dan menulis data ke file teks (format mirip CSV)
 * memakai BufferedReader / BufferedWriter dan try-with-resources.
 * Penulisan dilakukan ke file sementara dulu lalu dipindahkan, supaya file lama tidak rusak
 * kalau penulisan berhenti di tengah jalan.
 */
public final class FileManager {
    private static final Path FOLDER = Paths.get("data");
    private static final Path FILE_FILM = FOLDER.resolve("film.txt");
    private static final Path FILE_PEMESANAN = FOLDER.resolve("pemesanan.txt");
    private static final Path FILE_DOMPET = FOLDER.resolve("dompet.txt");

    private FileManager() { }

    private static void tulis(Path file, List<String> baris) throws IOException {
        Files.createDirectories(FOLDER);
        Path sementara = file.resolveSibling(file.getFileName() + ".tmp");
        try (BufferedWriter out = Files.newBufferedWriter(sementara, StandardCharsets.UTF_8)) {
            for (String b : baris) {
                out.write(b);
                out.newLine();
            }
        }
        try {
            Files.move(sementara, file, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(sementara, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static List<String> bacaBaris(Path file) throws IOException {
        List<String> hasil = new ArrayList<>();
        if (!Files.exists(file)) {
            return hasil;
        }
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String baris;
            while ((baris = in.readLine()) != null) {
                if (!baris.trim().isEmpty()) {
                    hasil.add(baris);
                }
            }
        }
        return hasil;
    }

    public static void simpanFilm(Collection<Film> daftar) throws IOException {
        List<String> baris = new ArrayList<>();
        for (Film film : daftar) {
            baris.add(film.toCsv());
        }
        tulis(FILE_FILM, baris);
    }

    public static List<Film> bacaFilm() throws IOException {
        List<Film> hasil = new ArrayList<>();
        for (String baris : bacaBaris(FILE_FILM)) {
            try {
                hasil.add(Film.fromCsv(baris));
            } catch (RuntimeException e) {
                System.err.println("Baris film rusak dilewati: " + baris);
            }
        }
        return hasil;
    }

    public static void simpanPemesanan(Collection<Pemesanan> daftar) throws IOException {
        List<String> baris = new ArrayList<>();
        for (Pemesanan p : daftar) {
            baris.add(p.toCsv());
        }
        tulis(FILE_PEMESANAN, baris);
    }

    public static List<Pemesanan> bacaPemesanan() throws IOException {
        List<Pemesanan> hasil = new ArrayList<>();
        for (String baris : bacaBaris(FILE_PEMESANAN)) {
            try {
                hasil.add(Pemesanan.fromCsv(baris));
            } catch (RuntimeException e) {
                System.err.println("Baris pemesanan rusak dilewati: " + baris);
            }
        }
        return hasil;
    }

    public static void simpanDompet(Collection<Dompet> daftar) throws IOException {
        List<String> baris = new ArrayList<>();
        for (Dompet d : daftar) {
            baris.add(d.toCsv());
        }
        tulis(FILE_DOMPET, baris);
    }

    public static List<Dompet> bacaDompet() throws IOException {
        List<Dompet> hasil = new ArrayList<>();
        for (String baris : bacaBaris(FILE_DOMPET)) {
            try {
                hasil.add(Dompet.fromCsv(baris));
            } catch (RuntimeException e) {
                System.err.println("Baris dompet rusak dilewati: " + baris);
            }
        }
        return hasil;
    }
}
