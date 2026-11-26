package bioskop.util;

import java.util.Locale;

/** Utility format angka ke Rupiah. Locale.GERMANY dipakai karena pemisah ribuannya titik (50.000). */
public final class Format {
    private Format() { }

    public static String rupiah(double nilai) {
        return "Rp" + String.format(Locale.GERMANY, "%,.0f", nilai);
    }
}
