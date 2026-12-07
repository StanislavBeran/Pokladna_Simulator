package cz.pokladna.simulator.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Plán směn načtený z textového souboru (smeny.txt).
 * <p>
 * Určuje, jaké zboží je k dispozici v dané směně. Zboží se přidává postupně:
 * každá směna může zboží {@code pridat} a to pak zůstává k dispozici i v dalších směnách.
 * Speciální směna může pomocí {@code jen} omezit nabídku jen na vybrané zboží
 * (jen pro tu jednu směnu, ostatní směny tím nejsou dotčené) a pomocí {@code cil}
 * upravit cíl tržby.
 * <p>
 * Formát souboru:
 * <pre>
 * # komentář
 * [20]
 * nazev=Eidamová směna
 * pridat=34,63
 * jen=29
 * cil=1.0
 * zakaznici=1:70,2:30
 * zakaznici_jen=2:100
 * </pre>
 */
public class PlanSmen {

    public static final int VYCHOZI_ZBOZI_ID = 16;

    private static final class Smena {
        String nazev;
        final List<Integer> pridat = new ArrayList<>();
        List<Integer> jen;
        double nasobicCile = 1.0;
        /** Váhy zákazníků od této směny dál. null = neuvedeno, prázdná mapa = všichni stejně. */
        Map<Integer, Double> zakaznici;
        /** Váhy zákazníků jen pro tuto jednu směnu (má přednost před zakaznici). */
        Map<Integer, Double> zakazniciJen;
    }

    private final TreeMap<Integer, Smena> smeny = new TreeMap<>();

    /** Plán bez konfigurace: ve všech směnách je jen výchozí zboží. */
    public static PlanSmen vychozi() {
        return new PlanSmen();
    }

    /** Naparsuje řádky konfiguračního souboru. Neplatné řádky přeskočí a vypíše varování. */
    public static PlanSmen zRadku(List<String> radky) {
        PlanSmen plan = new PlanSmen();
        Smena aktualni = null;
        int cisloRadku = 0;
        for (String surovy : radky) {
            cisloRadku++;
            String radek = surovy.replace("\uFEFF", "").trim();
            if (radek.isEmpty() || radek.startsWith("#")) continue;

            if (radek.startsWith("[") && radek.endsWith("]")) {
                try {
                    int cislo = Integer.parseInt(radek.substring(1, radek.length() - 1).trim());
                    if (cislo < 1) throw new NumberFormatException("číslo směny musí být alespoň 1");
                    aktualni = plan.smeny.computeIfAbsent(cislo, k -> new Smena());
                } catch (NumberFormatException e) {
                    System.err.println("smeny.txt, řádek " + cisloRadku + ": neplatné číslo směny: " + radek);
                    aktualni = null;
                }
                continue;
            }

            int rovnitko = radek.indexOf('=');
            if (aktualni == null || rovnitko < 0) {
                System.err.println("smeny.txt, řádek " + cisloRadku + ": přeskakuji: " + radek);
                continue;
            }
            String klic = radek.substring(0, rovnitko).trim().toLowerCase();
            String hodnota = radek.substring(rovnitko + 1).trim();

            switch (klic) {
                case "nazev":
                    aktualni.nazev = hodnota.isEmpty() ? null : hodnota;
                    break;
                case "pridat":
                    aktualni.pridat.addAll(parsujId(hodnota, cisloRadku));
                    break;
                case "jen":
                    List<Integer> jen = parsujId(hodnota, cisloRadku);
                    aktualni.jen = jen.isEmpty() ? null : jen;
                    break;
                case "zakaznici":
                    aktualni.zakaznici = parsujVahy(hodnota, cisloRadku);
                    break;
                case "zakaznici_jen":
                    aktualni.zakazniciJen = parsujVahy(hodnota, cisloRadku);
                    break;
                case "cil":
                    try {
                        double nasobic = Double.parseDouble(hodnota.replace(',', '.'));
                        if (nasobic > 0) aktualni.nasobicCile = nasobic;
                        else System.err.println("smeny.txt, řádek " + cisloRadku + ": cil musí být kladný");
                    } catch (NumberFormatException e) {
                        System.err.println("smeny.txt, řádek " + cisloRadku + ": neplatný cil: " + hodnota);
                    }
                    break;
                default:
                    System.err.println("smeny.txt, řádek " + cisloRadku + ": neznámý klíč: " + klic);
            }
        }
        return plan;
    }

    private static List<Integer> parsujId(String text, int cisloRadku) {
        List<Integer> ids = new ArrayList<>();
        for (String cast : text.split(",")) {
            String id = cast.trim();
            if (id.isEmpty()) continue;
            try {
                ids.add(Integer.parseInt(id));
            } catch (NumberFormatException e) {
                System.err.println("smeny.txt, řádek " + cisloRadku + ": neplatné ID zboží: " + id);
            }
        }
        return ids;
    }

    /** Naparsuje "ID:procenta,ID:procenta". Neplatné položky přeskočí. */
    private static Map<Integer, Double> parsujVahy(String text, int cisloRadku) {
        Map<Integer, Double> vahy = new LinkedHashMap<>();
        for (String cast : text.split(",")) {
            String polozka = cast.trim();
            if (polozka.isEmpty()) continue;
            int dvojtecka = polozka.indexOf(':');
            if (dvojtecka < 0) {
                System.err.println("smeny.txt, řádek " + cisloRadku + ": zákazník musí mít tvar ID:procenta: " + polozka);
                continue;
            }
            try {
                int id = Integer.parseInt(polozka.substring(0, dvojtecka).trim());
                String procenta = polozka.substring(dvojtecka + 1).replace("%", "").replace(',', '.').trim();
                double vaha = Double.parseDouble(procenta);
                if (id < 1 || vaha <= 0) throw new NumberFormatException("ID i procenta musí být kladné");
                vahy.merge(id, vaha, Double::sum);
            } catch (NumberFormatException e) {
                System.err.println("smeny.txt, řádek " + cisloRadku + ": neplatný zákazník: " + polozka);
            }
        }
        return vahy;
    }

    /**
     * Váhy zákazníků pro danou směnu (klíč = číslo zákazníka ze zakaznici.txt, hodnota = procenta).
     * Prázdná mapa znamená, že se zákazníci vybírají mezi všemi stejně.
     * Pořadí: zakaznici_jen v dané směně, jinak poslední zakaznici z této nebo dřívější směny.
     */
    public Map<Integer, Double> vahyZakazniku(int cisloSmeny) {
        Smena tato = smeny.get(cisloSmeny);
        if (tato != null && tato.zakazniciJen != null && !tato.zakazniciJen.isEmpty()) {
            return Collections.unmodifiableMap(tato.zakazniciJen);
        }
        for (Smena s : smeny.headMap(cisloSmeny, true).descendingMap().values()) {
            if (s.zakaznici != null) return Collections.unmodifiableMap(s.zakaznici);
        }
        return Collections.emptyMap();
    }

    /** ID zboží, které je k dispozici v dané směně. Nikdy není prázdné. */
    public List<Integer> dostupneZbozi(int cisloSmeny) {
        Smena smena = smeny.get(cisloSmeny);
        if (smena != null && smena.jen != null) {
            return Collections.unmodifiableList(new ArrayList<>(smena.jen));
        }
        Set<Integer> vsechny = new LinkedHashSet<>();
        for (Smena s : smeny.headMap(cisloSmeny, true).values()) {
            vsechny.addAll(s.pridat);
        }
        if (vsechny.isEmpty()) vsechny.add(VYCHOZI_ZBOZI_ID);
        return Collections.unmodifiableList(new ArrayList<>(vsechny));
    }

    /** ID zboží, které se poprvé objeví v dané směně (a nebylo v žádné dřívější). */
    public List<Integer> noveZbozi(int cisloSmeny) {
        Smena smena = smeny.get(cisloSmeny);
        if (smena == null) return Collections.emptyList();
        Set<Integer> drive = new LinkedHashSet<>();
        for (Smena s : smeny.headMap(cisloSmeny, false).values()) {
            drive.addAll(s.pridat);
        }
        List<Integer> nove = new ArrayList<>();
        for (int id : smena.pridat) {
            if (!drive.contains(id) && !nove.contains(id)) nove.add(id);
        }
        return nove;
    }

    /** Je směna omezená jen na vybrané zboží (speciální směna)? */
    public boolean jeOmezenaNaVybraneZbozi(int cisloSmeny) {
        Smena smena = smeny.get(cisloSmeny);
        return smena != null && smena.jen != null;
    }

    /** Název speciální směny, nebo null. */
    public String getNazev(int cisloSmeny) {
        Smena smena = smeny.get(cisloSmeny);
        return smena == null ? null : smena.nazev;
    }

    /** Násobič cíle tržby v dané směně (výchozí 1.0). */
    public double getNasobicCile(int cisloSmeny) {
        Smena smena = smeny.get(cisloSmeny);
        return smena == null ? 1.0 : smena.nasobicCile;
    }

    /** Všechna ID zboží zmíněná kdekoliv v plánu (pro kontrolu proti zbozi.txt). */
    public Set<Integer> vsechnaZminenaId() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Map.Entry<Integer, Smena> e : smeny.entrySet()) {
            ids.addAll(e.getValue().pridat);
            if (e.getValue().jen != null) ids.addAll(e.getValue().jen);
        }
        return ids;
    }
}
