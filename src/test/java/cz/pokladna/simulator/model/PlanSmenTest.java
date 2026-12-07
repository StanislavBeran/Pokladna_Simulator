package cz.pokladna.simulator.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlanSmenTest {

    private static final List<String> PLAN = List.of(
            "# komentář",
            "[1]",
            "pridat=16",
            "[2]",
            "pridat=5, 14",
            "[3]",
            "pridat=26,5",
            "[4]",
            "nazev=Jen sýr",
            "pridat=28",
            "jen=29",
            "cil=0,5"
    );

    @Test
    void zboziSePridavaPostupneAZustavaVDalsichSmenach() {
        PlanSmen plan = PlanSmen.zRadku(PLAN);
        assertEquals(List.of(16), plan.dostupneZbozi(1));
        assertEquals(List.of(16, 5, 14), plan.dostupneZbozi(2));
        assertEquals(List.of(16, 5, 14, 26), plan.dostupneZbozi(3));
    }

    @Test
    void smenaBezBlokuPouzijeNabidkuPosledniDefinovaneSmeny() {
        PlanSmen plan = PlanSmen.zRadku(PLAN);
        assertEquals(List.of(16, 5, 14, 26, 28), plan.dostupneZbozi(50));
    }

    @Test
    void specialniSmenaOmeziNabidkuJenNaTutoSmenu() {
        PlanSmen plan = PlanSmen.zRadku(PLAN);
        assertTrue(plan.jeOmezenaNaVybraneZbozi(4));
        assertEquals(List.of(29), plan.dostupneZbozi(4));
        assertEquals("Jen sýr", plan.getNazev(4));
        assertEquals(0.5, plan.getNasobicCile(4), 1e-9);

        assertFalse(plan.jeOmezenaNaVybraneZbozi(5));
        assertTrue(plan.dostupneZbozi(5).contains(28));
        assertEquals(1.0, plan.getNasobicCile(5), 1e-9);
    }

    @Test
    void noveZboziNeobsahujeUzDostupne() {
        PlanSmen plan = PlanSmen.zRadku(PLAN);
        assertEquals(List.of(26), plan.noveZbozi(3));
        assertEquals(List.of(5, 14), plan.noveZbozi(2));
        assertTrue(plan.noveZbozi(10).isEmpty());
    }

    @Test
    void prazdnyNeboPoskozenyPlanDavaVychoziZbozi() {
        assertEquals(List.of(PlanSmen.VYCHOZI_ZBOZI_ID), PlanSmen.vychozi().dostupneZbozi(7));
        PlanSmen plan = PlanSmen.zRadku(List.of("[x]", "pridat=1", "nesmysl", "[2]", "pridat=a,3", "cil=-1"));
        assertEquals(List.of(3), plan.dostupneZbozi(2));
        assertEquals(1.0, plan.getNasobicCile(2), 1e-9);
        assertEquals(List.of(PlanSmen.VYCHOZI_ZBOZI_ID), plan.dostupneZbozi(1));
    }

    @Test
    void zakazniciSePlatiOdSmenyDalAJenVariantaJenProJednu() {
        PlanSmen plan = PlanSmen.zRadku(List.of(
                "[1]", "pridat=16",
                "[3]", "zakaznici=1:70, 2:30%",
                "[5]", "zakaznici_jen=2:100",
                "[7]", "zakaznici="));
        assertTrue(plan.vahyZakazniku(1).isEmpty());
        assertTrue(plan.vahyZakazniku(2).isEmpty());

        assertEquals(java.util.Map.of(1, 70.0, 2, 30.0), plan.vahyZakazniku(3));
        assertEquals(java.util.Map.of(1, 70.0, 2, 30.0), plan.vahyZakazniku(4));

        assertEquals(java.util.Map.of(2, 100.0), plan.vahyZakazniku(5));
        assertEquals(java.util.Map.of(1, 70.0, 2, 30.0), plan.vahyZakazniku(6));

        assertTrue(plan.vahyZakazniku(7).isEmpty());
        assertTrue(plan.vahyZakazniku(20).isEmpty());
    }

    @Test
    void konverzaceSePodminenyVylepsenimOdemknouAzPoKoupi() {
        ProfilZakaznika p = new ProfilZakaznika(1);
        p.pridejKonverzaci("vždy");
        p.pridejKonverzaci("karta", StavHry.Vylepseni.PLATBA_KARTOU, 1);
        p.pridejKonverzaci("rychlý pás", StavHry.Vylepseni.RYCHLOST_PASU, 2);

        StavHry s = new StavHry();
        assertEquals(List.of("vždy"), p.dostupneKonverzace(s::getUrovenVylepseni));

        s.zvysUrovenVylepseni(StavHry.Vylepseni.PLATBA_KARTOU);
        assertEquals(List.of("vždy", "karta"), p.dostupneKonverzace(s::getUrovenVylepseni));

        s.zvysUrovenVylepseni(StavHry.Vylepseni.RYCHLOST_PASU);
        assertEquals(List.of("vždy", "karta"), p.dostupneKonverzace(s::getUrovenVylepseni));
        s.zvysUrovenVylepseni(StavHry.Vylepseni.RYCHLOST_PASU);
        assertEquals(List.of("vždy", "karta", "rychlý pás"), p.dostupneKonverzace(s::getUrovenVylepseni));
    }

    @Test
    void neplatneVahyZakazniku_seZPlanuPreskoci() {
        PlanSmen plan = PlanSmen.zRadku(List.of("[1]", "zakaznici=1:abc,2,3:-5,0:10,4:25"));
        assertEquals(java.util.Map.of(4, 25.0), plan.vahyZakazniku(1));
    }

    @Test
    void dodanyPlanSmenObsahujeKazdeZboziPravejednouAPrvniSmenuSRohlikem() throws Exception {
        List<String> radky;
        try (java.io.InputStream is = PlanSmenTest.class.getResourceAsStream("/smeny.txt")) {
            assertNotNull(is, "smeny.txt musí být v resources");
            radky = new java.io.BufferedReader(new java.io.InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8))
                    .lines().collect(java.util.stream.Collectors.toList());
        }
        PlanSmen plan = PlanSmen.zRadku(radky);
        assertEquals(List.of(16), plan.dostupneZbozi(1));

        List<Integer> zbozi = new java.util.ArrayList<>();
        try (java.io.InputStream is = PlanSmenTest.class.getResourceAsStream("/zbozi.txt")) {
            new java.io.BufferedReader(new java.io.InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8))
                    .lines().filter(r -> r.contains(";"))
                    .forEach(r -> zbozi.add(Integer.parseInt(r.split(";")[1].trim())));
        }
        List<Integer> naposledy = plan.dostupneZbozi(1000);
        assertEquals(new java.util.TreeSet<>(zbozi), new java.util.TreeSet<>(naposledy));
        assertEquals(zbozi.size(), naposledy.size());
        assertTrue(zbozi.containsAll(plan.vsechnaZminenaId()), "v plánu je ID, které není ve zbozi.txt");
    }
}
