package bioskop.model;

/**
 * [MATERI: OOP INTRODUCTION + ENCAPSULATION + VARIABLES]
 * Class Film: atribut private, diakses lewat getter/setter dengan validasi.
 */
public class Film {
    // Variabel static: milik class, dipakai bersama semua object
    private static int jumlahFilm = 0;
    // Konstanta (final)
    public static final int DURASI_MINIMAL = 30;

    // Variabel instance (private = encapsulation)
    private String judul;
    private String genre;
    private int durasi;
    private String rating;

    public Film(String judul, String genre, int durasi, String rating) {
        setJudul(judul);
        setGenre(genre);
        setDurasi(durasi);
        setRating(rating);
        jumlahFilm++;
    }

    public static int getJumlahFilm() {
        return jumlahFilm;
    }

    public String getJudul() { return judul; }
    public String getGenre() { return genre; }
    public int getDurasi() { return durasi; }
    public String getRating() { return rating; }

    /** Usia minimum penonton menurut rating: SU = 0, 13+ = 13, 17+ = 17. */
    public int getUsiaMinimum() {
        String angka = rating.replaceAll("\\D", "");
        return angka.isEmpty() ? 0 : Integer.parseInt(angka);
    }

    public void setJudul(String judul) {
        if (judul == null || judul.trim().isEmpty()) {
            throw new IllegalArgumentException("Judul film tidak boleh kosong.");
        }
        this.judul = judul.trim();
    }

    public void setGenre(String genre) {
        if (genre == null || genre.trim().isEmpty()) {
            throw new IllegalArgumentException("Genre tidak boleh kosong.");
        }
        this.genre = genre.trim();
    }

    public void setDurasi(int durasi) {
        if (durasi < DURASI_MINIMAL) {
            throw new IllegalArgumentException("Durasi minimal " + DURASI_MINIMAL + " menit.");
        }
        this.durasi = durasi;
    }

    public void setRating(String rating) {
        this.rating = (rating == null || rating.isEmpty()) ? "SU" : rating;
    }

    /** Format satu baris file: judul|genre|durasi|rating */
    public String toCsv() {
        return judul + "|" + genre + "|" + durasi + "|" + rating;
    }

    public static Film fromCsv(String baris) {
        String[] p = baris.split("\\|");
        return new Film(p[0], p[1], Integer.parseInt(p[2].trim()), p[3]);
    }

    @Override
    public String toString() {
        return String.format("%s (%s, %d menit, %s)", judul, genre, durasi, rating);
    }
}
