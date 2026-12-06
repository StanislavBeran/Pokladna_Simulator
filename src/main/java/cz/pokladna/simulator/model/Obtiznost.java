package cz.pokladna.simulator.model;

/**
 * Obtížnost hry. Vybírá se při založení nové hry a ukládá se spolu s ní.
 * Určuje trpělivost zákazníků, výši cíle směny a srážku z tržby za špatnou kontrolu dokladu.
 * Každá hra začíná s nulou na účtu.
 */
public enum Obtiznost {
    LEHKA("Lehká", 1.25, 0.80, 0.15,
            "Trpěliví zákazníci, nižší cíle směn a malá srážka za chybu."),
    NORMALNI("Normální", 1.00, 1.00, 0.25,
            "Vyvážená hra."),
    TEZKA("Těžká", 0.75, 1.25, 0.40,
            "Netrpěliví zákazníci, vyšší cíle směn a velká srážka za chybu.");

    public static final Obtiznost VYCHOZI = NORMALNI;

    private final String nazev;
    private final double nasobicTrpelivosti;
    private final double nasobicCile;
    private final double srazkaZaSpatnouKontrolu;
    private final String popis;

    Obtiznost(String nazev, double nasobicTrpelivosti, double nasobicCile,
              double srazkaZaSpatnouKontrolu, String popis) {
        this.nazev = nazev;
        this.nasobicTrpelivosti = nasobicTrpelivosti;
        this.nasobicCile = nasobicCile;
        this.srazkaZaSpatnouKontrolu = srazkaZaSpatnouKontrolu;
        this.popis = popis;
    }

    public String getNazev() { return nazev; }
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
