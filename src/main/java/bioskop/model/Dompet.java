package bioskop.model;

import bioskop.exception.SaldoTidakCukupException;

/** Dompet e-wallet simulasi. Satu dompet untuk satu nomor HP, saldonya tersimpan di data/dompet.txt. */
public class Dompet {
    private final String noHp;
    private double saldo;

    public Dompet(String noHp, double saldo) {
        this.noHp = noHp;
        this.saldo = saldo;
    }

    public String getNoHp() { return noHp; }

    public synchronized double getSaldo() { return saldo; }

    public synchronized void kurangi(double jumlah) throws SaldoTidakCukupException {
        if (jumlah > saldo) {
            throw new SaldoTidakCukupException(jumlah, saldo);
        }
        saldo -= jumlah;
    }

    public synchronized void tambah(double jumlah) {
        saldo += jumlah;
    }

    /** Format satu baris file: noHp|saldo */
    public synchronized String toCsv() {
        return noHp + "|" + (long) saldo;
    }

    public static Dompet fromCsv(String baris) {
        String[] p = baris.split("\\|");
        return new Dompet(p[0].trim(), Double.parseDouble(p[1].trim()));
    }
}
