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
        if (hp != null && (hp.contains("\r") || hp.contains("\n") || hp.contains("|")))
            throw new InputTidakValidException("No. HP mengandung karakter terlarang.");
        String bersih = (hp == null) ? "" : hp.trim();
        if (!bersih.matches("08\\d{8,11}")) {
            throw new InputTidakValidException("No. HP harus diawali 08 dan berisi 10-13 digit angka.");
        }
        return bersih;
    }

    public static String validasiKartu(String nomor) throws InputTidakValidException {
        String digit = (nomor == null) ? "" : nomor.replace(" ", "").replace("-", "");
        if (!digit.matches("\\d{16}")) {
            throw new InputTidakValidException("Nomor kartu harus 16 digit angka.");
        }
        return digit;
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
