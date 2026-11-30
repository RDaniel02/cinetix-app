package bioskop.service;

import bioskop.exception.*;
import bioskop.io.FileManager;
import bioskop.io.StateCodec;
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
    private TransactionState state;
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
        String legacyHash=file.legacyHash();
        boolean existing=file.stateAda();
        if (existing) {
            if(!ada) throw new IOException("Katalog hilang pada state V3.");
            state=StateCodec.decode(file.bacaState(),kunci);
            if(state.published().isEmpty())throw new IOException("Manifest V3 kosong; tidak ditimpa.");
            if(!state.legacyHash().equals(legacyHash)) throw new IOException("File legacy berubah setelah migrasi.");
            Map<String,String> old=new HashMap<>(), archives=new HashMap<>();
            for(Pemesanan p:file.bacaPemesanan())if(old.putIfAbsent(p.getKode(),p.toCsv())!=null)throw new IOException("Legacy duplikat.");
            state.bookings().forEach((code,p)->{if(!state.showIds().containsKey(code))archives.put(code,p.toCsv());});
            if(!old.equals(archives))throw new IOException("Arsip V3 tidak cocok dengan legacy.");
        } else {
            for (Pemesanan p : file.bacaPemesanan()) {
                validasiRecord(p);
                if(p.getTanggal()!=null && !p.getTanggal().isBefore(LocalDate.now(clock))) throw new IOException("Booking V2 hari ini/mendatang perlu rekonsiliasi; gunakan direktori demo baru.");
                if(daftarPemesanan.putIfAbsent(p.getKode(),p)!=null) throw new IOException("Kode booking duplikat.");
            }
            state=new TransactionState(legacyHash,Set.of(),List.of(),daftarPemesanan,Map.of(),Map.of());
        }
        validasiState(state);
        for(Jadwal j:state.shows()) if(!j.getTanggal().isBefore(LocalDate.now(clock)) && !ids.contains(j.getFilm().getId())) throw new IOException("Film penayangan aktif hilang dari katalog; perlu rekonsiliasi.");
        // Katalog terpisah; migrasi UUID selesai sebelum manifest diterbitkan.
        file.backupLegacy();
        if (!ada) file.simpanFilm(films);
        else file.migrasiJikaPerlu("film.txt", films.stream().map(Film::toCsv).toList());
        daftarPemesanan.clear(); daftarPemesanan.putAll(state.bookings());
        for(Pemesanan p:daftarPemesanan.values()) urutan=Math.max(urutan,Integer.parseInt(p.getKode().substring(2)));
        daftarJadwal.addAll(state.shows());
        for(var e:state.showIds().entrySet()) {
            Jadwal j=daftarJadwal.stream().filter(x->x.getId().equals(e.getValue())).findFirst().orElseThrow();
            j.tandaiTerpesan(kunci,daftarPemesanan.get(e.getKey()).getKursi());
        }
        perbaruiJadwal();
        file.pastikanGuard();
    }
    private void validasiState(TransactionState calon) throws IOException {
        try {
            JadwalPlanner.validate(calon.shows());
            Map<String,Jadwal> shows=new HashMap<>();
            for(Jadwal j:calon.shows()) {
                if(!calon.published().contains(j.getTanggal()) || j.getMulai().getSecond()!=0 || j.getMulai().getNano()!=0 || j.getMulai().getMinute()%5!=0 || j.getMulai().toLocalTime().isAfter(LocalTime.of(22,30))) throw new IllegalArgumentException("Manifest tidak valid.");
                shows.put(j.getId(),j);
            }
            // Validasi setiap hari dan ruangan memiliki rangkaian slot lengkap sesuai snapshot.
            List<Studio> rooms=JadwalPlanner.rooms(); LocalTime[] opens={LocalTime.of(10,0),LocalTime.of(10,30),LocalTime.NOON,LocalTime.of(13,0)};
            for(LocalDate day:calon.published()) for(int i=0;i<rooms.size();i++) {
                String roomId=rooms.get(i).getId();
                List<Jadwal> slots=calon.shows().stream().filter(j->j.getTanggal().equals(day)&&j.getStudio().getId().equals(roomId)).sorted(Comparator.comparing(Jadwal::getMulai)).toList();
                LocalDateTime next=day.atTime(opens[i]);
                for(Jadwal j:slots) { if(!j.getMulai().equals(next))throw new IllegalArgumentException("Slot manifest hilang/bergeser."); next=j.getSiap().plusMinutes((5-j.getSiap().getMinute()%5)%5); }
                if(!next.isAfter(day.atTime(22,30)))throw new IllegalArgumentException("Manifest tidak lengkap.");
            }
            Map<String,Set<String>> used=new HashMap<>(); Map<String,Long> expected=new HashMap<>();
            Map<String,Set<String>> archived=new HashMap<>();
            for(Pemesanan p:calon.bookings().values()) {
                String id=calon.showIds().get(p.getKode());
                if(id==null) {
                    validasiRecord(p);
                    String oldKey=(p.getTanggal()==null?p.getJudulFilm():p.getFilmId()+"@"+p.getTanggal())+"|"+p.getNamaStudio()+"|"+p.getJam();
                    Set<String> seats=archived.computeIfAbsent(oldKey,x->new HashSet<>());
                    for(String seat:p.getKursi())if(!seats.add(seat))throw new IllegalArgumentException("Arsip kursi ganda.");
                    continue;
                }
                Jadwal j=shows.get(id);
                if(j==null || !Objects.equals(p.getFilmId(),j.getFilm().getId()) || !Objects.equals(p.getTanggal(),j.getTanggal()) || !p.getJam().equals(j.getJam()) || !p.getNamaStudio().equals(j.getStudio().getNama()) || !p.getJudulFilm().equals(j.getFilm().getJudul()))throw new IllegalArgumentException("Booking tidak cocok dengan snapshot.");
                validasiUmum(p,j);
                if(!p.getNoHp().equals(Validator.validasiHp(p.getNoHp())) || !p.getNamaPelanggan().equals(Validator.validasiNama(p.getNamaPelanggan())))throw new IllegalArgumentException("Identitas tidak kanonik.");
                Set<String> seats=used.computeIfAbsent(id,x->new HashSet<>());
                for(String seat:p.getKursi())if(!seats.add(seat))throw new IllegalArgumentException("Kursi ganda.");
                if(p.getMetode().equals("E-Wallet"))expected.merge(p.getNoHp(),-(long)p.getTotal(),Math::addExact);
            }
            expected.replaceAll((hp,debit)->TransactionState.INITIAL_BALANCE+debit);
            if(!expected.equals(calon.wallets()) || expected.values().stream().anyMatch(v->v<0 || v>TransactionState.INITIAL_BALANCE))throw new IllegalArgumentException("Saldo tidak konsisten dengan booking.");
        } catch(Exception e){throw new IOException("State transaksi tidak konsisten.",e);}
    }
    private void validasiUmum(Pemesanan p,Jadwal j) throws Exception {
        if (!p.getKode().matches("BK[0-9]{4,10}") || Integer.parseInt(p.getKode().substring(2)) <= 0 || !p.getKode().equals(String.format(Locale.ROOT,"BK%04d",Integer.parseInt(p.getKode().substring(2))))) throw new IllegalArgumentException();
        Validator.validasiNama(p.getNamaPelanggan()); Validator.validasiHp(p.getNoHp()); Validator.validasiTeks(p.getJudulFilm(),"Film");
        cekKursi(j,p.getKursi()); Validator.cekNominal(p.getTotal());
        if(p.getTotal()!=hitungTotal(p.getJenisTiket(),j,p.getKursi().size()) || !List.of("Tunai","E-Wallet","Kartu Kredit").contains(p.getMetode()))throw new IllegalArgumentException();
        LocalDateTime.parse(p.getWaktu(),WAKTU);
        if(p.getDiterima()!=null) {Validator.cekNominal(p.getDiterima());if(!p.getMetode().equals("Tunai")||p.getDiterima()<p.getTotal())throw new IllegalArgumentException();}
        else if(p.getTanggal()!=null && p.getMetode().equals("Tunai"))throw new IllegalArgumentException();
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
        } catch (Exception e) { throw new IOException("Record booking tidak valid atau konflik.", e); }
    }
    private void perbaruiJadwal() throws IOException {
        LocalDate today=LocalDate.now(clock);
        Set<LocalDate> days=new HashSet<>(state.published()); List<Jadwal> shows=new ArrayList<>(state.shows());
        List<Jadwal> added=new ArrayList<>();
        for(int i=0;i<7;i++) {LocalDate day=today.plusDays(i);if(days.add(day))added.addAll(JadwalPlanner.plan(day,getDaftarFilm(),kunci));}
        if(added.isEmpty())return;
        shows.addAll(added);
        TransactionState candidate=new TransactionState(state.legacyHash(),days,shows,state.bookings(),state.showIds(),state.wallets());
        validasiState(candidate); file.simpanState(candidate); state=candidate; daftarJadwal.addAll(added);
    }
    public List<Film> getDaftarFilm() { return List.copyOf(repoFilm.urutkan(Comparator.comparing(Film::getJudul))); }
    public synchronized List<Jadwal> getJadwal(Film film) {
        cekAktif(); bersihkanExpired();
        try { perbaruiJadwal(); } catch(IOException e) { throw new java.io.UncheckedIOException(e); }
        if(film==null || !getDaftarFilm().contains(film))return List.of();
        return daftarJadwal.stream().filter(j -> j.getFilm().getId().equals(film.getId()) && jadwalAktif(j)).sorted(Comparator.comparing(Jadwal::getTanggal).thenComparing(Jadwal::getJam).thenComparing(j->j.getStudio().getNama())).toList();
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
    private boolean jadwalAktif(Jadwal j) { return !j.getTanggal().isBefore(LocalDate.now(clock)) && j.getMulai().isAfter(LocalDateTime.now(clock)) && !j.getTanggal().isAfter(LocalDate.now(clock).plusDays(6)); }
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
    public synchronized long getSaldoWallet(String hp) throws InputTidakValidException {
        cekAktif(); return state.wallets().getOrDefault(Validator.validasiHp(hp),TransactionState.INITIAL_BALANCE);
    }
    /** Klasifikasi usia bersifat informasi; pemeriksaan penonton dilakukan di studio. */
    public synchronized Attempt mulaiPembayaran(Reservasi r,String paket,Pelanggan p,Pembayaran bayar) throws InputTidakValidException {
        cekAktif(); bersihkanExpired();
        if (r==null || ditahan.get(r.getToken())!=r || diproses.containsKey(r.getToken())) throw new IllegalStateException("Reservasi tidak aktif.");
        if (p==null || bayar==null || !Set.of(BayarTunai.class,BayarEWallet.class,BayarKartu.class).contains(bayar.getClass())) throw new IllegalArgumentException("Data pembayaran tidak valid.");
        Pelanggan bersih = new Pelanggan(Validator.validasiNama(p.getNama()),Validator.validasiHp(p.getNoHp()));
        hitungTotal(paket,r.getJadwal(),r.getKursi().size());
        // BayarKartu hanya dapat dibuat dengan checksum valid; exact-class guard di atas
        // menolak implementasi pembayaran lain. Rating snapshot tetap harus valid.
        Validator.usiaMinimum(r.getJadwal().getFilm().getRating());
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
                long saldo=state.wallets().getOrDefault(a.pelanggan.getNoHp(),TransactionState.INITIAL_BALANCE);
                long saldoBaru=saldo;
                if(wallet!=null) saldoBaru=wallet.saldoSetelahBayar(saldo,total);
                else a.pembayaran.bayar(total);
                int berikut=Math.addExact(urutan,1);
                String kode=String.format(Locale.ROOT,"BK%04d",berikut);
                if (daftarPemesanan.containsKey(kode)) throw new IllegalStateException("Kode booking ganda.");
                Pemesanan p=new Pemesanan(kode,a.pelanggan.getNama(),a.pelanggan.getNoHp(),j.getFilm().getJudul(),j.getJam(),j.getStudio().getNama(),r.getKursi(),a.paket,total,a.pembayaran.getNama(),LocalDateTime.now(clock).format(WAKTU),j.getFilm().getId(),j.getTanggal(),a.pembayaran instanceof BayarTunai t ? (long)t.getUangDiterima() : null);
                Map<String,Pemesanan> calon=new HashMap<>(state.bookings()); calon.put(kode,p);
                Map<String,String> ids=new HashMap<>(state.showIds()); ids.put(kode,j.getId());
                Map<String,Long> balances=new HashMap<>(state.wallets());
                if(wallet!=null) balances.put(a.pelanggan.getNoHp(),saldoBaru);
                TransactionState candidate=new TransactionState(state.legacyHash(),state.published(),state.shows(),calon,ids,balances);
                validasiState(candidate); file.simpanState(candidate);
                try {
                    j.konfirmasiPesan(kunci,r.getKursi()); state=candidate; daftarPemesanan.put(kode,p); urutan=berikut;
                } catch(RuntimeException e) { file.blokirRecovery(); throw new IOException("State tersimpan; perlu restart untuk rekonsiliasi.",e); }
                diproses.remove(r.getToken()); ditahan.remove(r.getToken()); return p;
            }
        } catch (SaldoTidakCukupException e) {
            diproses.remove(r.getToken()); if (lewat(r)) lepasTahan(r); throw e;
        } catch (IOException | RuntimeException e) {
            batalkanAttempt(a); throw e;
        }
    }
    public synchronized Optional<Pemesanan> cekPesanan(String kode, String hp) throws InputTidakValidException {
        cekAktif();
        String canonical = Validator.validasiKodeBooking(kode);
        String phone = Validator.validasiHp(hp);
        Pemesanan p = daftarPemesanan.get(canonical);
        if (p == null || !phone.equals(Validator.validasiHp(p.getNoHp()))) return Optional.empty();
        return Optional.of(p);
    }
    /** Waktu selesai berasal dari snapshot V3, bukan durasi katalog saat ini. */
    public synchronized Optional<LocalDateTime> getSelesaiPesanan(Pemesanan p) {
        if (p == null || daftarPemesanan.get(p.getKode()) != p) return Optional.empty();
        String id = state.showIds().get(p.getKode());
        return state.shows().stream().filter(j -> j.getId().equals(id)).map(Jadwal::getSelesai).findFirst();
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
