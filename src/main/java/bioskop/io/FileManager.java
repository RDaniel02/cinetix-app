package bioskop.io;

import bioskop.model.Film;
import bioskop.model.Pemesanan;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;

/** File I/O UTF-8, strict parsing, single instance dan atomic replacement. */
public class FileManager implements AutoCloseable {
    private static final Set<Path> ACTIVE = new HashSet<>();
    private final Path folder;
    private final FileChannel lockChannel;
    private final FileLock lock;
    private boolean recovery;
    private byte[] expectedState;
    private boolean stateChecked;
    private boolean closed;

    public FileManager(Path folder) throws IOException {
        Files.createDirectories(folder);
        this.folder = folder.toRealPath();
        synchronized (ACTIVE) {
            if (!ACTIVE.add(this.folder)) throw new IOException("Direktori data sedang dipakai CineTix lain.");
        }
        FileChannel channel = null;
        try {
            channel = FileChannel.open(this.folder.resolve(".cinetix.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            lock = channel.tryLock();
            if (lock == null) throw new IOException("Direktori data sedang dipakai CineTix lain.");
            lockChannel = channel;
        } catch (IOException | RuntimeException e) {
            try { if (channel != null) channel.close(); }
            catch (IOException close) { e.addSuppressed(close); }
            finally { synchronized (ACTIVE) { ACTIVE.remove(this.folder); } }
            if (e instanceof OverlappingFileLockException) throw new IOException("Direktori data sedang dipakai CineTix lain.", e);
            throw e;
        }
    }
    public boolean perluRecovery() { return recovery; }
    public boolean filmAda() throws IOException { return bacaBytes(folder.resolve("film.txt")) != null; }
    private byte[] bacaBytes(Path file) throws IOException {
        try { return Files.readAllBytes(file); }
        catch (NoSuchFileException e) { return null; }
    }
    private <T> List<T> baca(String nama, Function<String,T> parser) throws IOException {
        Path file = folder.resolve(nama);
        List<String> lines;
        try { lines = Files.readAllLines(file, StandardCharsets.UTF_8); }
        catch (NoSuchFileException e) { return List.of(); }
        List<T> hasil = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            try { hasil.add(parser.apply(lines.get(i))); }
            catch (RuntimeException e) { throw new IOException("Data " + nama + " rusak pada baris " + (i+1), e); }
        }
        return hasil;
    }
    public List<Film> bacaFilm() throws IOException { return baca("film.txt", Film::fromCsv); }
    public List<Pemesanan> bacaPemesanan() throws IOException { return baca("pemesanan.txt", Pemesanan::fromCsv); }
    public void simpanFilm(Collection<Film> daftar) throws IOException { simpan("film.txt", daftar.stream().map(Film::toCsv).toList()); }

    public boolean stateAda() throws IOException {
        expectedState=bacaBytes(folder.resolve("state-v3.txt")); stateChecked=true;
        byte[] guard=bacaBytes(folder.resolve("state-v3.guard"));
        if(guard!=null && (!Arrays.equals(guard,"CINETIX|3\n".getBytes(StandardCharsets.UTF_8)) || expectedState==null)) throw new IOException("State V3 hilang atau guard rusak; pulihkan data dari backup.");
        return expectedState!=null;
    }
    public List<String> bacaState() throws IOException {
        Path path=folder.resolve("state-v3.txt");
        List<String> rows=Files.readAllLines(path,StandardCharsets.UTF_8);
        if(!Arrays.equals(expectedState,bacaBytes(path)))throw new IOException("State berubah saat pembacaan.");
        return rows;
    }
    public void pastikanGuard() throws IOException {
        byte[] guard=bacaBytes(folder.resolve("state-v3.guard"));
        if(guard==null) simpan("state-v3.guard",List.of("CINETIX|3"));
        else if(!Arrays.equals(guard,"CINETIX|3\n".getBytes(StandardCharsets.UTF_8))) throw new IOException("Guard state rusak.");
    }
    public void simpanState(bioskop.model.TransactionState state) throws IOException {
        Path path=folder.resolve("state-v3.txt");
        try {
            if(!stateChecked || !Arrays.equals(expectedState,bacaBytes(path)) || !state.legacyHash().equals(legacyHash()))
                throw new IOException("State/legacy berubah di luar aplikasi; perlu rekonsiliasi.");
        } catch(IOException e) { recovery=true; throw e; }
        List<String> rows=StateCodec.encode(state);
        simpan("state-v3.txt",rows);
        expectedState=(String.join("\n",rows)+"\n").getBytes(StandardCharsets.UTF_8);
    }
    public void blokirRecovery() { recovery = true; }
    public String legacyHash() throws IOException {
        if (Files.exists(folder.resolve("dompet.txt"))) throw new IOException("Format dompet branch lain tidak didukung.");
        byte[] bytes=bacaBytes(folder.resolve("pemesanan.txt"));
        if(bytes==null)return "-";
        try { return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    public void backupLegacy() throws IOException {
        byte[] bytes=bacaBytes(folder.resolve("pemesanan.txt"));
        // File sumber tetap dipertahankan, backup tidak ditimpa.
        Path backup=folder.resolve("pemesanan.txt.v3.bak");
        if(bytes==null) { if(Files.exists(backup))throw new IOException("File legacy hilang tetapi backup masih ada."); return; }
        if(Files.exists(backup)) {if(!Arrays.equals(bytes,Files.readAllBytes(backup)))throw new IOException("Backup legacy berbeda.");return;}
        try(FileChannel ch=FileChannel.open(backup,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE)) {
            ByteBuffer b=ByteBuffer.wrap(bytes);while(b.hasRemaining())ch.write(b);ch.force(true);
        }
    }

    public void migrasiJikaPerlu(String nama, List<String> rows) throws IOException {
        if(!nama.equals("film.txt"))throw new IOException("Migrasi V2 hanya untuk katalog; booking legacy tidak boleh ditulis ulang.");
        Path target = folder.resolve(nama);
        byte[] lama = bacaBytes(target);
        int jumlahField = 6;
        if (lama == null || Files.readAllLines(target, StandardCharsets.UTF_8).stream().filter(x -> !x.isBlank()).allMatch(x -> x.startsWith("V2|") && x.split("\\|",-1).length==jumlahField)) return;
        Path backup = folder.resolve(nama + ".v1.bak");
        if (Files.exists(backup) && !Arrays.equals(lama, Files.readAllBytes(backup))) throw new IOException("Backup V1 berbeda; periksa data sebelum migrasi.");
        if (!Files.exists(backup)) {
            try (FileChannel ch = FileChannel.open(backup, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(lama);
                while (buffer.hasRemaining()) ch.write(buffer);
                ch.force(true);
            }
        }
        simpan(nama, rows);
    }

    private void simpan(String nama, List<String> lines) throws IOException {
        if (recovery || !lock.isValid()) throw new IOException("Penyimpanan tidak aktif; perlu recovery.");
        Path file = folder.resolve(nama);
        byte[] lama = bacaBytes(file);
        byte[] baru = (lines.isEmpty() ? "" : String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8);
        Path temp = Files.createTempFile(folder, ".cinetix-", ".tmp");
        try {
            try (FileChannel ch = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(baru);
                while (buffer.hasRemaining()) ch.write(buffer);
                ch.force(true);
            }
            try { replace(temp, file); }
            catch (IOException e) {
                // Jangan melanjutkan bila hasil move tidak pasti, termasuk jika file baru sudah tampak.
                try { if (!Arrays.equals(lama, bacaBytes(file))) recovery = true; }
                catch (IOException check) { recovery = true; e.addSuppressed(check); }
                if (recovery) throw new IOException("Hasil penyimpanan tidak pasti. Transaksi diblokir; tutup aplikasi dan periksa riwayat/data sebelum mencoba kembali.", e);
                throw e;
            }
        } finally {
            // Kegagalan cleanup tidak boleh mengubah status commit yang sudah berhasil.
            try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
        }
    }
    protected void replace(Path temp, Path file) throws IOException {
        Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
    @Override public synchronized void close() throws IOException {
        if (closed) return;
        closed = true;
        try { try { lock.release(); } finally { lockChannel.close(); } }
        finally { synchronized (ACTIVE) { ACTIVE.remove(folder); } }
    }
}
