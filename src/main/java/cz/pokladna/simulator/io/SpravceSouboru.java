package cz.pokladna.simulator.io;

import cz.pokladna.simulator.model.Obtiznost;
import cz.pokladna.simulator.model.PlanSmen;
import cz.pokladna.simulator.model.ProfilZakaznika;
import cz.pokladna.simulator.model.StavHry;
import cz.pokladna.simulator.model.TypZbozi;
import cz.pokladna.simulator.model.UlozenaHra;
import cz.pokladna.simulator.model.Zbozi;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class SpravceSouboru {

    public static final String STAV_PRAZDNY = "Prázdná pozice";
    public static final String STAV_CHYBA = "Chyba při čtení";

    private static final File SLOZKA_ULOZENYCH_HER = new File("ulozeneHry");

    private static final String STARA_SLOZKA = "src/main/resources/ulozeneHry/";

    public static final int MAX_DELKA_JMENA = 30;

    public static String ocistiJmeno(String jmeno) {
        if (jmeno == null) return "Obchod";
        String vysledek = jmeno.replaceAll("[\";:\\r\\n]", "").trim();
        if (vysledek.length() > MAX_DELKA_JMENA) {
            vysledek = vysledek.substring(0, MAX_DELKA_JMENA).trim();
        }
        return vysledek.isEmpty() ? "Obchod" : vysledek;
    }

    private static File souborProSlot(int slot) {
        return new File(SLOZKA_ULOZENYCH_HER, "ulozenaHra" + slot + ".txt");
    }

    public static UlozenaHra nactiUlozenouHru(int slot) {
        File novy = souborProSlot(slot);
        if (novy.exists() && novy.length() > 0) {
            return nactiUlozeneHryZeSouboru(novy.getPath());
        }
        return nactiUlozeneHryZeSouboru(STARA_SLOZKA + "ulozenaHra" + slot + ".txt");
    }

    public static UlozenaHra nactiUlozeneHryZeSouboru(String cesta) {
        File soubor = new File(cesta);
        if (!soubor.exists() || soubor.length() == 0) {
            return new UlozenaHra(STAV_PRAZDNY, 0, 0, "00000", "obchod_theme", new ArrayList<>(List.of("obchod_theme")));
        }

        String jmenoObchodu = "Neznámé";
        int penize = 0;
        int xp = 0;
        String vylepseni = "00000";
        String vybranaHudba = "obchod_theme";
        List<String> odemcenaHudba = new ArrayList<>();
        int celkemObslouzeno = 0;
        int nejlepsiKombo = 0;
        int nejlepsiTrzbaSmeny = 0;
        int celkemVydelano = 0;
        int cisloSmeny = 1;
        Obtiznost obtiznost = Obtiznost.VYCHOZI;
        int trzbaSmeny = 0;
        int cilSmeny = 0;
        int zakazniciSmeny = 0;
        int spokojeniSmeny = 0;
        int nastvaniSmeny = 0;
        int chybySmeny = 0;
        int nejlepsiKomboSmeny = 0;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(soubor), StandardCharsets.UTF_8))) {
            String radek;
            while ((radek = br.readLine()) != null) {
                if (radek.trim().isEmpty()) continue;
                if (radek.contains(":")) {
                    String hodnota = radek.substring(radek.indexOf(":") + 1).replace(";", "").trim();

                    if (hodnota.startsWith("\"") && hodnota.endsWith("\"")) {
                        hodnota = hodnota.substring(1, hodnota.length() - 1);
                    }

                    try {
                        if (radek.startsWith("Jmeno")) {
                            jmenoObchodu = hodnota;
                        } else if (radek.startsWith("Penize")) {
                            penize = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("XP")) {
                            xp = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("Vylepseni")) {
                            vylepseni = hodnota;
                        } else if (radek.startsWith("OdemceneZbozi")) {
                            // Starší uložené hry: zboží se už nekupuje, dostupnost řídí smeny.txt. Řádek ignorujeme.
                        } else if (radek.startsWith("VybranaHudba")) {
                            vybranaHudba = hodnota;
                        } else if (radek.startsWith("OdemcenaHudba")) {
                            String[] hudby = hodnota.split(",");
                            for (String h : hudby) {
                                if (!h.trim().isEmpty()) odemcenaHudba.add(h.trim());
                            }
                        } else if (radek.startsWith("CelkemObslouzeno")) {
                            celkemObslouzeno = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("NejlepsiKomboSmeny")) {
                            nejlepsiKomboSmeny = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("ZakazniciSmeny")) {
                            zakazniciSmeny = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("SpokojeniSmeny")) {
                            spokojeniSmeny = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("NastvaniSmeny")) {
                            nastvaniSmeny = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("ChybySmeny")) {
                            chybySmeny = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("NejlepsiKombo")) {
                            nejlepsiKombo = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("NejlepsiTrzbaSmeny")) {
                            nejlepsiTrzbaSmeny = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("CelkemVydelano")) {
                            celkemVydelano = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("CisloSmeny")) {
                            cisloSmeny = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("Obtiznost")) {
                            obtiznost = Obtiznost.zTextu(hodnota);
                        } else if (radek.startsWith("TrzbaSmeny")) {
                            trzbaSmeny = Integer.parseInt(hodnota);
                        } else if (radek.startsWith("CilSmeny")) {
                            cilSmeny = Integer.parseInt(hodnota);
                        }
                    } catch (NumberFormatException e) {
                        System.err.println("Přeskakuji poškozený řádek v uložené hře (" + cesta + "): " + radek);
                    }
                }
            }
            UlozenaHra vysledek = new UlozenaHra(jmenoObchodu, penize, xp, vylepseni, vybranaHudba, odemcenaHudba);
            vysledek.celkemObslouzeno = celkemObslouzeno;
            vysledek.nejlepsiKombo = nejlepsiKombo;
            vysledek.nejlepsiTrzbaSmeny = nejlepsiTrzbaSmeny;
            vysledek.celkemVydelano = celkemVydelano;
            vysledek.cisloSmeny = cisloSmeny;
            vysledek.obtiznost = obtiznost;
            vysledek.trzbaSmeny = trzbaSmeny;
            vysledek.cilSmeny = cilSmeny;
            vysledek.zakazniciSmeny = zakazniciSmeny;
            vysledek.spokojeniSmeny = spokojeniSmeny;
            vysledek.nastvaniSmeny = nastvaniSmeny;
            vysledek.chybySmeny = chybySmeny;
            vysledek.nejlepsiKomboSmeny = nejlepsiKomboSmeny;
            return vysledek;
        } catch (IOException e) {
            System.err.println("Chyba při čtení uložené hry (" + cesta + "): " + e.getMessage());
            return new UlozenaHra(STAV_CHYBA, 0, 0, "00000", "obchod_theme", null);
        }
    }

    public static void ulozHruDoSouboru(int slot, String jmeno, String penize, int xp, String vylepseni, String vybranaHudba, List<String> odemcenaHudba, Obtiznost obtiznost) {
        ulozHruDoSouboru(slot, jmeno, penize, xp, vylepseni, vybranaHudba, odemcenaHudba,
                0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, obtiznost);
    }

    public static void ulozHruDoSouboru(int slot, String jmeno, String penize, int xp, String vylepseni,
                                        String vybranaHudba, List<String> odemcenaHudba,
                                        int celkemObslouzeno, int nejlepsiKombo, int nejlepsiTrzbaSmeny,
                                        int celkemVydelano, int cisloSmeny, int trzbaSmeny, int cilSmeny,
                                        int zakazniciSmeny, int spokojeniSmeny, int nastvaniSmeny,
                                        int chybySmeny, int nejlepsiKomboSmeny, Obtiznost obtiznost) {
        if (obtiznost == null) obtiznost = Obtiznost.VYCHOZI;
        if (!SLOZKA_ULOZENYCH_HER.exists() && !SLOZKA_ULOZENYCH_HER.mkdirs()) {
            System.err.println("Nepodařilo se vytvořit složku pro uložené hry: " + SLOZKA_ULOZENYCH_HER.getAbsolutePath());
            return;
        }
        File soubor = souborProSlot(slot);
        try (PrintWriter writer = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(soubor), StandardCharsets.UTF_8))) {
            writer.println("Jmeno: \"" + ocistiJmeno(jmeno) + "\";");
            writer.println("Penize: " + penize + ";");
            writer.println("Obtiznost: " + obtiznost.name() + ";");
            writer.println("XP: " + xp + ";");
            writer.println("Vylepseni: " + vylepseni + ";");

            writer.println("VybranaHudba: " + vybranaHudba + ";");

            String odemcenaHudbaText = (odemcenaHudba == null) ? "" : String.join(",", odemcenaHudba);
            writer.println("OdemcenaHudba: " + odemcenaHudbaText + ";");

            writer.println("CelkemObslouzeno: " + celkemObslouzeno + ";");
            writer.println("NejlepsiKombo: " + nejlepsiKombo + ";");
            writer.println("NejlepsiTrzbaSmeny: " + nejlepsiTrzbaSmeny + ";");
            writer.println("CelkemVydelano: " + celkemVydelano + ";");
            writer.println("CisloSmeny: " + cisloSmeny + ";");
            writer.println("TrzbaSmeny: " + trzbaSmeny + ";");
            writer.println("CilSmeny: " + cilSmeny + ";");
            writer.println("ZakazniciSmeny: " + zakazniciSmeny + ";");
            writer.println("SpokojeniSmeny: " + spokojeniSmeny + ";");
            writer.println("NastvaniSmeny: " + nastvaniSmeny + ";");
            writer.println("ChybySmeny: " + chybySmeny + ";");
            writer.println("NejlepsiKomboSmeny: " + nejlepsiKomboSmeny + ";");

            System.out.println("Hra uložena do slotu: " + slot);
        } catch (IOException ex) {
            System.err.println("Chyba při ukládání hry do slotu " + slot + ": " + ex.getMessage());
        }
    }

    public static Map<Integer, ProfilZakaznika> nactiProfilyZakazniku() {
        File diskovyOverride = new File("src/main/resources/zakaznici/zakaznici.txt");
        if (diskovyOverride.exists() && diskovyOverride.length() > 0) {
            return nactiProfilyZeStreamu(() -> new FileInputStream(diskovyOverride), diskovyOverride.getPath());
        }
        InputStream is = SpravceSouboru.class.getResourceAsStream("/zakaznici/zakaznici.txt");
        if (is == null) {
            System.err.println("Soubor zakaznici/zakaznici.txt nebyl nalezen, zákazníci budou bez profilu.");
            return new HashMap<>();
        }
        return nactiProfilyZeStreamu(() -> is, "classpath:/zakaznici/zakaznici.txt");
    }

    private static Map<Integer, ProfilZakaznika> nactiProfilyZeStreamu(DodavatelStreamu dodavatel, String popisZdroje) {
        Map<Integer, ProfilZakaznika> profily = new HashMap<>();
        Map<Integer, Map<Integer, String>> texty = new HashMap<>();
        Map<Integer, Map<Integer, String>> podminky = new HashMap<>();
        ProfilZakaznika aktualni = null;
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(dodavatel.otevri(), StandardCharsets.UTF_8))) {
            String radek;
            while ((radek = br.readLine()) != null) {
                radek = radek.replace("\uFEFF", "").trim();
                if (radek.isEmpty() || radek.startsWith("#")) continue;

                if (radek.startsWith("[") && radek.endsWith("]")) {
                    try {
                        int id = Integer.parseInt(radek.substring(1, radek.length() - 1).trim());
                        aktualni = new ProfilZakaznika(id);
                        profily.put(id, aktualni);
                    } catch (NumberFormatException e) {
                        System.err.println("Neplatné číslo zákazníka (" + popisZdroje + "): " + radek);
                        aktualni = null;
                    }
                    continue;
                }

                int rovnitko = radek.indexOf('=');
                if (aktualni == null || rovnitko < 0) continue;
                String klic = radek.substring(0, rovnitko).trim().toLowerCase();
                String hodnota = radek.substring(rovnitko + 1).trim();

                if (klic.equals("jmeno")) {
                    aktualni.jmeno = hodnota;
                } else if (klic.equals("prijmeni")) {
                    aktualni.prijmeni = hodnota;
                } else if (klic.equals("datumnarozeni")) {
                    aktualni.datumNarozeni = hodnota;
                } else if (klic.equals("dospely")) {
                    aktualni.dospely = Boolean.parseBoolean(hodnota);
                } else if (klic.equals("preferovanenakupy")) {
                    for (String id : hodnota.split(",")) {
                        if (id.trim().isEmpty()) continue;
                        try {
                            aktualni.preferovaneNakupy.add(Integer.parseInt(id.trim()));
                        } catch (NumberFormatException e) {
                            System.err.println("Neplatné ID zboží u zákazníka " + aktualni.id + ": " + id.trim());
                        }
                    }
                } else {
                    java.util.regex.Matcher m = KLIC_KONVERZACE.matcher(klic);
                    if (m.matches()) {
                        int cislo = m.group(1).isEmpty() ? 1000 + texty.computeIfAbsent(aktualni.id, k -> new TreeMap<>()).size()
                                : Integer.parseInt(m.group(1));
                        if (m.group(2) != null) {
                            podminky.computeIfAbsent(aktualni.id, k -> new HashMap<>()).put(cislo, hodnota);
                        } else {
                            texty.computeIfAbsent(aktualni.id, k -> new TreeMap<>()).put(cislo, hodnota);
                        }
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Chyba při čtení zákazníků (" + popisZdroje + "): " + e.getMessage());
        }

        for (Map.Entry<Integer, ProfilZakaznika> e : profily.entrySet()) {
            Map<Integer, String> textyZakaznika = texty.get(e.getKey());
            if (textyZakaznika == null) continue;
            Map<Integer, String> podminkyZakaznika = podminky.getOrDefault(e.getKey(), new HashMap<>());
            for (Map.Entry<Integer, String> k : textyZakaznika.entrySet()) {
                String podminka = podminkyZakaznika.get(k.getKey());
                if (podminka == null || podminka.isBlank()) {
                    e.getValue().pridejKonverzaci(k.getValue());
                    continue;
                }
                try {
                    String[] casti = podminka.split(":", 2);
                    StavHry.Vylepseni vylepseni = StavHry.Vylepseni.valueOf(casti[0].trim().toUpperCase());
                    int uroven = casti.length > 1 ? Integer.parseInt(casti[1].trim()) : 1;
                    e.getValue().pridejKonverzaci(k.getValue(), vylepseni, uroven);
                } catch (IllegalArgumentException ex) {
                    System.err.println("Neplatné vylepšení u konverzace " + k.getKey() + " zákazníka "
                            + e.getKey() + ": " + podminka + " (konverzace se přeskočí)");
                }
            }
        }
        return profily;
    }

    private static final java.util.regex.Pattern KLIC_KONVERZACE =
            java.util.regex.Pattern.compile("konverzace(\\d*)(_vylepseni)?");

    /**
     * Načte plán směn (smeny.txt): které zboží je v jaké směně k dispozici a speciální směny.
     * Nejdřív se zkouší soubor na disku (src/main/resources/smeny.txt), pak classpath.
     * Když chybí, použije se výchozí plán (jen rohlík).
     */
    public static PlanSmen nactiPlanSmen() {
        File diskovyOverride = new File("src/main/resources/smeny.txt");
        try {
            if (diskovyOverride.exists() && diskovyOverride.length() > 0) {
                return nactiPlanSmenZeStreamu(new FileInputStream(diskovyOverride), diskovyOverride.getPath());
            }
            InputStream is = SpravceSouboru.class.getResourceAsStream("/smeny.txt");
            if (is != null) {
                return nactiPlanSmenZeStreamu(is, "classpath:/smeny.txt");
            }
        } catch (IOException e) {
            System.err.println("Chyba při čtení smeny.txt: " + e.getMessage());
        }
        System.err.println("Soubor smeny.txt nebyl nalezen, použije se výchozí plán (jen rohlík).");
        return PlanSmen.vychozi();
    }

    private static PlanSmen nactiPlanSmenZeStreamu(InputStream is, String popisZdroje) throws IOException {
        List<String> radky = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String radek;
            while ((radek = br.readLine()) != null) radky.add(radek);
        }
        PlanSmen plan = PlanSmen.zRadku(radky);
        System.out.println("Načten plán směn ze zdroje: " + popisZdroje);
        return plan;
    }

    public static List<Zbozi> nactiZbozi() {
        File diskovyOverride = new File("src/main/resources/zbozi.txt");
        if (diskovyOverride.exists() && diskovyOverride.length() > 0) {
            return nactiZboziZeStreamu(() -> new FileInputStream(diskovyOverride), diskovyOverride.getPath());
        }
        return nactiZboziZClasspath();
    }

    private static List<Zbozi> nactiZboziZClasspath() {
        InputStream is = SpravceSouboru.class.getResourceAsStream("/zbozi.txt");
        if (is == null) {
            throw new IllegalStateException("Nenačetlo se zboží: soubor zbozi.txt nebyl nalezen na disku ani v classpath.");
        }
        return nactiZboziZeStreamu(() -> is, "classpath:/zbozi.txt");
    }

    private interface DodavatelStreamu {
        InputStream otevri() throws IOException;
    }

    private static List<Zbozi> nactiZboziZeStreamu(DodavatelStreamu dodavatel, String popisZdroje) {
        List<Zbozi> zboziVsechny = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(dodavatel.otevri(), StandardCharsets.UTF_8))) {
            String radek;
            while ((radek = br.readLine()) != null) {
                if (radek.trim().isEmpty()) continue;
                if (radek.contains(";")) {
                    String[] slova = radek.split(";");
                    if (slova.length >= 9) {
                        int typ = Integer.parseInt(slova[2].trim());
                        int cena = (int) Math.round(Integer.parseInt(slova[3].trim()) * TypZbozi.nasobicCeny(typ));
                        boolean kontrolaVeku = slova.length >= 10 && Boolean.parseBoolean(slova[9].trim());
                        Zbozi zbozi = new Zbozi(
                                slova[0].trim(),
                                Integer.parseInt(slova[1].trim()),
                                typ,
                                cena,
                                Integer.parseInt(slova[4].trim()),
                                Integer.parseInt(slova[5].trim()),
                                Integer.parseInt(slova[6].trim()),
                                Integer.parseInt(slova[7].trim()),
                                slova[8].trim(),
                                kontrolaVeku
                        );
                        zboziVsechny.add(zbozi);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Chyba při čtení zboží (" + popisZdroje + "): " + e.getMessage());
        }

        if (zboziVsechny.isEmpty()) {
            System.out.println("Seznam zboží je prázdný, žádné platné řádky nebyly nalezeny.");
        } else {
            System.out.println("Načteno " + zboziVsechny.size() + " položek zboží ze zdroje: " + popisZdroje);
        }

        return zboziVsechny;
    }
}
