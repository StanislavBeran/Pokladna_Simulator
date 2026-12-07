package cz.pokladna.simulator.model;

import java.util.ArrayList;
import java.util.List;

public class UlozenaHra {
    public String nazevObchodu;
    public int pocetPenez;
    public int xp;
    public String vylepseni;
    public String vybranaHudba;
    public List<String> odemcenaHudba;

    public int celkemObslouzeno;
    public int nejlepsiKombo;
    public int nejlepsiTrzbaSmeny;
    public int celkemVydelano;
    public int cisloSmeny = 1;
    public Obtiznost obtiznost = Obtiznost.VYCHOZI;

    public int trzbaSmeny;
    public int cilSmeny;

    public int zakazniciSmeny;
    public int spokojeniSmeny;
    public int nastvaniSmeny;
    public int chybySmeny;
    public int nejlepsiKomboSmeny;

    public UlozenaHra(String nazevObchodu, int pocetPenez, int xp,  String vylepseni, String vybranaHudba, List<String> odemcenaHudba) {
        this.nazevObchodu = nazevObchodu;
        this.pocetPenez = pocetPenez;
        this.xp = xp;
        this.vylepseni = vylepseni;
        this.vybranaHudba = (vybranaHudba != null && !vybranaHudba.isEmpty()) ? vybranaHudba : "obchod_theme";

        if (odemcenaHudba != null && !odemcenaHudba.isEmpty()) {
            this.odemcenaHudba = odemcenaHudba;
        } else {
            this.odemcenaHudba = new ArrayList<>();
            this.odemcenaHudba.add("obchod_theme");
        }
    }
}
