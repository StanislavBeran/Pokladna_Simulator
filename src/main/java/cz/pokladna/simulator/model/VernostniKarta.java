package cz.pokladna.simulator.model;

import java.time.LocalDate;
import java.util.Random;

public final class VernostniKarta {
    public static final double SANCE_UPLATNENI = 0.5;
    public static final double NASOBIC_SPRAVNE = 1.2;
    public static final double NASOBIC_SPATNE = 0.5;

    public final LocalDate platnost;

    public VernostniKarta(LocalDate platnost) {
        this.platnost = platnost;
    }

    public static VernostniKarta vygeneruj(LocalDate dnes, Random r) {
        boolean platna = r.nextDouble() < ObcanskyPrukaz.SANCE_SPRAVNYCH_DAT;
        return new VernostniKarta(platna ? ObcanskyPrukaz.platneDatum(dnes, r) : ObcanskyPrukaz.propadleDatum(dnes, r));
    }

    public boolean jePlatna(LocalDate dnes) {
        return !platnost.isBefore(dnes);
    }
}
