package bioskop.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * [MATERI: GENERICS & COLLECTIONS] Class generik buatan sendiri.
 * T bisa diganti Film, Pemesanan, dan lain-lain.
 */
public class Repository<T> {
    private final List<T> data = new ArrayList<>();

    public void tambah(T item) {
        data.add(item);
    }

    public boolean hapus(T item) {
        return data.remove(item);
    }

    public int jumlah() {
        return data.size();
    }

    /** Mengembalikan salinan agar list asli tidak bisa diubah dari luar (encapsulation). */
    public List<T> semua() {
        return new ArrayList<>(data);
    }

    public Optional<T> cari(Predicate<T> syarat) {
        for (T item : data) {
            if (syarat.test(item)) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }

    public List<T> urutkan(Comparator<? super T> pembanding) {
        List<T> salinan = new ArrayList<>(data);
        salinan.sort(pembanding);
        return salinan;
    }
}
