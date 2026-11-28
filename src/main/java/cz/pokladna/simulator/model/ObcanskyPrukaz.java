package cz.pokladna.simulator.model;

import java.time.LocalDate;
import java.util.Random;

public final class ObcanskyPrukaz {
    public static final double SANCE_SPRAVNE_FOTKY = 0.9;
    public static final int VEK_DOSPELOSTI = 18;

    public final String jmeno;
    public final String prijmeni;
    public final String cisloDokladu;
    public final LocalDate datumNarozeni;
    public final LocalDate platnost;
    public final boolean spravnaFotka;

    public ObcanskyPrukaz(String jmeno, String prijmeni, String cisloDokladu,
                          LocalDate datumNarozeni, LocalDate platnost, boolean spravnaFotka) {
        this.jmeno = jmeno;
        this.prijmeni = prijmeni;
        this.cisloDokladu = cisloDokladu;
        this.datumNarozeni = datumNarozeni;
        this.platnost = platnost;
        this.spravnaFotka = spravnaFotka;
    }

    public static ObcanskyPrukaz vygeneruj(String jmeno, String prijmeni, boolean muzeMitCiziFotku,
                                           LocalDate dnes, Random r) {
        StringBuilder cislo = new StringBuilder();
        for (int i = 0; i < 16; i++) cislo.append(r.nextInt(10));
        boolean spravnaFotka = !muzeMitCiziFotku || r.nextDouble() < SANCE_SPRAVNE_FOTKY;

        LocalDate nejstarsi = LocalDate.of(NAROZENI_OD, 1, 1);
        LocalDate nejmladsi = LocalDate.of(NAROZENI_DO, 12, 31);
        LocalDate hraniceDospelosti = dnes.minusYears(VEK_DOSPELOSTI);

        LocalDate narozeni;
        LocalDate platnost;
        if (r.nextDouble() < SANCE_SPRAVNYCH_DAT) {
            narozeni = nahodneDatum(nejstarsi, min(nejmladsi, hraniceDospelosti), r);
            platnost = platneDatum(dnes, r);
        } else if (r.nextBoolean()) {
            narozeni = nahodneDatum(max(nejstarsi, hraniceDospelosti.plusDays(1)), nejmladsi, r);
            platnost = nahodneDatum(PLATNOST_OD, PLATNOST_DO, r);
        } else {
            narozeni = nahodneDatum(nejstarsi, nejmladsi, r);
            platnost = propadleDatum(dnes, r);
        }
        return new ObcanskyPrukaz(jmeno, prijmeni, cislo.toString(), narozeni, platnost, spravnaFotka);
    }

    public static final double SANCE_SPRAVNYCH_DAT = 0.8;
    public static final int NAROZENI_OD = 2000, NAROZENI_DO = 2012;
    public static final int PLATNOST_OD = 2018, PLATNOST_DO = 2030;

    static LocalDate platneDatum(LocalDate dnes, Random r) {
        return nahodneDatum(max(dnes, LocalDate.of(PLATNOST_OD, 1, 1)), LocalDate.of(PLATNOST_DO, 12, 31), r);
    }

    static LocalDate propadleDatum(LocalDate dnes, Random r) {
        return nahodneDatum(LocalDate.of(PLATNOST_OD, 1, 1), min(dnes.minusDays(1), LocalDate.of(PLATNOST_DO, 12, 31)), r);
    }

    public static LocalDate nahodneDatum(int odRoku, int doRoku, Random r) {
        return nahodneDatum(LocalDate.of(odRoku, 1, 1), LocalDate.of(doRoku, 12, 31), r);
    }

    public static LocalDate nahodneDatum(LocalDate od, LocalDate doData, Random r) {
        if (doData.isBefore(od)) return r.nextBoolean() ? od : doData;
        long dny = doData.toEpochDay() - od.toEpochDay();
        return od.plusDays((long) (r.nextDouble() * (dny + 1)));
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    public boolean jeDospely(LocalDate dnes) {
        return !datumNarozeni.plusYears(VEK_DOSPELOSTI).isAfter(dnes);
    }

    public boolean jePlatny(LocalDate dnes) {
        return !platnost.isBefore(dnes);
    }

    public boolean smiKoupit(LocalDate dnes) {
        return spravnaFotka && jeDospely(dnes) && jePlatny(dnes);
    }
}
