package cz.pokladna.simulator.model;

/**
 * Obtížnost hry. Vybírá se při založení nové hry a ukládá se spolu s ní.
 * Určuje startovní peníze, trpělivost zákazníků, výši cíle směny
 * a srážku z tržby za špatnou kontrolu dokladu.
 */
public enum Obtiznost {
    LEHKA("Lehká", 5000, 1.25, 0.80, 0.15,
            "Víc peněz na startu, trpěliví zákazníci, nižší cíle směn a malá srážka za chybu."),
    NORMALNI("Normální", 2000, 1.00, 1.00, 0.25,
            "Vyvážená hra."),
    TEZKA("Těžká", 1000, 0.75, 1.25, 0.40,
            "Málo peněz na start, netrpěliví zákazníci, vyšší cíle směn a velká srážka za chybu.");

    public static final Obtiznost VYCHOZI = NORMALNI;

    private final String nazev;
    private final int startovniPenize;
    private final double nasobicTrpelivosti;
    private final double nasobicCile;
    private final double srazkaZaSpatnouKontrolu;
    private final String popis;

    Obtiznost(String nazev, int startovniPenize, double nasobicTrpelivosti, double nasobicCile,
              double srazkaZaSpatnouKontrolu, String popis) {
        this.nazev = nazev;
        this.startovniPenize = startovniPenize;
        this.nasobicTrpelivosti = nasobicTrpelivosti;
        this.nasobicCile = nasobicCile;
        this.srazkaZaSpatnouKontrolu = srazkaZaSpatnouKontrolu;
        this.popis = popis;
    }

    public String getNazev() { return nazev; }
    public int getStartovniPenize() { return startovniPenize; }
    public double getNasobicTrpelivosti() { return nasobicTrpelivosti; }
    public double getNasobicCile() { return nasobicCile; }
    public double getSrazkaZaSpatnouKontrolu() { return srazkaZaSpatnouKontrolu; }
    public String getPopis() { return popis; }

    /** Převede uložený text na obtížnost; neznámá nebo chybějící hodnota (starší uložené hry) dá Normální. */
    public static Obtiznost zTextu(String text) {
        if (text != null) {
            for (Obtiznost o : values()) {
                if (o.name().equalsIgnoreCase(text.trim())) return o;
            }
        }
        return VYCHOZI;
    }

    @Override
    public String toString() {
        return nazev;
    }
}
