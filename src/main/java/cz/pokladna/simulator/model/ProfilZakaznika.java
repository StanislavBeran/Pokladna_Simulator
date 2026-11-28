package cz.pokladna.simulator.model;

import java.util.ArrayList;
import java.util.List;

public class ProfilZakaznika {
    public static final int MAX_KONVERZACI = 5;

    public final int id;
    public String jmeno = "Jan";
    public String prijmeni = "Novák";
    public String datumNarozeni = "";
    public boolean dospely = true;
    public final List<Integer> preferovaneNakupy = new ArrayList<>();
    public final List<String> konverzace = new ArrayList<>();

    public ProfilZakaznika(int id) {
        this.id = id;
    }

    public void pridejKonverzaci(String text) {
        if (text == null || text.isBlank() || konverzace.size() >= MAX_KONVERZACI) return;
        konverzace.add(text.trim());
    }

    public String getCeleJmeno() {
        return jmeno + " " + prijmeni;
    }
}
