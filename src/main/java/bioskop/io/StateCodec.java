package bioskop.io;

import bioskop.model.*;
import bioskop.service.JadwalPlanner;
import java.time.*;
import java.util.*;
import java.io.IOException;

/** Format V3: manifest hari, snapshot penayangan, booking, dan saldo. */
public final class StateCodec {
    private StateCodec() {}
    public static List<String> encode(TransactionState s) {
        List<String> lines=new ArrayList<>(List.of("CINETIX|3","L|"+s.legacyHash()));
        s.published().stream().sorted().forEach(d->lines.add("D|"+d));
        s.shows().stream().sorted(Comparator.comparing(Jadwal::getId)).forEach(j->lines.add(String.join("|","S",j.getId(),j.getStudio().getId(),j.getStudio().getNama(),j.getStudio().getTipe(),j.getMulai().toString(),j.getSelesai().toString(),Long.toString((long)j.getHargaTiket()),j.getFilm().toCsv())));
        new TreeMap<>(s.bookings()).forEach((k,p)->lines.add("B|"+s.showIds().getOrDefault(k,"ARCHIVE")+"|"+p.toCsv()));
        new TreeMap<>(s.wallets()).forEach((k,v)->lines.add("W|"+k+"|"+v));
        return lines;
    }
    public static TransactionState decode(List<String> lines,Object key) throws IOException {
        try {
            if(lines.size()<2 || !lines.get(0).equals("CINETIX|3") || !lines.get(1).matches("L\\|(-|[a-f0-9]{64})")) throw new IllegalArgumentException("Header V3 tidak valid.");
            Set<LocalDate> days=new HashSet<>(); List<Jadwal> shows=new ArrayList<>();
            Map<String,Pemesanan> bookings=new HashMap<>(); Map<String,String> ids=new HashMap<>(); Map<String,Long> wallets=new HashMap<>();
            for(int i=2;i<lines.size();i++) {
                String row=lines.get(i); String[] p=row.split("\\|",-1);
                switch(p[0]) {
                    case "D" -> {if(p.length!=2 || !days.add(LocalDate.parse(p[1]))) throw new IllegalArgumentException("Hari duplikat.");}
                    case "S" -> {
                        if(p.length!=14) throw new IllegalArgumentException("Format S.");
                        Studio r=JadwalPlanner.room(p[2]); Film f=Film.fromCsv(String.join("|",Arrays.copyOfRange(p,8,14))); f.kunciData();
                        LocalDateTime t=LocalDateTime.parse(p[5]); Jadwal j=new Jadwal(f,r,t.toLocalTime().toString(),t.toLocalDate(),key);
                        if(!j.getId().equals(p[1]) || !r.getNama().equals(p[3]) || !r.getTipe().equals(p[4]) || !j.getSelesai().toString().equals(p[6]) || !Long.toString((long)r.getHargaTiket()).equals(p[7])) throw new IllegalArgumentException("Snapshot S tidak cocok.");
                        shows.add(j);
                    }
                    case "B" -> {if(p.length!=17) throw new IllegalArgumentException("Format B."); Pemesanan b=Pemesanan.fromCsv(String.join("|",Arrays.copyOfRange(p,2,17))); if(bookings.putIfAbsent(b.getKode(),b)!=null)throw new IllegalArgumentException("Booking duplikat."); if(!p[1].equals("ARCHIVE"))ids.put(b.getKode(),p[1]);}
                    case "W" -> {if(p.length!=3 || !p[2].matches("0|[1-9][0-9]*") || wallets.putIfAbsent(p[1],Long.parseLong(p[2]))!=null)throw new IllegalArgumentException("Wallet tidak valid.");}
                    default -> throw new IllegalArgumentException("Record tidak dikenal.");
                }
            }
            TransactionState s=new TransactionState(lines.get(1).substring(2),days,shows,bookings,ids,wallets);
            // Bentuk kanonik: juga mendeteksi nilai yang dinormalisasi parser secara diam-diam.
            if(!encode(s).equals(lines))throw new IllegalArgumentException("State tidak kanonik.");
            return s;
        } catch(RuntimeException e){throw new IOException("State V3 rusak; tidak ditimpa.",e);}
    }
}
