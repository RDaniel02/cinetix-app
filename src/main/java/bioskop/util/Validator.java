package bioskop.util;

import bioskop.exception.InputTidakValidException;

/**
 * [MATERI: STRING] Validasi input memakai method String
 * (trim, replace, matches, isEmpty, length) dan regular expression.
 */
public final class Validator {
    private Validator() { }

    /** Membersihkan teks: trim, spasi ganda jadi satu, karakter '|' diganti agar aman untuk file. */
    public static String bersihkan(String teks) {
        if (teks == null) {
            return "";
        }
        return teks.trim().replace("|", "-").replaceAll("\\s+", " ");
    }

    public static String validasiTeks(String teks, String namaField) throws InputTidakValidException {
        if (teks != null && (teks.contains("|") || teks.contains("\r") || teks.contains("\n")))
            throw new InputTidakValidException(namaField + " mengandung karakter terlarang.");
        String bersih = bersihkan(teks);
        if (bersih.isEmpty()) {
            throw new InputTidakValidException(namaField + " tidak boleh kosong.");
        }
        return bersih;
    }

    public static String validasiNama(String nama) throws InputTidakValidException {
        String bersih = validasiTeks(nama, "Nama");
        if (!bersih.matches("[A-Za-z .']{3,40}") || !bersih.matches(".*[A-Za-z].*")) {
            throw new InputTidakValidException("Nama harus 3-40 karakter dan hanya berisi huruf.");
        }
        return bersih;
    }

    public static String validasiHp(String hp) throws InputTidakValidException {
        if (hp == null || !hp.matches("[+0-9 -]+")) throw new InputTidakValidException("Format nomor HP tidak valid.");
        String bersih = hp.replace(" ", "").replace("-", "");
        if (bersih.startsWith("+62")) bersih = "0" + bersih.substring(3);
        else if (bersih.startsWith("62")) bersih = "0" + bersih.substring(2);
        if (!bersih.matches("08\\d{8,11}")) {
            throw new InputTidakValidException("No. HP harus diawali 08 dan berisi 10-13 digit angka.");
        }
        return bersih;
    }

    public static String validasiKartu(String nomor) throws InputTidakValidException {
        String digit = (nomor == null) ? "" : nomor.replace(" ", "").replace("-", "");
        if (!digit.matches("[0-9]{16}")) {
            throw new InputTidakValidException("Nomor kartu harus 16 digit angka.");
        }
        if (!luhnValid(digit)) throw new InputTidakValidException("Checksum kartu simulasi tidak valid.");
        return digit;
    }

    public static boolean luhnValid(String digit) {
        if (digit == null || !digit.matches("[0-9]{16}") || digit.matches("([0-9])\\1{15}")) return false;
        int total = 0;
        for (int i = digit.length()-1; i >= 0; i--) {
            int n = digit.charAt(i)-'0';
            if ((digit.length()-1-i)%2 == 1) { n *= 2; if (n > 9) n -= 9; }
            total += n;
        }
        return total % 10 == 0;
    }

    /** Validasi metadata rating dan nilai minimum untuk informasi pada layar. */
    public static int usiaMinimum(String rating) {
        if (rating == null) throw new IllegalArgumentException("Rating film wajib diisi.");
        return switch (rating) {
            case "SU" -> 0;
            case "13+" -> 13;
            case "17+" -> 17;
            case "21+" -> 21;
            default -> throw new IllegalArgumentException("Rating film harus SU, 13+, 17+, atau 21+.");
        };
    }

    public static String validasiKodeBooking(String kode) throws InputTidakValidException {
        String bersih = kode == null ? "" : kode.strip().toUpperCase(java.util.Locale.ROOT);
        if (bersih.matches("BK[0-9]{4,10}")) {
            try {
                int nomor = Integer.parseInt(bersih.substring(2));
                if (nomor > 0 && bersih.equals(String.format(java.util.Locale.ROOT,"BK%04d",nomor))) return bersih;
            } catch (NumberFormatException ignored) { }
        }
        throw new InputTidakValidException("Format kode booking tidak valid (contoh BK0001).");
    }

    public static double parseNominal(String teks) throws InputTidakValidException {
        String angka = teks == null ? "" : teks.trim();
        if (!angka.matches("[0-9]+|[1-9][0-9]{0,2}(\\.[0-9]{3})+"))
            throw new InputTidakValidException("Format nominal tidak valid.");
        try {
            long nilai = Long.parseLong(angka.replace(".", ""));
            cekNominal(nilai);
            return nilai;
        } catch (IllegalArgumentException e) {
            throw new InputTidakValidException("Nominal harus 1 sampai 1.000.000.000 rupiah.");
        }
    }

    public static void cekNominal(double nilai) {
        if (!Double.isFinite(nilai) || nilai <= 0 || nilai > 1_000_000_000 || nilai != Math.rint(nilai))
            throw new IllegalArgumentException("Nominal harus berupa rupiah bulat positif, maksimal 1 miliar.");
    }
}
