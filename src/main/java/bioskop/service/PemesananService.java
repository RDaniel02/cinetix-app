package bioskop.service;

import bioskop.exception.*;
import bioskop.io.FileManager;
import bioskop.model.*;
import bioskop.pembayaran.*;
import bioskop.tiket.*;
import bioskop.util.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.LongSupplier;

/** Logika bisnis: satu monitor service mengatur reservasi, commit dan riwayat. */
public class PemesananService implements AutoCloseable {
    public static final String[] PAKET_TAMBAHAN = {"Tanpa tambahan", "Tambah Snack", "Tambah Snack + Merchandise"};
    private static final String[] JAM_REGULAR = {"10:00", "12:30", "15:00", "17:30", "20:00", "22:30"};
    private static final String[] JAM_IMAX = {"13:00", "16:30", "20:00"};
    private static final String[] JAM_PREMIERE = {"14:00", "19:00"};
    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(java.time.format.ResolverStyle.STRICT);
    private final Repository<Film> repoFilm = new Repository<>();
    private final List<Jadwal> daftarJadwal = new ArrayList<>();
    private final Map<String,Pemesanan> daftarPemesanan = new HashMap<>();
    private final Map<UUID,Reservasi> ditahan = new HashMap<>();
    private final Map<UUID,Attempt> diproses = new HashMap<>();
    private final Object kunci = new Object();
    private final FileManager file;
    private final LongSupplier nanoTime;
    private final Clock clock;
    private int urutan;
    private boolean closed;

    public PemesananService() throws IOException { this(new FileManager(Path.of("data")), System::nanoTime); }
    public PemesananService(Path folder) throws IOException { this(new FileManager(folder), System::nanoTime); }
    public PemesananService(FileManager file, LongSupplier nanoTime) throws IOException {
        this(file, nanoTime, Clock.systemDefaultZone());
    }
    public PemesananService(FileManager file, LongSupplier nanoTime, Clock clock) throws IOException {
        this.clock = Objects.requireNonNull(clock);
        this.file = file;
        this.nanoTime = nanoTime;
        try { muatData(); }
        catch (IOException | RuntimeException e) {
            try { file.close(); } catch (IOException close) { e.addSuppressed(close); }
            if (e instanceof IOException io) throw io;
            throw new IOException("Data CineTix tidak konsisten. Periksa file sebelum melanjutkan.", e);
        }
    }
    private void muatData() throws IOException {
        boolean ada = file.filmAda();
        List<Film> films = file.bacaFilm();
        if (ada && films.isEmpty()) throw new IOException("File film kosong; tidak ditimpa.");
        if (!ada) films = List.of(new Film("Petualangan Nusantara", "Petualangan", 118, "SU"),
                new Film("Misteri Kota Tua", "Misteri", 105, "13+"), new Film("Cinta di Ujung Senja", "Drama", 112, "13+"),
                new Film("Galaksi Terakhir", "Fiksi Ilmiah", 135, "17+"));
        Set<String> judul = new HashSet<>();
        Set<String> ids = new HashSet<>();
        for (Film f : films) {
            if (!judul.add(f.getJudul()) || !ids.add(f.getId())) throw new IOException("Judul atau ID film duplikat.");
            f.kunciData(); repoFilm.tambah(f);
        }
        for (Pemesanan p : file.bacaPemesanan()) {
            validasiRecord(p);
            if (daftarPemesanan.putIfAbsent(p.getKode(), p) != null) throw new IOException("Kode booking duplikat.");
            urutan = Math.max(urutan, Integer.parseInt(p.getKode().substring(2)));

        }
        // Seed hanya jika seluruh data lama berhasil dibaca.
        if (!ada) file.simpanFilm(films);
        else file.migrasiJikaPerlu("film.txt", films.stream().map(Film::toCsv).toList());
        file.migrasiJikaPerlu("pemesanan.txt", getRiwayat().stream().map(Pemesanan::toCsv).toList());
        perbaruiJadwal();
    }
    private void validasiRecord(Pemesanan p) throws IOException {
        try {
            if (!p.getKode().matches("BK[0-9]{4,10}") || Integer.parseInt(p.getKode().substring(2)) <= 0) throw new IllegalArgumentException();
            if (!p.getKode().equals(String.format(Locale.ROOT,"BK%04d",Integer.parseInt(p.getKode().substring(2))))) throw new IllegalArgumentException();
            Validator.validasiNama(p.getNamaPelanggan()); Validator.validasiHp(p.getNoHp()); Validator.validasiTeks(p.getJudulFilm(), "Film");
            Studio studio = switch (p.getNamaStudio()) {
                case "Studio Regular" -> new StudioRegular(p.getNamaStudio());
                case "Studio IMAX" -> new StudioIMAX(p.getNamaStudio());
                case "Studio Premiere" -> new StudioPremiere(p.getNamaStudio());
                default -> throw new IllegalArgumentException();
            };
            String[] jam = studio instanceof StudioRegular ? JAM_REGULAR : studio instanceof StudioIMAX ? JAM_IMAX : JAM_PREMIERE;
            if (!Arrays.asList(jam).contains(p.getJam())) throw new IllegalArgumentException();
            Jadwal contoh = new Jadwal(new Film(p.getJudulFilm(), "Arsip", 30, "SU"), studio, p.getJam());
            cekKursi(contoh, p.getKursi());
            Validator.cekNominal(p.getTotal());
            if (p.getTotal() != hitungTotal(p.getJenisTiket(), contoh, p.getKursi().size())) throw new IllegalArgumentException();
            if (!List.of("Tunai","E-Wallet","Kartu Kredit").contains(p.getMetode())) throw new IllegalArgumentException();
            LocalDateTime.parse(p.getWaktu(), WAKTU);
            if ((p.getTanggal()==null) != (p.getFilmId()==null)) throw new IllegalArgumentException();
            if (p.getDiterima()!=null) {
                Validator.cekNominal(p.getDiterima());
                if (!p.getMetode().equals("Tunai") || p.getDiterima()<p.getTotal()) throw new IllegalArgumentException();
            } else if (p.getTanggal()!=null && p.getMetode().equals("Tunai")) throw new IllegalArgumentException();
            // Konflik juga diperiksa untuk film yang sudah tidak ada di katalog.
            for (Pemesanan lama : daftarPemesanan.values()) {
                if ((p.getTanggal()==null ? lama.getTanggal()==null && lama.getJudulFilm().equals(p.getJudulFilm()) : p.getTanggal().equals(lama.getTanggal()) && p.getFilmId().equals(lama.getFilmId())) && lama.getJam().equals(p.getJam()) && lama.getNamaStudio().equals(p.getNamaStudio()) && !Collections.disjoint(lama.getKursi(),p.getKursi())) throw new IllegalArgumentException();
            }
        } catch (Exception e) { throw new IOException("Record booking tidak valid atau konflik.", e); }
    }
    private void perbaruiJadwal() {
        LocalDate hari = LocalDate.now(clock);
        for (Film f : getDaftarFilm()) for (int i=0;i<7;i++) {
            LocalDate tanggal = hari.plusDays(i);
            if (daftarJadwal.stream().noneMatch(j -> j.getFilm()==f && j.getTanggal().equals(tanggal))) buatJadwal(f,tanggal);
        }
        daftarJadwal.removeIf(j -> j.getTanggal().isBefore(hari) && ditahan.values().stream().noneMatch(r -> r.getJadwal()==j));
    }
    private void tambahJadwal(Jadwal j) {
        daftarJadwal.add(j);
        for (Pemesanan p : daftarPemesanan.values()) if (j.getFilm().getId().equals(p.getFilmId()) && j.getTanggal().equals(p.getTanggal()) && j.getJam().equals(p.getJam()) && j.getStudio().getNama().equals(p.getNamaStudio())) j.tandaiTerpesan(kunci,p.getKursi());
    }
    private void buatJadwal(Film film, LocalDate tanggal) {
        for (String jam : JAM_REGULAR) tambahJadwal(new Jadwal(film,new StudioRegular("Studio Regular"),jam,tanggal,kunci));
        for (String jam : JAM_IMAX) tambahJadwal(new Jadwal(film,new StudioIMAX("Studio IMAX"),jam,tanggal,kunci));
        for (String jam : JAM_PREMIERE) tambahJadwal(new Jadwal(film,new StudioPremiere("Studio Premiere"),jam,tanggal,kunci));
    }
    public List<Film> getDaftarFilm() { return List.copyOf(repoFilm.urutkan(Comparator.comparing(Film::getJudul))); }
    public synchronized List<Jadwal> getJadwal(Film film) {
        bersihkanExpired(); perbaruiJadwal();
        return daftarJadwal.stream().filter(j -> j.getFilm()==film && jadwalAktif(j)).sorted(Comparator.comparing(Jadwal::getTanggal).thenComparing(Jadwal::getJam).thenComparing(j->j.getStudio().getNama())).toList();
    }
    public List<LocalDate> getTanggalTayang() {
        LocalDate hari = LocalDate.now(clock);
        return java.util.stream.IntStream.range(0,7).mapToObj(hari::plusDays).toList();
    }
    public synchronized List<Jadwal> getJadwal(Film film, LocalDate tanggal) { return getJadwal(film).stream().filter(j -> j.getTanggal().equals(tanggal)).toList(); }
    public List<Film> cariFilm(String query, String genre) {
        String q = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        return getDaftarFilm().stream().filter(f -> f.getJudul().toLowerCase(Locale.ROOT).contains(q) && (genre==null || genre.isBlank() || genre.equals(f.getGenre()))).toList();
    }
    private boolean jadwalAktif(Jadwal j) { return j.getMulai().isAfter(LocalDateTime.now(clock)) && !j.getTanggal().isAfter(LocalDate.now(clock).plusDays(6)); }
    public Tiket buatTiket(String paket, Jadwal jadwal) {
        if (paket == null || jadwal == null) throw new IllegalArgumentException("Paket atau jadwal tidak valid.");
        double harga = jadwal.getStudio().getHargaTiket();
        return switch (paket) {
            case "Tambah Snack" -> new TiketSnack(harga);
            case "Tambah Snack + Merchandise" -> new TiketSnackMerchandise(harga);
            case "Tanpa tambahan" -> new TiketBiasa(harga);
            default -> throw new IllegalArgumentException("Paket tiket tidak dikenal.");
        };
    }
    public double hitungTotal(Tiket tiket, int jumlah) {
        if (tiket == null || jumlah < 1 || jumlah > 6) throw new IllegalArgumentException("Jumlah tiket harus 1–6.");
        double total = tiket.hitungHarga(jumlah); Validator.cekNominal(total); return total;
    }
    public double hitungTotal(String paket, Jadwal jadwal, int jumlah) { return hitungTotal(buatTiket(paket,jadwal),jumlah); }
    private void cekAktif() {
        if (closed || file.perluRecovery()) throw new IllegalStateException("Transaksi diblokir. Tutup aplikasi dan periksa data.");
    }
    private void cekKursi(Jadwal j, List<String> kursi) {
        if (kursi == null || kursi.isEmpty() || kursi.size()>6 || new HashSet<>(kursi).size()!=kursi.size() || !kursi.stream().allMatch(j::kodeValid))
            throw new IllegalArgumentException("Pilih 1–6 kursi unik yang valid.");
    }
    private boolean lewat(Reservasi r) { return nanoTime.getAsLong()-r.getDeadline() >= 0 || !jadwalAktif(r.getJadwal()); }
    private void bersihkanExpired() {
        for (Reservasi r : new ArrayList<>(ditahan.values())) if (!diproses.containsKey(r.getToken()) && lewat(r)) lepasTahan(r);
    }
    public synchronized Reservasi tahanKursi(Jadwal j, List<String> kursi) throws KursiSudahDipesanException {
        cekAktif(); bersihkanExpired();
        if (!daftarJadwal.contains(j) || !jadwalAktif(j)) throw new IllegalArgumentException("Jadwal tidak dikenal.");
        cekKursi(j,kursi);
        Reservasi r = new Reservasi(j,kursi,nanoTime.getAsLong()+120_000_000_000L);
        j.tahanKursi(kunci,r.getKursi()); ditahan.put(r.getToken(),r); return r;
    }
    public synchronized boolean lepasTahan(Reservasi r) {
        if (r == null || ditahan.get(r.getToken()) != r || diproses.containsKey(r.getToken())) return false;
        ditahan.remove(r.getToken()); r.getJadwal().lepasTahan(kunci,r.getKursi()); return true;
    }
    public synchronized int sisaDetik(Reservasi r) {
        if (r == null || ditahan.get(r.getToken()) != r) return 0;
        if (!jadwalAktif(r.getJadwal())) return 0;
        return (int)Math.max(0,(r.getDeadline()-nanoTime.getAsLong()+999_999_999L)/1_000_000_000L);
    }
    public synchronized boolean masihDitahan(Reservasi r) {
        bersihkanExpired(); return r != null && ditahan.get(r.getToken())==r && !diproses.containsKey(r.getToken());
    }
    public synchronized boolean expire(Reservasi r) { return r != null && lewat(r) && lepasTahan(r); }
    public static final class Attempt {
        private final Reservasi r;
        private final String paket;
        private final Pelanggan pelanggan;
        private final Pembayaran pembayaran;
        private Attempt(Reservasi r,String paket,Pelanggan pelanggan,Pembayaran pembayaran) { this.r=r; this.paket=paket; this.pelanggan=pelanggan; this.pembayaran=pembayaran; }
    }
    public synchronized Attempt mulaiPembayaran(Reservasi r,String paket,Pelanggan p,Pembayaran bayar) throws InputTidakValidException {
        cekAktif(); bersihkanExpired();
        if (r==null || ditahan.get(r.getToken())!=r || diproses.containsKey(r.getToken())) throw new IllegalStateException("Reservasi tidak aktif.");
        if (p==null || bayar==null || !Set.of(BayarTunai.class,BayarEWallet.class,BayarKartu.class).contains(bayar.getClass())) throw new IllegalArgumentException("Data pembayaran tidak valid.");
        Pelanggan bersih = new Pelanggan(Validator.validasiNama(p.getNama()),Validator.validasiHp(p.getNoHp()));
        hitungTotal(paket,r.getJadwal(),r.getKursi().size());
        Attempt a=new Attempt(r,paket,bersih,bayar); diproses.put(r.getToken(),a); return a;
    }
    public synchronized void batalkanAttempt(Attempt a) {
        if (a!=null && diproses.get(a.r.getToken())==a) { diproses.remove(a.r.getToken()); lepasTahan(a.r); }
    }
    public synchronized Pemesanan prosesPemesanan(Attempt a) throws IOException, SaldoTidakCukupException {
        if (a==null || diproses.get(a.r.getToken())!=a) throw new IllegalStateException("Attempt tidak aktif.");
        Reservasi r=a.r; Jadwal j=r.getJadwal();
        try {
            cekAktif();
            if (r.getKursi().stream().anyMatch(k -> !j.isDitahan(k)||j.isTerpesan(k))) throw new IllegalStateException("Status kursi tidak valid.");
            double total=hitungTotal(a.paket,j,r.getKursi().size()); assert total>0;
            synchronized(a.pembayaran) {
                BayarEWallet wallet=a.pembayaran instanceof BayarEWallet w?w:null;
                if (wallet!=null) wallet.cekSaldo(total); else a.pembayaran.bayar(total);
                int berikut=Math.addExact(urutan,1);
                String kode=String.format(Locale.ROOT,"BK%04d",berikut);
                if (daftarPemesanan.containsKey(kode)) throw new IllegalStateException("Kode booking ganda.");
                Pemesanan p=new Pemesanan(kode,a.pelanggan.getNama(),a.pelanggan.getNoHp(),j.getFilm().getJudul(),j.getJam(),j.getStudio().getNama(),r.getKursi(),a.paket,total,a.pembayaran.getNama(),LocalDateTime.now(clock).format(WAKTU),j.getFilm().getId(),j.getTanggal(),a.pembayaran instanceof BayarTunai t ? (long)t.getUangDiterima() : null);
                List<Pemesanan> calon=new ArrayList<>(daftarPemesanan.values()); calon.add(p); calon.sort(Comparator.comparing(Pemesanan::getKode));
                file.simpanPemesanan(calon);
                if (wallet!=null) wallet.bayar(total); // saldo terkunci dan sudah divalidasi
                j.konfirmasiPesan(kunci,r.getKursi()); daftarPemesanan.put(kode,p); urutan=berikut;
                diproses.remove(r.getToken()); ditahan.remove(r.getToken()); return p;
            }
        } catch (SaldoTidakCukupException e) {
            diproses.remove(r.getToken()); if (lewat(r)) lepasTahan(r); throw e;
        } catch (IOException | RuntimeException e) {
            batalkanAttempt(a); throw e;
        }
    }
    public synchronized List<Pemesanan> getRiwayat() {
        return daftarPemesanan.values().stream().sorted(Comparator.comparing(Pemesanan::getWaktu).thenComparing(Pemesanan::getKode).reversed()).toList();
    }
    @Override public synchronized void close() throws IOException {
        if (closed) return;
        if (!diproses.isEmpty()) throw new IllegalStateException("Tunggu pembayaran selesai.");
        for (Reservasi r : new ArrayList<>(ditahan.values())) lepasTahan(r);
        closed=true; file.close();
    }
}
