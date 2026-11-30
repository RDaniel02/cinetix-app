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
    private final String id;
    private boolean terkunci;
    private String judul;
    private String genre;
    private int durasi;
    private String rating;

    public Film(String judul, String genre, int durasi, String rating) {
        this(java.util.UUID.randomUUID().toString(), judul, genre, durasi, rating);
    }

    public Film(String id, String judul, String genre, int durasi, String rating) {
        this.id = java.util.UUID.fromString(id).toString();
        setJudul(judul);
        setGenre(genre);
        setDurasi(durasi);
        setRating(rating);
        jumlahFilm++;
    }

    public static int getJumlahFilm() {
        return jumlahFilm;
    }

    public String getId() { return id; }
    public String getJudul() { return judul; }
    public String getGenre() { return genre; }
    public int getDurasi() { return durasi; }
    public String getRating() { return rating; }
    public int getUsiaMinimum() { return bioskop.util.Validator.usiaMinimum(rating); }

    public void kunciData() { terkunci = true; }
    private void cekPerubahan() { if (terkunci) throw new IllegalStateException("Data film terdaftar tidak dapat diubah langsung."); }
    private void cekTeks(String teks) { if (teks != null && (teks.contains("|") || teks.contains("\n") || teks.contains("\r"))) throw new IllegalArgumentException("Karakter film tidak valid."); }

    public void setJudul(String judul) {
        cekPerubahan(); cekTeks(judul);
        if (judul == null || judul.trim().isEmpty()) {
            throw new IllegalArgumentException("Judul film tidak boleh kosong.");
        }
        this.judul = judul.trim();
    }

    public void setGenre(String genre) {
        cekPerubahan(); cekTeks(genre);
        if (genre == null || genre.trim().isEmpty()) {
            throw new IllegalArgumentException("Genre tidak boleh kosong.");
        }
        this.genre = genre.trim();
    }

    public void setDurasi(int durasi) {
        cekPerubahan();
        if (durasi < DURASI_MINIMAL || durasi > 300) {
            throw new IllegalArgumentException("Durasi harus 30–300 menit.");
        }
        this.durasi = durasi;
    }

    public void setRating(String rating) {
        cekPerubahan(); cekTeks(rating);
        bioskop.util.Validator.usiaMinimum(rating);
        this.rating = rating;
    }

    /** Format V2: V2|id|judul|genre|durasi|rating */
    public String toCsv() {
        return "V2|" + id + "|" + judul + "|" + genre + "|" + durasi + "|" + rating;
    }

    public static Film fromCsv(String baris) {
        String[] p = baris.split("\\|", -1);
        if (p.length == 6 && p[0].equals("V2") && !p[5].isBlank())
            return new Film(p[1], p[2], p[3], Integer.parseInt(p[4]), p[5]);
        if (p.length != 4 || p[3].isBlank()) throw new IllegalArgumentException("Format film tidak valid.");
        return new Film(p[0], p[1], Integer.parseInt(p[2].trim()), p[3]);
    }

    @Override
    public String toString() {
        return String.format("%s (%s, %d menit, %s)", judul, genre, durasi, rating);
    }
}
