package bioskop.util;

import bioskop.exception.InputTidakValidException;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/**
 * [MATERI: STRING] Validasi input memakai method String
 * (trim, replace, matches, isEmpty, length) dan regular expression.
 */
public final class Validator {
    private static final DateTimeFormatter FORMAT_LAHIR =
            DateTimeFormatter.ofPattern("d-M-uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Validator() { }

    /** Membersihkan teks: trim, spasi ganda jadi satu, karakter '|' diganti agar aman untuk file. */
    public static String bersihkan(String teks) {
        if (teks == null) {
            return "";
        }
        return teks.trim().replace("|", "-").replaceAll("\\s+", " ");
    }

    public static String validasiTeks(String teks, String namaField) throws InputTidakValidException {
        String bersih = bersihkan(teks);
        if (bersih.isEmpty()) {
            throw new InputTidakValidException(namaField + " tidak boleh kosong.");
        }
        return bersih;
    }

    /** Nama: huruf (termasuk huruf beraksen), spasi, titik, koma, apostrof, dan tanda hubung. */
    public static String validasiNama(String nama) throws InputTidakValidException {
        String bersih = validasiTeks(nama, "Nama");
        if (!bersih.matches("\\p{L}[\\p{L} .,'\\-]{2,39}")) {
            throw new InputTidakValidException(
                    "Nama harus 3-40 karakter, diawali huruf, dan tidak boleh berisi angka.");
        }
        return bersih;
    }

    /**
     * No. HP: boleh memakai spasi, tanda strip, atau awalan +62 / 62. Hasilnya selalu dinormalkan
     * ke format 08xxxxxxxxxx supaya pencocokan di Cek Pesanan konsisten.
     */
    public static String validasiHp(String hp) throws InputTidakValidException {
        String mentah = (hp == null) ? "" : hp.trim();
        String pesan = "No. HP tidak valid. Contoh: 081234567890 atau +6281234567890.";
        if (!mentah.matches("[0-9+\\s\\-]+")) {
            throw new InputTidakValidException(pesan);
        }
        String angka = mentah.replaceAll("[\\s\\-]", "");
        if (angka.startsWith("+62")) {
            angka = "0" + angka.substring(3);
        } else if (angka.startsWith("62")) {
            angka = "0" + angka.substring(2);
        }
        if (!angka.matches("08\\d{8,11}")) {
            throw new InputTidakValidException(pesan);
        }
        return angka;
    }

    /** Nomor kartu: 16 digit, bukan digit yang sama semua, dan lolos pemeriksaan Luhn. */
    public static String validasiKartu(String nomor) throws InputTidakValidException {
        String digit = (nomor == null) ? "" : nomor.replace(" ", "").replace("-", "");
        if (!digit.matches("\\d{16}")) {
            throw new InputTidakValidException("Nomor kartu harus 16 digit angka.");
        }
        if (digit.chars().distinct().count() == 1 || !lulusLuhn(digit)) {
            throw new InputTidakValidException("Nomor kartu tidak valid.");
        }
        return digit;
    }

    private static boolean lulusLuhn(String digit) {
        int jumlah = 0;
        boolean gandakan = false;
        for (int i = digit.length() - 1; i >= 0; i--) {
            int n = digit.charAt(i) - '0';
            if (gandakan) {
                n *= 2;
                if (n > 9) {
                    n -= 9;
                }
            }
            jumlah += n;
            gandakan = !gandakan;
        }
        return jumlah % 10 == 0;
    }

    /** Masa berlaku kartu berformat BB/TT, contoh 08/29. Kartu berlaku sampai akhir bulan itu. */
    public static YearMonth validasiKadaluarsa(String teks, YearMonth sekarang) throws InputTidakValidException {
        String bersih = (teks == null) ? "" : teks.trim();
        if (!bersih.matches("(0[1-9]|1[0-2])\\s*/\\s*\\d{2}")) {
            throw new InputTidakValidException("Masa berlaku harus berformat BB/TT, contoh 08/29.");
        }
        String[] bagian = bersih.split("\\s*/\\s*");
        YearMonth berlaku = YearMonth.of(2000 + Integer.parseInt(bagian[1]), Integer.parseInt(bagian[0]));
        if (berlaku.isBefore(sekarang)) {
            throw new InputTidakValidException("Kartu sudah kedaluwarsa.");
        }
        return berlaku;
    }

    public static String validasiCvv(String cvv) throws InputTidakValidException {
        String bersih = (cvv == null) ? "" : cvv.trim();
        if (!bersih.matches("\\d{3}")) {
            throw new InputTidakValidException("CVV harus 3 digit angka.");
        }
        return bersih;
    }

    /**
     * Nominal rupiah bulat. Titik sebagai pemisah ribuan boleh (100.000), tanda desimal ditolak
     * supaya "1.5" tidak terbaca 15.
     */
    public static double parseNominal(String teks) throws InputTidakValidException {
        String pesan = "Nominal harus berupa rupiah bulat, contoh 100000 atau 100.000.";
        String angka = (teks == null) ? "" : teks.trim().replaceFirst("(?i)^rp\\.?\\s*", "").replace(" ", "");
        if (!angka.matches("\\d{1,3}(\\.\\d{3})+|\\d+")) {
            throw new InputTidakValidException(pesan);
        }
        long nilai;
        try {
            nilai = Long.parseLong(angka.replace(".", ""));
        } catch (NumberFormatException e) {
            throw new InputTidakValidException(pesan);
        }
        if (nilai <= 0) {
            throw new InputTidakValidException("Nominal harus lebih dari 0.");
        }
        return nilai;
    }

    /** Tanggal lahir berformat hh-bb-tttt (atau hh/bb/tttt). Tidak boleh di masa depan. */
    public static LocalDate parseTanggalLahir(String teks, LocalDate hariIni) throws InputTidakValidException {
        String pesan = "Tanggal lahir harus berformat hh-bb-tttt, contoh 17-08-2005.";
        String bersih = (teks == null) ? "" : teks.trim().replace('/', '-');
        LocalDate lahir;
        try {
            lahir = LocalDate.parse(bersih, FORMAT_LAHIR);
        } catch (DateTimeException e) {
            throw new InputTidakValidException(pesan);
        }
        if (lahir.getYear() < 1900 || !lahir.isBefore(hariIni)) {
            throw new InputTidakValidException(pesan);
        }
        return lahir;
    }
}
