package cz.pokladna.simulator.model;

import java.util.ArrayList;
import java.util.List;


public class StavHry {

    
    public enum KoupeneHudby {
        KOUPENO,
        VLASTNI,
        NEDOSTATEK_PENEZ
    }
    public enum Vylepseni {
        PLATBA_KARTOU(3, 1),
        VERNOSTNI_KARTY(5, 1),
        RYCHLOST_PASU(0, 4),
        BONUS_ODMEN(1, 4),
        TRPELIVOST(2, 4),
        AUTO_SKEN_KUSOVE(4, 1);

        public final int pozice;
        public final int maxUroven;

        Vylepseni(int pozice, int maxUroven) {
            this.pozice = pozice;
            this.maxUroven = maxUroven;
        }
    }

    public static final int POCET_VYLEPSENI = 6;
    public static final java.time.LocalDate DATUM_PRVNI_SMENY = java.time.LocalDate.of(2026, 1, 1);
    private static final int PRVNI_SMENA_KRATSI_KRAT = 3;
    private static final int MIN_CIL_PRVNI_SMENY = 150;
    private static final int XP_NA_LEVEL = 100;
    /** Od 2. směny jsou cíle tržby poloviční oproti původním (zboží se už nekupuje, směny jsou kratší). */
    public static final double NASOBIC_CILE_OD_DRUHE_SMENY = 0.5;
    private static final int MIN_CIL_SMENY = 250;
    private static final int MIN_CIL_SPECIALNI_SMENY = 100;
    private static final String VYCHOZI_VYLEPSENI = "000000";

    private Obtiznost obtiznost = Obtiznost.VYCHOZI;
    private int penize = 0;
    private int celkoveXp = 0;
    private String vylepseni = VYCHOZI_VYLEPSENI;
    private PlanSmen planSmen = PlanSmen.vychozi();
    private List<Integer> dostupneZboziCache = null;
    private int dostupneZboziCacheSmena = -1;
    private String jmenoObchodu = "Můj Obchod";
    private int aktualniSlot = 1;
    private String vybranaHudba = "obchod_theme";
    private List<String> odemcenaHudba = new ArrayList<>(List.of("obchod_theme"));
    private boolean hraJeNactena = false;

    private int komboSerie = 0;

    private int celkemObslouzeno = 0;
    private int nejlepsiKombo = 0;
    private int nejlepsiTrzbaSmeny = 0;
    private int celkemVydelano = 0;

    private int cilSmeny = 0;
    private int trzbaSmeny = 0;
    private int cisloSmeny = 1;

    private int zakazniciSmeny = 0;
    private int spokojeniSmeny = 0;
    private int nastvaniSmeny = 0;
    private int chybySmeny = 0;
    private int nejlepsiKomboSmeny = 0;

    public Obtiznost getObtiznost() {
        return obtiznost;
    }

    public void setObtiznost(Obtiznost obtiznost) {
        this.obtiznost = (obtiznost != null) ? obtiznost : Obtiznost.VYCHOZI;
    }

    public double getSrazkaZaSpatnouKontrolu() {
        return obtiznost.getSrazkaZaSpatnouKontrolu();
    }

    public int getPenize() {
        return penize;
    }

    public void setPenize(int penize) {
        this.penize = penize;
    }

    public void pridejPenize(int castka) {
        this.penize += castka;
    }

    public void odectiPenize(int castka) {
        this.penize -= castka;
    }

    public int getCelkoveXp() {
        return celkoveXp;
    }

    public void setCelkoveXp(int celkoveXp) {
        this.celkoveXp = celkoveXp;
    }

    public int getLevel() {
        return (celkoveXp / XP_NA_LEVEL) + 1;
    }

    public int getXpDoDalsihoLevelu() {
        return celkoveXp % XP_NA_LEVEL;
    }

    public int getMaxXpNaLevel() {
        return XP_NA_LEVEL;
    }

    public String getVylepseni() {
        return vylepseni;
    }

    public void setVylepseni(String vylepseni) {
        this.vylepseni = normalizujVylepseni(vylepseni);
    }

    /** Zajistí, že řetězec vylepšení má správnou délku a jen číslice. */
    private static String normalizujVylepseni(String vstup) {
        StringBuilder sb = new StringBuilder(VYCHOZI_VYLEPSENI);
        if (vstup != null) {
            for (int i = 0; i < POCET_VYLEPSENI && i < vstup.length(); i++) {
                char c = vstup.charAt(i);
                if (Character.isDigit(c)) sb.setCharAt(i, c);
            }
        }
        return sb.toString();
    }

    public int getUrovenVylepseni(Vylepseni v) {
        if (vylepseni == null || v.pozice >= vylepseni.length()) return 0;
        int uroven = Character.getNumericValue(vylepseni.charAt(v.pozice));
        return (uroven < 0) ? 0 : Math.min(uroven, v.maxUroven);
    }

    public int zvysUrovenVylepseni(Vylepseni v) {
        int current = getUrovenVylepseni(v);
        if (current >= v.maxUroven) return -1;
        current++;
        StringBuilder sb = new StringBuilder(normalizujVylepseni(vylepseni));
        sb.setCharAt(v.pozice, Character.forDigit(current, 10));
        vylepseni = sb.toString();
        return current;
    }


    public int getUrovenRychlostiPasu() {
        return getUrovenVylepseni(Vylepseni.RYCHLOST_PASU);
    }

    public int zvysUrovenRychlostiPasu() {
        return zvysUrovenVylepseni(Vylepseni.RYCHLOST_PASU);
    }

    public double getNasobicOdmen() {
        return 1.0 + 0.15 * getUrovenVylepseni(Vylepseni.BONUS_ODMEN);
    }

    public double getNasobicTrpelivosti() {
        return (1.0 + 0.3 * getUrovenVylepseni(Vylepseni.TRPELIVOST)) * obtiznost.getNasobicTrpelivosti();
    }

    public boolean maAutoSkenKusove() {
        return getUrovenVylepseni(Vylepseni.AUTO_SKEN_KUSOVE) >= 1;
    }

    public boolean maPlatbuKartou() {
        return getUrovenVylepseni(Vylepseni.PLATBA_KARTOU) >= 1;
    }

    public boolean maVernostniKarty() {
        return getUrovenVylepseni(Vylepseni.VERNOSTNI_KARTY) >= 1;
    }

    public static java.time.LocalDate datumSmeny(int cisloSmeny) {
        return DATUM_PRVNI_SMENY.plusDays(Math.max(0, cisloSmeny - 1));
    }

    public java.time.LocalDate getDatumSmeny() {
        return datumSmeny(cisloSmeny);
    }

    public int strhniZTrzbySmeny(double podil) {
        int srazka = (int) Math.round(trzbaSmeny * Math.max(0, Math.min(1, podil)));
        trzbaSmeny -= srazka;
        return srazka;
    }

    /** ID zboží dostupného v aktuální směně podle plánu směn (smeny.txt). */
    public List<Integer> getOdemceneZbozi() {
        if (dostupneZboziCache == null || dostupneZboziCacheSmena != cisloSmeny) {
            dostupneZboziCache = planSmen.dostupneZbozi(cisloSmeny);
            dostupneZboziCacheSmena = cisloSmeny;
        }
        return dostupneZboziCache;
    }

    public PlanSmen getPlanSmen() {
        return planSmen;
    }

    public void setPlanSmen(PlanSmen planSmen) {
        this.planSmen = (planSmen != null) ? planSmen : PlanSmen.vychozi();
        this.dostupneZboziCache = null;
    }

    /** Spočítá cíl aktuální směny včetně úpravy ze speciální směny v plánu. */
    private int spoctiCilAktualniSmeny() {
        double nasobic = planSmen.getNasobicCile(cisloSmeny);
        int cil = (int) Math.round(vypoctiCilSmeny(cisloSmeny, getLevel(), obtiznost) * nasobic);
        return (nasobic == 1.0) ? cil : Math.max(MIN_CIL_SPECIALNI_SMENY, cil);
    }

    public String getJmenoObchodu() {
        return jmenoObchodu;
    }

    public void setJmenoObchodu(String jmenoObchodu) {
        this.jmenoObchodu = jmenoObchodu;
    }

    public int getAktualniSlot() {
        return aktualniSlot;
    }

    public void setAktualniSlot(int aktualniSlot) {
        this.aktualniSlot = aktualniSlot;
    }

    public boolean jeHraNactena() {
        return hraJeNactena;
    }

    public void setHraNactena(boolean hraJeNactena) {
        this.hraJeNactena = hraJeNactena;
    }

    public String getVybranaHudba() {
        return vybranaHudba;
    }

    public void setVybranaHudba(String vybranaHudba) {
        this.vybranaHudba = (vybranaHudba != null && !vybranaHudba.isEmpty()) ? vybranaHudba : "obchod_theme";
    }

    public List<String> getOdemcenaHudba() {
        return odemcenaHudba;
    }

    public void setOdemcenaHudba(List<String> odemcenaHudba) {
        if (odemcenaHudba != null && !odemcenaHudba.isEmpty()) {
            this.odemcenaHudba = odemcenaHudba;
        } else {
            this.odemcenaHudba = new ArrayList<>(List.of("obchod_theme"));
        }
    }

    public KoupeneHudby zkusKoupitHudbu(String souborHudby, int cena) {
        if (odemcenaHudba.contains(souborHudby)) {
            return KoupeneHudby.VLASTNI;
        }
        if (penize < cena) {
            return KoupeneHudby.NEDOSTATEK_PENEZ;
        }
        penize -= cena;
        odemcenaHudba.add(souborHudby);
        return KoupeneHudby.KOUPENO;
    }


    public int getKomboSerie() {
        return komboSerie;
    }

    public void setKomboSerie(int komboSerie) {
        this.komboSerie = Math.max(0, komboSerie);
        if (this.komboSerie > nejlepsiKombo) nejlepsiKombo = this.komboSerie;
    }

    public void zvysKombo() {
        komboSerie++;
        if (komboSerie > nejlepsiKombo) nejlepsiKombo = komboSerie;
        if (komboSerie > nejlepsiKomboSmeny) nejlepsiKomboSmeny = komboSerie;
    }

    public void vynulujKombo() {
        komboSerie = 0;
    }

    public double getNasobicKomba() {
        if (komboSerie <= 1) return 1.0;
        double nasobic = 1.0 + 0.10 * (komboSerie - 1);
        return Math.min(nasobic, 2.0);
    }

    public int getCelkemObslouzeno() { return celkemObslouzeno; }
    public void setCelkemObslouzeno(int v) { this.celkemObslouzeno = Math.max(0, v); }

    public int getNejlepsiKombo() { return nejlepsiKombo; }
    public void setNejlepsiKombo(int v) { this.nejlepsiKombo = Math.max(0, v); }

    public int getNejlepsiTrzbaSmeny() { return nejlepsiTrzbaSmeny; }
    public void setNejlepsiTrzbaSmeny(int v) { this.nejlepsiTrzbaSmeny = Math.max(0, v); }

    public int getCelkemVydelano() { return celkemVydelano; }
    public void setCelkemVydelano(int v) { this.celkemVydelano = Math.max(0, v); }

    public int getCilSmeny() { return cilSmeny; }
    public void setCilSmeny(int v) { this.cilSmeny = Math.max(0, v); }

    public int getTrzbaSmeny() { return trzbaSmeny; }
    public void setTrzbaSmeny(int v) { this.trzbaSmeny = Math.max(0, v); }

    public int getCisloSmeny() { return cisloSmeny; }
    public void setCisloSmeny(int v) { this.cisloSmeny = Math.max(1, v); }

    public void zahajNovouSmenu() {
        cilSmeny = spoctiCilAktualniSmeny();
        trzbaSmeny = 0;
        zakazniciSmeny = 0;
        spokojeniSmeny = 0;
        nastvaniSmeny = 0;
        chybySmeny = 0;
        nejlepsiKomboSmeny = komboSerie;
    }

    public void zaevidujZakaznikaSmeny(boolean spokojeny, boolean nastvany) {
        zakazniciSmeny++;
        if (spokojeny) spokojeniSmeny++;
        if (nastvany) nastvaniSmeny++;
    }

    public void zaevidujChybuSmeny() {
        chybySmeny++;
    }

    public void obnovStatistikySmeny(int zakaznici, int spokojeni, int nastvani, int chyby, int nejlepsiKombo) {
        zakazniciSmeny = Math.max(0, zakaznici);
        spokojeniSmeny = Math.max(0, Math.min(spokojeni, zakazniciSmeny));
        nastvaniSmeny = Math.max(0, Math.min(nastvani, zakazniciSmeny));
        chybySmeny = Math.max(0, chyby);
        nejlepsiKomboSmeny = Math.max(0, nejlepsiKombo);
    }

    public int getZakazniciSmeny() { return zakazniciSmeny; }
    public int getSpokojeniSmeny() { return spokojeniSmeny; }
    public int getNastvaniSmeny() { return nastvaniSmeny; }
    public int getChybySmeny() { return chybySmeny; }
    public int getNejlepsiKomboSmeny() { return nejlepsiKomboSmeny; }

    public static int vypoctiHodnoceni(int zakaznici, int spokojeni, int chyby) {
        if (zakaznici <= 0) return 1;
        double podilSpokojenych = (double) spokojeni / zakaznici;
        double chybNaZakaznika = (double) chyby / zakaznici;
        if (podilSpokojenych >= 0.8 && chybNaZakaznika <= 0.25) return 3;
        if (podilSpokojenych >= 0.5 && chybNaZakaznika <= 0.75) return 2;
        return 1;
    }

    public static double nasobicBonusu(int hvezdy) {
        switch (hvezdy) {
            case 3: return 2.0;
            case 2: return 1.5;
            default: return 1.0;
        }
    }

    public static final double PODIL_VYPLATY_Z_TRZBY = 1.5;

    public static int vypoctiVyplatu(int trzba, int hvezdy, double nasobicOdmen) {
        return (int) Math.round(Math.max(0, trzba) * PODIL_VYPLATY_Z_TRZBY * nasobicBonusu(hvezdy) * nasobicOdmen);
    }

    public SouhrnSmeny uzavriSmenu() {
        int hvezdy = vypoctiHodnoceni(zakazniciSmeny, spokojeniSmeny, chybySmeny);
        double nasobic = nasobicBonusu(hvezdy);
        int vyplata = vypoctiVyplatu(trzbaSmeny, hvezdy, getNasobicOdmen());

        SouhrnSmeny souhrn = new SouhrnSmeny(cisloSmeny, trzbaSmeny, cilSmeny, zakazniciSmeny,
                spokojeniSmeny, nastvaniSmeny, chybySmeny, nejlepsiKomboSmeny, hvezdy, vyplata, nasobic,
                getNasobicOdmen());

        penize += vyplata;
        celkemVydelano += vyplata;
        cisloSmeny++;
        zahajNovouSmenu();
        return souhrn;
    }

    public void obnovRozehranouSmenu(int ulozenaTrzba, int ulozenyCil) {
        trzbaSmeny = Math.max(0, ulozenaTrzba);
        cilSmeny = (ulozenyCil > 0) ? ulozenyCil : spoctiCilAktualniSmeny();
        zakazniciSmeny = 0;
        spokojeniSmeny = 0;
        nastvaniSmeny = 0;
        chybySmeny = 0;
        nejlepsiKomboSmeny = 0;
    }

    public static int vypoctiCilSmeny(int cisloSmeny, int level) {
        return vypoctiCilSmeny(cisloSmeny, level, Obtiznost.NORMALNI);
    }

    public static int vypoctiCilSmeny(int cisloSmeny, int level, Obtiznost obtiznost) {
        int zaklad = 600 + (cisloSmeny - 1) * 250;
        zaklad += (level - 1) * 100;
        int cil = cisloSmeny <= 1
                ? Math.max(MIN_CIL_PRVNI_SMENY, zaklad / PRVNI_SMENA_KRATSI_KRAT)
                : Math.max(MIN_CIL_SMENY, (int) Math.round(Math.max(500, zaklad) * NASOBIC_CILE_OD_DRUHE_SMENY));
        Obtiznost o = (obtiznost != null) ? obtiznost : Obtiznost.VYCHOZI;
        return (int) Math.round(cil * o.getNasobicCile());
    }

    public boolean jeCilSmenySplnen() {
        return cilSmeny > 0 && trzbaSmeny >= cilSmeny;
    }

    public boolean zaevidujNakup(int castka) {
        boolean cilBylSplnen = jeCilSmenySplnen();
        trzbaSmeny += Math.max(0, castka);
        celkemObslouzeno++;
        if (trzbaSmeny > nejlepsiTrzbaSmeny) nejlepsiTrzbaSmeny = trzbaSmeny;
        return !cilBylSplnen && jeCilSmenySplnen();
    }
}
