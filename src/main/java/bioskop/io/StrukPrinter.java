package bioskop.io;

import bioskop.model.Pemesanan;
import bioskop.util.Format;
import bioskop.util.Konstanta;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** [MATERI: STRING + JAVA IO] Menyusun teks struk (StringBuilder, String.format) dan menyimpannya ke file. */
public final class StrukPrinter {
    private static final Path FOLDER = Paths.get("struk");
    private static final String GARIS = "=".repeat(40);

    private StrukPrinter() { }

    public static String buatTeks(Pemesanan p) {
        StringBuilder sb = new StringBuilder();
        sb.append(GARIS).append('\n');
        sb.append(tengah(Konstanta.NAMA_BIOSKOP)).append('\n');
        sb.append(tengah("STRUK PEMESANAN TIKET")).append('\n');
        sb.append(GARIS).append('\n');
        sb.append(String.format("%-12s: %s%n", "Kode Booking", p.getKode()));
        sb.append(String.format("%-12s: %s%n", "Waktu", p.getWaktu()));
        sb.append(String.format("%-12s: %s (%s)%n", "Pelanggan", p.getNamaPelanggan(), p.getNoHp()));
        sb.append("-".repeat(40)).append('\n');
        sb.append(String.format("%-12s: %s%n", "Film", p.getJudulFilm()));
        sb.append(String.format("%-12s: %s%n", "Jam Tayang", p.getJam()));
        sb.append(String.format("%-12s: %s%n", "Studio", p.getNamaStudio()));
        sb.append(String.format("%-12s: %s%n", "Kursi", String.join(", ", p.getKursi())));
        sb.append(String.format("%-12s: %s%n", "Tambahan", p.getJenisTiket()));
        sb.append(String.format("%-12s: %d tiket%n", "Jumlah", p.getKursi().size()));
        sb.append("-".repeat(40)).append('\n');
        sb.append(String.format("%-12s: %s%n", "Metode Bayar", p.getMetode()));
        sb.append(String.format("%-12s: %s%n", "TOTAL", Format.rupiah(p.getTotal())));
        sb.append(GARIS).append('\n');
        sb.append("   Terima kasih, selamat menonton!\n");
        return sb.toString();
    }

    /** Menempatkan teks di tengah lebar struk (40 karakter). */
    private static String tengah(String teks) {
        int spasi = Math.max(0, (GARIS.length() - teks.length()) / 2);
        return " ".repeat(spasi) + teks;
    }

    /** Menyimpan struk ke folder struk/ dan mengembalikan lokasi file. */
    public static Path simpan(Pemesanan p) throws IOException {
        Files.createDirectories(FOLDER);
        Path file = FOLDER.resolve("struk_" + p.getKode() + ".txt");
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.print(buatTeks(p));
        }
        return file;
    }
}
