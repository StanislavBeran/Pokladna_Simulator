package cz.pokladna.simulator.model;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

public class ProfilZakaznika {
    public static final int MAX_KONVERZACI = 5;

    /** Jedna konverzace, volitelně odemčená až po koupi vylepšení. */
    public static final class Konverzace {
        public final String text;
        /** Vylepšení, které musí být koupené, nebo null (konverzace je k dispozici vždy). */
        public final StavHry.Vylepseni vyzaduje;
        /** Minimální úroveň vyžadovaného vylepšení (alespoň 1). */
        public final int uroven;

        public Konverzace(String text, StavHry.Vylepseni vyzaduje, int uroven) {
            this.text = text;
            this.vyzaduje = vyzaduje;
            this.uroven = Math.max(1, uroven);
        }

        public boolean jeOdemcena(ToIntFunction<StavHry.Vylepseni> urovenVylepseni) {
            if (vyzaduje == null) return true;
            return urovenVylepseni != null && urovenVylepseni.applyAsInt(vyzaduje) >= uroven;
        }
    }

    public final int id;
    public String jmeno = "Jan";
    public String prijmeni = "Novák";
    public String datumNarozeni = "";
    public boolean dospely = true;
    public final List<Integer> preferovaneNakupy = new ArrayList<>();
    public final List<Konverzace> konverzace = new ArrayList<>();

    public ProfilZakaznika(int id) {
        this.id = id;
    }

    public void pridejKonverzaci(String text) {
        pridejKonverzaci(text, null, 1);
    }

    public void pridejKonverzaci(String text, StavHry.Vylepseni vyzaduje, int uroven) {
        if (text == null || text.isBlank() || konverzace.size() >= MAX_KONVERZACI) return;
        konverzace.add(new Konverzace(text.trim(), vyzaduje, uroven));
    }

    /** Texty konverzací, které jsou při aktuálních vylepšeních odemčené. */
    public List<String> dostupneKonverzace(ToIntFunction<StavHry.Vylepseni> urovenVylepseni) {
        List<String> texty = new ArrayList<>();
        for (Konverzace k : konverzace) {
            if (k.jeOdemcena(urovenVylepseni)) texty.add(k.text);
        }
        return texty;
    }

    public String getCeleJmeno() {
        return jmeno + " " + prijmeni;
    }
}
