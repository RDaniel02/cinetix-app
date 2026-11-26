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
        String bersih = bersihkan(teks);
        if (bersih.isEmpty()) {
            throw new InputTidakValidException(namaField + " tidak boleh kosong.");
        }
        return bersih;
    }

    public static String validasiNama(String nama) throws InputTidakValidException {
        String bersih = validasiTeks(nama, "Nama");
        if (!bersih.matches("[A-Za-z .']{3,40}")) {
            throw new InputTidakValidException("Nama harus 3-40 karakter dan hanya berisi huruf.");
        }
        return bersih;
    }

    public static String validasiHp(String hp) throws InputTidakValidException {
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
        long nilai;
        try {
            String angka = (teks == null) ? "" : teks.trim().replace(".", "").replace(",", "");
            nilai = Long.parseLong(angka);
        } catch (NumberFormatException e) {
            throw new InputTidakValidException("Nominal harus berupa angka.");
        }
        if (nilai <= 0) {
            throw new InputTidakValidException("Nominal harus lebih dari 0.");
        }
        return nilai;
    }
}
