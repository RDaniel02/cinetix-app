package bioskop.service;

import bioskop.model.*;
import java.time.*;
import java.util.*;

/** Jadwal per ruangan; snapshot hari yang sudah diterbitkan tidak dibuat ulang. */
public final class JadwalPlanner {
    private JadwalPlanner() {}
    public static List<Studio> rooms() {
        return List.of(new StudioRegular("REG-1","Studio Regular 1"), new StudioRegular("REG-2","Studio Regular 2"),
            new StudioIMAX("IMAX-1","Studio IMAX 1"), new StudioPremiere("PREM-1","Studio Premiere 1"));
    }
    public static Studio room(String id) {
        return rooms().stream().filter(r -> r.getId().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Ruangan tidak dikenal."));
    }
    public static Film snapshot(Film f) {
        Film copy = new Film(f.getId(), f.getJudul(), f.getGenre(), f.getDurasi(), f.getRating());
        copy.kunciData(); return copy;
    }
    public static List<Jadwal> plan(LocalDate date, List<Film> films, Object key) {
        if (films.isEmpty()) throw new IllegalArgumentException("Katalog kosong.");
        List<Film> sorted = films.stream().sorted(Comparator.comparing(Film::getId)).toList();
        List<Jadwal> result = new ArrayList<>();
        List<Studio> studios=rooms();
        LocalTime[] opens={LocalTime.of(10,0),LocalTime.of(10,30),LocalTime.NOON,LocalTime.of(13,0)};
        for(int i=0;i<studios.size();i++) {
            LocalDateTime start=date.atTime(opens[i]); int slot=0;
            while(!start.isAfter(date.atTime(22,30))) {
                Film f=sorted.get(Math.floorMod(date.toEpochDay()+i+slot++,sorted.size()));
                Jadwal j=new Jadwal(snapshot(f),studios.get(i),start.toLocalTime().toString(),date,key);
                result.add(j);
                LocalDateTime ready=j.getSiap();
                start=ready.plusMinutes((5-ready.getMinute()%5)%5);
            }
        }
        validate(result); return result;
    }
    public static void validate(Collection<Jadwal> shows) {
        Set<String> ids=new HashSet<>(); Map<String,Jadwal> last=new HashMap<>();
        for(Jadwal j:shows.stream().sorted(Comparator.comparing(Jadwal::getMulai)).toList()) {
            Studio r=room(j.getStudio().getId());
            if(!r.getNama().equals(j.getStudio().getNama()) || !r.getTipe().equals(j.getStudio().getTipe()) || !ids.add(j.getId())) throw new IllegalArgumentException("Identitas jadwal tidak valid/duplikat.");
            Jadwal prev=last.put(r.getId(),j);
            if(prev!=null && j.getMulai().isBefore(prev.getSiap())) throw new IllegalArgumentException("Jadwal studio bertumpang tindih.");
        }
    }
}
