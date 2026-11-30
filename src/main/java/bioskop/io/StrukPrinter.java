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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** [MATERI: STRING + JAVA IO] Menyusun teks struk (StringBuilder, String.format) dan menyimpannya ke file. */
public final class StrukPrinter {
    private static final Path FOLDER = Paths.get("struk");
    private static final String GARIS = "=".repeat(40);
    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private StrukPrinter() { }

    public static String buatTeks(Pemesanan p) {
        int jumlah = Math.max(1, p.getKursi().size());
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
        sb.append(String.format("%-12s: %s%n", "Tgl Tayang", formatTanggal(p.getTanggalTayang())));
        sb.append(String.format("%-12s: %s%n", "Jam Tayang", p.getJam()));
        sb.append(String.format("%-12s: %s%n", "Studio", p.getNamaStudio()));
        sb.append(String.format("%-12s: %s%n", "Kursi", String.join(", ", p.getKursi())));
        sb.append(String.format("%-12s: %s%n", "Tambahan", p.getJenisTiket()));
        sb.append(String.format("%-12s: %d tiket%n", "Jumlah", p.getKursi().size()));
        sb.append(String.format("%-12s: %s%n", "Harga/Tiket", Format.rupiah(p.getTotal() / jumlah)));
        sb.append("-".repeat(40)).append('\n');
        sb.append(String.format("%-12s: %s%n", "Metode Bayar", p.getMetode()));
        sb.append(String.format("%-12s: %s%n", "TOTAL", Format.rupiah(p.getTotal())));
        sb.append(String.format("%-12s: %s%n", "Dibayar", Format.rupiah(p.getDibayar())));
        if ("Tunai".equals(p.getMetode())) {
            sb.append(String.format("%-12s: %s%n", "Kembalian", Format.rupiah(p.getKembalian())));
        } else if ("E-Wallet".equals(p.getMetode())) {
            sb.append(String.format("%-12s: %s%n", "Sisa Saldo", Format.rupiah(p.getKembalian())));
        }
        sb.append(GARIS).append('\n');
        sb.append("Batas usia sesuai rating film diperiksa\n");
        sb.append("di pintu studio. Tiket tidak dapat\n");
        sb.append("dibatalkan atau dikembalikan.\n");
        sb.append(GARIS).append('\n');
        sb.append("   Terima kasih, selamat menonton!\n");
        return sb.toString();
    }

    private static String formatTanggal(String isi) {
        if (isi == null || isi.isEmpty()) {
            return "-";
        }
        try {
            return LocalDate.parse(isi).format(FORMAT_TANGGAL);
        } catch (DateTimeParseException e) {
            return isi;
        }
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
