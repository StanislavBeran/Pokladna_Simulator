package cz.pokladna.simulator.ui;

import cz.pokladna.simulator.model.*;
import cz.pokladna.simulator.io.*;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SpravcePasu extends JPanel {
    private List<Zbozi> zboziList;
    private List<PolozkaNaPase> aktivniPolozky;
    private Random random;

    private Timer pohybTimer;
    private Timer spawnTimer;

    private int RYCHLOST_POSUVU = 1;
    private int RYCHLOST_ANIMACE = 4;

    private final int REF_BOD_ZASTAVENI = 480;
    private final int REF_SCANNER_X = 610;
    private final int REF_SCANNER_Y = 34;
    private final int REF_ODSTAV_X = 900;
    private final int REF_VELIKOST_POLOZKY = 80;

    private AnimovanyGif pasGif;
    private PokladnaSimulator simulator;
    private int aktualniSpawnovanyZakaznik = 1;
    private int obsluhovanyZakaznik = 1;
    private static final double SANCE_PREFEROVANEHO_ZBOZI = 0.5;

    public int getObsluhovanyZakaznik() {
        return obsluhovanyZakaznik;
    }

    private int velikostNakupu;
    private boolean cekaNaDelitko = false;
    private boolean delitkoJeNaPase = false;

    private int posledniSirka = 0;
    private int posledniVyska = 0;

    private static final int TIK_MS = 16;
    private static final double MAX_FAKTOR_CASU = 4.0;
    private long posledniTikNs = 0;

    private static final int TRPELIVOST_TIK_MS = 16;
    private static final double ZAKLADNI_TRPELIVOST_S = 18.0;
    private int maxTrpelivost = 1;
    private int zbyvaTrpelivost = 1;
    private boolean trpelivostBezi = false;
    private boolean pauza = false;
    private boolean tutorialRezim = false;

    public SpravcePasu(List<Zbozi> zbozi, AnimovanyGif pasGif, PokladnaSimulator simulator) {
        this.zboziList = zbozi;
        this.aktivniPolozky = new ArrayList<>();
        this.pasGif = pasGif;
        this.simulator = simulator;
        this.random = new Random();


        setOpaque(false);
        setLayout(null);

        pohybTimer = new Timer(16, e -> pohniSPolozkami());
        spawnTimer = new Timer(400, e -> zkusPridatZbozi());
    }

    @Override
    public void setBounds(int x, int y, int sirka, int vyska) {
        super.setBounds(x, y, sirka, vyska);
        prepocitejPolozky(sirka, vyska);
    }

    private void prepocitejPolozky(int novaSirka, int novaVyska) {
        if (posledniSirka <= 0 || posledniVyska <= 0) {
            posledniSirka = novaSirka;
            posledniVyska = novaVyska;
            return;
        }
        if (novaSirka <= 0 || novaVyska <= 0) return;
        if (novaSirka == posledniSirka && novaVyska == posledniVyska) return;

        double pomerX = (double) novaSirka / posledniSirka;
        double pomerY = (double) novaVyska / posledniVyska;

        for (PolozkaNaPase p : aktivniPolozky) {
            int novyX = (int) Math.round(p.getX() * pomerX);
            int novyY = (int) Math.round(p.getY() * pomerY);
            int novaSirkaP = (int) Math.round(p.getWidth() * pomerX);
            int novaVyskaP = (int) Math.round(p.getHeight() * pomerY);
            p.setBounds(novyX, novyY, novaSirkaP, novaVyskaP);

            p.cilX = (int) Math.round(p.cilX * pomerX);
            p.cilY = (int) Math.round(p.cilY * pomerY);

            p.prepocitejNaMeritko(scaleX(), scaleY());
        }

        posledniSirka = novaSirka;
        posledniVyska = novaVyska;
    }

    private double scaleX() {
        int w = getWidth();
        return (w <= 0) ? 1.0 : (double) w / Rozmery.REF_SIRKA;
    }

    private double scaleY() {
        int h = getHeight();
        return (h <= 0) ? 1.0 : (double) h / Rozmery.REF_VYSKA_PASU;
    }

    private int sX(int refX) { return (int) Math.round(refX * scaleX()); }
    private int sY(int refY) { return (int) Math.round(refY * scaleY()); }

    private int bodZastaveni()   { return sX(REF_BOD_ZASTAVENI); }
    private int scannerX()       { return sX(REF_SCANNER_X); }
    private int scannerY()       { return sY(REF_SCANNER_Y); }
    private int odstavX()        { return sX(REF_ODSTAV_X); }
    private int velikostPolozkyX() { return sX(REF_VELIKOST_POLOZKY); }
    private int velikostPolozkyY() { return sY(REF_VELIKOST_POLOZKY); }

    /** Rychlost pásu v pixelech za jeden tik, přepočtená na aktuální velikost okna (zlomek se nezaokrouhluje). */
    private double rychlostPosuvu() {
        return RYCHLOST_POSUVU * scaleX();
    }
    public void odstartujPas() {
        this.velikostNakupu = random.nextInt(5) + 1;
        resetTrpelivost();
        if (!pohybTimer.isRunning()) {
            pohybTimer.start();
        }
        if (!spawnTimer.isRunning()) {
            spawnTimer.start();
        }
    }

    private void resetTrpelivost() {
        double nasobic = (simulator != null) ? simulator.getNasobicTrpelivosti() : 1.0;
        double sekundy = ZAKLADNI_TRPELIVOST_S * nasobic;
        maxTrpelivost = Math.max(1, (int) Math.round((sekundy * 1000.0) / TRPELIVOST_TIK_MS));
        zbyvaTrpelivost = maxTrpelivost;
        trpelivostBezi = false;
    }

    public double getPomerTrpelivosti() {
        if (maxTrpelivost <= 0) return 0.0;
        return Math.max(0.0, Math.min(1.0, (double) zbyvaTrpelivost / maxTrpelivost));
    }

    private void tikTrpelivosti() {
        if (pauza || tutorialRezim) return;
        if (trpelivostBezi && zbyvaTrpelivost > 0) {
            zbyvaTrpelivost--;
        }
    }
    private Zbozi vyberNahodneZbozi() {
        List<Zbozi> dostupneZbozi = new ArrayList<>();
        for (Zbozi z : zboziList) {
            if (simulator.getOdemceneZbozi().contains(z.id)) {
                dostupneZbozi.add(z);
            }
        }
        if (dostupneZbozi.isEmpty()) {
            return zboziList.get(0);
        }
        List<Integer> preferovane = simulator.getPreferovaneZbozi(aktualniSpawnovanyZakaznik);
        if (!preferovane.isEmpty() && random.nextDouble() < SANCE_PREFEROVANEHO_ZBOZI) {
            List<Zbozi> oblibene = new ArrayList<>();
            for (Zbozi z : dostupneZbozi) {
                if (preferovane.contains(z.id)) oblibene.add(z);
            }
            if (!oblibene.isEmpty()) return oblibene.get(random.nextInt(oblibene.size()));
        }
        int nahodnyIndex = random.nextInt(dostupneZbozi.size());
        return dostupneZbozi.get(nahodnyIndex);
    }

    private void zkusPridatZbozi() {
        boolean jeMisto = true;
        for (PolozkaNaPase p : aktivniPolozky) {
            if (p.stav == PolozkaNaPase.Stav.NA_PASE && p.getX() < sX(30)) {
                jeMisto = false;
                break;
            }
        }

        if (jeMisto) {
            if (cekaNaDelitko) {
                if (!delitkoJeNaPase) {
                    vygenerujDelitko();
                }
                return;
            }
            Zbozi vybrane = vyberNahodneZbozi();
            int pocetKusu = random.nextInt(vybrane.maxPocet) + 1;
            int sirkaPolozky = velikostPolozkyX();
            int vyskaPolozky = velikostPolozkyY();
            int startY = (getHeight() / 2) - (vyskaPolozky / 2);
            if(getHeight() == 0) startY = 40;

            PolozkaNaPase novaPolozka = new PolozkaNaPase(vybrane, -sirkaPolozky, startY, sirkaPolozky, vyskaPolozky, pocetKusu, aktualniSpawnovanyZakaznik, scaleX(), scaleY());

            novaPolozka.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (novaPolozka.idZakaznika != obsluhovanyZakaznik) {
                        if (simulator != null) simulator.vypisDoKonzole("Chyba: Nesahej na nákup dalšího zákazníka!");
                        return;
                    }
                    if (simulator != null && simulator.cekaNaPlatbu()) {
                        simulator.vypisDoKonzole("Chyba: Nejdřív musíš dokončit platbu!");
                        return;
                    }

                    if (novaPolozka.stav == PolozkaNaPase.Stav.NA_PASE) {
                        if (novaPolozka.zboziData.jeKusove()) {
                            if (simulator != null) {
                                simulator.pridejZboziNaUctenku(novaPolozka.zboziData, novaPolozka.pocetKusu);
                            }
                            int nahodneY = novaPolozka.getY() + sY(random.nextInt(101) - 50);
                            novaPolozka.nastavCil(odstavX(), nahodneY, PolozkaNaPase.Stav.JEDE_DO_ODSTAVNEHO_MISTA);
                        } else if (novaPolozka.zboziData.jeSkenovane()) {
                            if (scannerJeVolny()) {
                                novaPolozka.nastavCil(scannerX(), scannerY(), PolozkaNaPase.Stav.JEDE_NA_SCANNER);
                            } else {
                                if (simulator != null) simulator.vypisDoKonzole("Chyba: Scanner je momentálně obsazený!");
                            }
                        }
                    }
                }
            });

            aktivniPolozky.add(novaPolozka);
            add(novaPolozka);
            repaint();
            velikostNakupu--;

            if (velikostNakupu <= 0) {
                cekaNaDelitko = true;
            }
        }
    }

    private void vygenerujDelitko() {
        Zbozi delitkoData = new Zbozi("delitko_nakupu", -1, -1, 0, 0, 0, 1, 0, "delitko_nakupu", false);

        int vyskaDelitka = sY(REF_VELIKOST_POLOZKY * 2);
        int sirkaDelitka = sX(REF_VELIKOST_POLOZKY / 2);

        int startY = (getHeight() / 2) - (vyskaDelitka / 2);
        if(getHeight() == 0) startY = 40;

        PolozkaNaPase delitko = new PolozkaNaPase(delitkoData, -sirkaDelitka, startY, sirkaDelitka, vyskaDelitka, 1, aktualniSpawnovanyZakaznik, scaleX(), scaleY());

        delitko.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (delitko.idZakaznika != obsluhovanyZakaznik) return;
                if (simulator != null && simulator.cekaNaPlatbu()) return;

                if (delitko.stav == PolozkaNaPase.Stav.NA_PASE) {
                    if (!scannerJeVolny()) {
                        if (simulator != null) simulator.vypisDoKonzole("Chyba: Nejdřív dokonči zboží na scanneru!");
                        return;
                    }
                    if (delitko.getX() >= bodZastaveni()) {
                        aktivniPolozky.remove(delitko);
                        remove(delitko);
                        repaint();
                        if (simulator != null) {
                            simulator.zahajPlatbu();
                        }
                    } else {
                        if (simulator != null) {
                            simulator.vypisDoKonzole("Chyba: Dělítko ještě nedojelo ke scanneru!");
                        }
                    }
                }
            }
        });

        aktivniPolozky.add(delitko);
        add(delitko);
        repaint();

        cekaNaDelitko = false;
        delitkoJeNaPase = false;
        aktualniSpawnovanyZakaznik++;

        velikostNakupu = random.nextInt(5) + 1;
    }

    private void pohniSPolozkami() {
        if (pauza) {
            posledniTikNs = 0;
            if (pasGif != null) pasGif.beziPas(false);
            return;
        }
        double faktor = faktorCasu();

        boolean pasBezi = true;

        int bodZastaveni = bodZastaveni();
        for (PolozkaNaPase p : aktivniPolozky) {
            if (p.stav == PolozkaNaPase.Stav.NA_PASE && p.getX() >= bodZastaveni) {
                pasBezi = false;
                break;
            }
        }

        if (pasGif != null) {
            pasGif.beziPas(pasBezi);
        }

        boolean obsluhovanyCeka = false;
        for (PolozkaNaPase p : aktivniPolozky) {
            if (p.stav == PolozkaNaPase.Stav.NA_PASE
                    && p.idZakaznika == obsluhovanyZakaznik
                    && p.getX() >= bodZastaveni) {
                obsluhovanyCeka = true;
                break;
            }
        }
        if (obsluhovanyCeka) {
            trpelivostBezi = true;
            tikTrpelivosti();
        }

        boolean autoSken = (simulator != null) && simulator.maAutoSkenKusove();
        boolean platbaProbiha = (simulator != null) && simulator.cekaNaPlatbu();

        for (int i = 0; i < aktivniPolozky.size(); i++) {
            PolozkaNaPase p = aktivniPolozky.get(i);

            if (p.stav == PolozkaNaPase.Stav.NA_PASE) {
                if (autoSken && !platbaProbiha
                        && p.idZakaznika == obsluhovanyZakaznik
                        && p.zboziData.jeKusove()
                        && p.getX() >= bodZastaveni) {
                    if (simulator != null) {
                        simulator.pridejZboziNaUctenku(p.zboziData, p.pocetKusu);
                    }
                    int nahodneY = p.getY() + sY(random.nextInt(101) - 50);
                    p.nastavCil(odstavX(), nahodneY, PolozkaNaPase.Stav.JEDE_DO_ODSTAVNEHO_MISTA);
                    continue;
                }

                if (pasBezi) {
                    int limit = bodZastaveni;
                    if (i > 0) {
                        PolozkaNaPase predchozi = aktivniPolozky.get(i - 1);
                        if (predchozi.stav == PolozkaNaPase.Stav.NA_PASE) {
                            limit = predchozi.getX() - p.getWidth();
                        }
                    }

                    if (p.getX() < limit) {
                        double celkem = rychlostPosuvu() * faktor + p.zbytekPasu;
                        int cele = (int) Math.floor(celkem);
                        p.zbytekPasu = celkem - cele;
                        if (cele > 0) {
                            p.setLocation(Math.min(p.getX() + cele, limit), p.getY());
                        }
                    }
                }
            } else {
                animujKTargetu(p, faktor);
            }
        }
    }

    /**
     * Poměr skutečně uplynulého času k jednomu tiku časovače (16 ms). Pohyb se podle něj násobí,
     * takže rychlost nezávisí na tom, jak přesně Swing časovač tiká.
     */
    private double faktorCasu() {
        long ted = System.nanoTime();
        double faktor = 1.0;
        if (posledniTikNs != 0) {
            faktor = (ted - posledniTikNs) / (TIK_MS * 1_000_000.0);
            faktor = Math.max(0.25, Math.min(faktor, MAX_FAKTOR_CASU));
        }
        posledniTikNs = ted;
        return faktor;
    }

    private void animujKTargetu(PolozkaNaPase p, double faktor) {
        int dx = p.cilX - p.getX();
        int dy = p.cilY - p.getY();

        // Rychlost se škáluje zvlášť podle šířky a výšky, takže cesta trvá stejně dlouho na každé velikosti okna.
        double vx = RYCHLOST_ANIMACE * scaleX() * faktor;
        double vy = RYCHLOST_ANIMACE * scaleY() * faktor;

        int x = p.getX();
        int y = p.getY();
        if (Math.abs(dx) <= vx) {
            x = p.cilX;
            p.zbytekAnimaceX = 0;
        } else {
            double celkem = vx + p.zbytekAnimaceX;
            int cele = Math.min((int) Math.floor(celkem), Math.abs(dx));
            p.zbytekAnimaceX = celkem - cele;
            x += dx > 0 ? cele : -cele;
        }
        if (Math.abs(dy) <= vy) {
            y = p.cilY;
            p.zbytekAnimaceY = 0;
        } else {
            double celkem = vy + p.zbytekAnimaceY;
            int cele = Math.min((int) Math.floor(celkem), Math.abs(dy));
            p.zbytekAnimaceY = celkem - cele;
            y += dy > 0 ? cele : -cele;
        }
        if (x != p.getX() || y != p.getY()) p.setLocation(x, y);

        if (x == p.cilX && y == p.cilY) {
            if (p.stav == PolozkaNaPase.Stav.JEDE_NA_SCANNER) {
                p.stav = PolozkaNaPase.Stav.CEKA_NA_SCANNERU;
                SpravceZvuku.prehraj("move");
                if (simulator != null) {
                    simulator.zobrazVahu(p.vaha);
                    simulator.polozkaDojelaNaScanner(p.zboziData, p.pocetKusu, p.vaha);
                }
            } else if (p.stav == PolozkaNaPase.Stav.JEDE_DO_ODSTAVNEHO_MISTA) {
                p.stav = PolozkaNaPase.Stav.V_ODSTAVNEM_MISTE;
            }
        }
    }

    public void setTutorialRezim(boolean zapnuto) {
        this.tutorialRezim = zapnuto;
    }

    public void nastavVelikostNakupu(int pocet) {
        this.velikostNakupu = Math.max(1, pocet);
    }

    public Rectangle ohraniceniNaPase(boolean delitko) {
        PolozkaNaPase cil = null;
        for (PolozkaNaPase p : aktivniPolozky) {
            if (p.idZakaznika != obsluhovanyZakaznik || p.stav != PolozkaNaPase.Stav.NA_PASE) continue;
            if ((p.zboziData.id == -1) != delitko) continue;
            if (cil == null || p.getX() > cil.getX()) cil = p;
        }
        return cil == null ? null : cil.getBounds();
    }

    public boolean overAOdjedZeScanneru(int idZbozi, int zadanaHodnota) {
        for (PolozkaNaPase p : aktivniPolozky) {
            if (p.stav == PolozkaNaPase.Stav.CEKA_NA_SCANNERU && p.zboziData.id == idZbozi) {

                boolean jeSpravne = false;
                if (p.vaha > 0) {
                    jeSpravne = (p.vaha == zadanaHodnota);
                } else {
                    jeSpravne = (p.pocetKusu == zadanaHodnota);
                }

                if (jeSpravne) {
                    int nahodneY = p.getY() + sY(random.nextInt(101) - 50);
                    p.nastavCil(odstavX(), nahodneY, PolozkaNaPase.Stav.JEDE_DO_ODSTAVNEHO_MISTA);
                    SpravceZvuku.prehraj("move");
                    if (simulator != null) simulator.zobrazVahu(0);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean scannerJeVolny() {
        for (PolozkaNaPase p : aktivniPolozky) {
            if (p.stav == PolozkaNaPase.Stav.JEDE_NA_SCANNER || p.stav == PolozkaNaPase.Stav.CEKA_NA_SCANNERU) {
                return false;
            }
        }
        return true;
    }

    public void zpracujSpaceBar() {
        if (pauza) return;
        if (simulator != null && simulator.cekaNaPlatbu()) return;

        if (scannerJeVolny()) {
            PolozkaNaPase cil = null;
            for (PolozkaNaPase p : aktivniPolozky) {
                if (p.idZakaznika == obsluhovanyZakaznik
                        && p.stav == PolozkaNaPase.Stav.NA_PASE
                        && p.zboziData.jeSkenovane()) {
                    if (cil == null || p.getX() > cil.getX()) cil = p;
                }
            }
            if (cil != null) {
                cil.nastavCil(scannerX(), scannerY(), PolozkaNaPase.Stav.JEDE_NA_SCANNER);
                return;
            }
        }

        {
            PolozkaNaPase cil = null;
            for (PolozkaNaPase p : aktivniPolozky) {
                if (p.idZakaznika == obsluhovanyZakaznik
                        && p.stav == PolozkaNaPase.Stav.NA_PASE
                        && p.zboziData.jeKusove()) {
                    if (cil == null || p.getX() > cil.getX()) cil = p;
                }
            }
            if (cil != null) {
                if (simulator != null) simulator.pridejZboziNaUctenku(cil.zboziData, cil.pocetKusu);
                int nahodneY = cil.getY() + sY(random.nextInt(101) - 50);
                cil.nastavCil(odstavX(), nahodneY, PolozkaNaPase.Stav.JEDE_DO_ODSTAVNEHO_MISTA);
                return;
            }
        }

        for (PolozkaNaPase p : aktivniPolozky) {
            if (p.idZakaznika == obsluhovanyZakaznik
                    && p.stav == PolozkaNaPase.Stav.NA_PASE
                    && p.zboziData.id == -1) {
                if (!scannerJeVolny()) {
                    if (simulator != null) simulator.vypisDoKonzole("Chyba: Nejdřív dokonči zboží na scanneru!");
                    return;
                }
                if (p.getX() >= bodZastaveni()) {
                    aktivniPolozky.remove(p);
                    remove(p);
                    repaint();
                    if (simulator != null) simulator.zahajPlatbu();
                }
                return;
            }
        }
    }

    public void dokonciNakupAZacniNovy() {
        obsluhovanyZakaznik++;
        resetTrpelivost();
        List<PolozkaNaPase> keSmazani = new ArrayList<>();
        for (PolozkaNaPase p : aktivniPolozky) {
            if (p.stav == PolozkaNaPase.Stav.V_ODSTAVNEM_MISTE || p.stav == PolozkaNaPase.Stav.JEDE_DO_ODSTAVNEHO_MISTA) {
                keSmazani.add(p);
                remove(p);
            }
        }
        aktivniPolozky.removeAll(keSmazani);
        repaint();
    }

    public void pozastav() {
        pauza = true;
        if (spawnTimer != null) spawnTimer.stop();
        if (pasGif != null) pasGif.beziPas(false);
    }

    public void obnov() {
        if (!pauza) return;
        pauza = false;
        if (spawnTimer != null && !spawnTimer.isRunning()) spawnTimer.start();
    }

    public boolean jePauza() {
        return pauza;
    }
    public void aplikujVylepseniRychlosti(int uroven) {
        RYCHLOST_POSUVU = 2 + (uroven/2);
        RYCHLOST_ANIMACE = 8 + (uroven * 2);

        int novyDelay = 400 - (uroven * 50);
        if (spawnTimer != null) {
            spawnTimer.setDelay(novyDelay);
        }
    }
    public void vycistiVsechno() {
        if (pohybTimer != null) pohybTimer.stop();
        if (spawnTimer != null) spawnTimer.stop();
        for (PolozkaNaPase p : aktivniPolozky) {
            remove(p);
        }
        aktivniPolozky.clear();
        cekaNaDelitko = false;
        delitkoJeNaPase = false;
        aktualniSpawnovanyZakaznik = 1;
        obsluhovanyZakaznik = 1;
        pauza = false;
        trpelivostBezi = false;
        repaint();
    }
}