package cz.pokladna.simulator.model;

public final class SouhrnSmeny {
    public final int cisloSmeny;
    public final int trzba;
    public final int cil;
    public final int zakaznici;
    public final int spokojeni;
    public final int nastvani;
    public final int chyby;
    public final int nejlepsiKombo;
    public final int hvezdy;
    public final int vyplata;
    public final double nasobicHodnoceni;
    public final double nasobicOdmen;

    public SouhrnSmeny(int cisloSmeny, int trzba, int cil, int zakaznici, int spokojeni, int nastvani,
                       int chyby, int nejlepsiKombo, int hvezdy, int vyplata, double nasobicHodnoceni,
                       double nasobicOdmen) {
        this.cisloSmeny = cisloSmeny;
        this.trzba = trzba;
        this.cil = cil;
        this.zakaznici = zakaznici;
        this.spokojeni = spokojeni;
        this.nastvani = nastvani;
        this.chyby = chyby;
        this.nejlepsiKombo = nejlepsiKombo;
        this.hvezdy = hvezdy;
        this.vyplata = vyplata;
        this.nasobicHodnoceni = nasobicHodnoceni;
        this.nasobicOdmen = nasobicOdmen;
    }
}
