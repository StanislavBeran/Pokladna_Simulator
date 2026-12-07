package cz.pokladna.simulator.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StavHryTest {

    @Test
    void levelZacinaNaJedneARosteSXp() {
        StavHry s = new StavHry();
        assertEquals(1, s.getLevel());

        s.setCelkoveXp(100);
        assertEquals(2, s.getLevel());
        assertEquals(0, s.getXpDoDalsihoLevelu());

        s.setCelkoveXp(250);
        assertEquals(3, s.getLevel());
        assertEquals(50, s.getXpDoDalsihoLevelu());
    }

    @Test
    void bezPlanuJeDostupnyJenRohlik() {
        StavHry s = new StavHry();
        assertEquals(java.util.List.of(PlanSmen.VYCHOZI_ZBOZI_ID), s.getOdemceneZbozi());
    }

    @Test
    void zboziSeMeniSCislemSmenyPodlePlanu() {
        StavHry s = new StavHry();
        s.setPlanSmen(PlanSmen.zRadku(java.util.List.of("[1]", "pridat=16", "[2]", "pridat=5,14")));
        assertEquals(java.util.List.of(16), s.getOdemceneZbozi());

        s.setCisloSmeny(2);
        assertEquals(java.util.List.of(16, 5, 14), s.getOdemceneZbozi());
    }

    @Test
    void uzavreniSmenyOdemkneZboziDalsiSmeny() {
        StavHry s = new StavHry();
        s.setPlanSmen(PlanSmen.zRadku(java.util.List.of("[1]", "pridat=16", "[2]", "pridat=5")));
        s.zahajNovouSmenu();
        assertFalse(s.getOdemceneZbozi().contains(5));

        s.uzavriSmenu();
        assertEquals(2, s.getCisloSmeny());
        assertTrue(s.getOdemceneZbozi().contains(5));
    }

    @Test
    void specialniSmenaMaPoloviniCileZPlanu() {
        StavHry s = new StavHry();
        s.setCisloSmeny(5);
        s.zahajNovouSmenu();
        int bezUpravy = s.getCilSmeny();

        s.setPlanSmen(PlanSmen.zRadku(java.util.List.of("[5]", "jen=16", "cil=0.5")));
        s.zahajNovouSmenu();
        assertEquals(Math.round(bezUpravy * 0.5), s.getCilSmeny());
    }

    @Test
    void koupeHudbyStrhneCenuAPridaJi() {
        StavHry s = new StavHry();
        s.setPenize(1000);

        assertEquals(StavHry.KoupeneHudby.KOUPENO, s.zkusKoupitHudbu("pisnicka", 600));
        assertEquals(400, s.getPenize());
        assertTrue(s.getOdemcenaHudba().contains("pisnicka"));

        assertEquals(StavHry.KoupeneHudby.VLASTNI, s.zkusKoupitHudbu("pisnicka", 600));
        assertEquals(400, s.getPenize());
    }

    @Test
    void koupeHudbyPriNedostatkuPenezNeprojde() {
        StavHry s = new StavHry();
        s.setPenize(100);

        assertEquals(StavHry.KoupeneHudby.NEDOSTATEK_PENEZ, s.zkusKoupitHudbu("drahapisen", 600));
        assertEquals(100, s.getPenize());
        assertFalse(s.getOdemcenaHudba().contains("drahapisen"));
    }

    @Test
    void rychlostPasuRosteAZastaviSeNaMaximu() {
        StavHry s = new StavHry();
        assertEquals(0, s.getUrovenRychlostiPasu());

        for (int ocekavana = 1; ocekavana <= 4; ocekavana++) {
            assertEquals(ocekavana, s.zvysUrovenRychlostiPasu());
        }
        assertEquals(-1, s.zvysUrovenRychlostiPasu());
        assertEquals(4, s.getUrovenRychlostiPasu());
    }

    @Test
    void prepinatelneVylepseniMaMaximumJedna() {
        StavHry s = new StavHry();
        assertFalse(s.maAutoSkenKusove());

        assertEquals(1, s.zvysUrovenVylepseni(StavHry.Vylepseni.AUTO_SKEN_KUSOVE));
        assertTrue(s.maAutoSkenKusove());

        assertEquals(-1, s.zvysUrovenVylepseni(StavHry.Vylepseni.AUTO_SKEN_KUSOVE));
    }

    @Test
    void nasobiceOdmenATrpelivostiRostouSUrovni() {
        StavHry s = new StavHry();
        assertEquals(1.0, s.getNasobicOdmen(), 1e-9);
        assertEquals(1.0, s.getNasobicTrpelivosti(), 1e-9);

        s.zvysUrovenVylepseni(StavHry.Vylepseni.BONUS_ODMEN);
        s.zvysUrovenVylepseni(StavHry.Vylepseni.TRPELIVOST);

        assertEquals(1.15, s.getNasobicOdmen(), 1e-9);
        assertEquals(1.30, s.getNasobicTrpelivosti(), 1e-9);
    }

    @Test
    void setVylepseniNormalizujeDelkuAVstup() {
        StavHry s = new StavHry();
        s.setVylepseni("4x");
        assertEquals(StavHry.POCET_VYLEPSENI, s.getVylepseni().length());
        assertEquals(4, s.getUrovenRychlostiPasu());
    }
    
    @Test
    void komboRosteANasobicSeStropuje() {
        StavHry s = new StavHry();
        assertEquals(1.0, s.getNasobicKomba(), 1e-9);

        s.zvysKombo(); // serie 1 -> násobič stále 1.0
        assertEquals(1.0, s.getNasobicKomba(), 1e-9);

        s.zvysKombo(); // serie 2 -> 1.1
        assertEquals(1.1, s.getNasobicKomba(), 1e-9);

        for (int i = 0; i < 50; i++) s.zvysKombo();
        assertEquals(2.0, s.getNasobicKomba(), 1e-9); // strop
        assertTrue(s.getNejlepsiKombo() >= s.getKomboSerie());
    }

    @Test
    void vynulovaniKombaNesnizujeRekord() {
        StavHry s = new StavHry();
        s.zvysKombo();
        s.zvysKombo();
        s.zvysKombo();
        int rekord = s.getNejlepsiKombo();
        assertEquals(3, rekord);

        s.vynulujKombo();
        assertEquals(0, s.getKomboSerie());
        assertEquals(rekord, s.getNejlepsiKombo());
    }

    @Test
    void cilSmenyRosteSCislemSmenyALevelem() {
        int cil1 = StavHry.vypoctiCilSmeny(1, 1);
        int cil2 = StavHry.vypoctiCilSmeny(2, 1);
        int cilVyssiLevel = StavHry.vypoctiCilSmeny(1, 5);

        assertTrue(cil2 > cil1);
        assertTrue(cilVyssiLevel > cil1);
        assertTrue(cil1 > 0);
    }

    @Test
    void prvniSmenaMaTretinovyCilOprotiPuvodnimu() {
        assertEquals(200, StavHry.vypoctiCilSmeny(1, 1));
    }

    @Test
    void smenyOdDruheMajiPolovicniCilOprotiPuvodnimu() {
        // Původní cíl 2. směny byl 850, 10. směny 2850 a 20. směny 5350 (level 1).
        assertEquals(425, StavHry.vypoctiCilSmeny(2, 1));
        assertEquals(1425, StavHry.vypoctiCilSmeny(10, 1));
        assertEquals(2675, StavHry.vypoctiCilSmeny(20, 1));
        for (int smena = 2; smena <= 100; smena++) {
            int puvodni = Math.max(500, 600 + (smena - 1) * 250);
            assertTrue(StavHry.vypoctiCilSmeny(smena, 1) <= puvodni / 2 + 1,
                    "směna " + smena + " musí být nejméně o 50 % kratší");
        }
    }

    @Test
    void novaHraZacinaSNulouPenez() {
        assertEquals(0, new StavHry().getPenize());
    }

    @Test
    void zaevidovaniNakupuDetekujeSplneniCile() {
        StavHry s = new StavHry();
        s.setCisloSmeny(1);
        s.zahajNovouSmenu();
        int cil = s.getCilSmeny();
        assertTrue(cil > 0);
        assertFalse(s.jeCilSmenySplnen());

        boolean splnenoHned = s.zaevidujNakup(cil - 1);
        assertFalse(splnenoHned);
        assertFalse(s.jeCilSmenySplnen());

        boolean splneno = s.zaevidujNakup(10);
        assertTrue(splneno);
        assertTrue(s.jeCilSmenySplnen());

        assertFalse(s.zaevidujNakup(100));
    }

    @Test
    void zaevidovaniNakupuAktualizujeStatistiky() {
        StavHry s = new StavHry();
        s.zahajNovouSmenu();

        s.zaevidujNakup(300);
        s.zaevidujNakup(200);

        assertEquals(2, s.getCelkemObslouzeno());
        assertEquals(0, s.getCelkemVydelano());
        assertEquals(0, s.getPenize());
        assertEquals(500, s.getTrzbaSmeny());
        assertEquals(500, s.getNejlepsiTrzbaSmeny());
    }

    @Test
    void penizeSeVyplatiAzNaKonciSmeny() {
        StavHry s = new StavHry();
        s.zahajNovouSmenu();
        s.zaevidujZakaznikaSmeny(true, false);
        s.zaevidujNakup(1000);

        SouhrnSmeny souhrn = s.uzavriSmenu();

        assertEquals(3, souhrn.hvezdy);
        assertEquals(StavHry.vypoctiVyplatu(1000, 3, 1.0), souhrn.vyplata);
        assertEquals(3000, souhrn.vyplata);
        assertEquals(3000, s.getPenize());
        assertEquals(3000, s.getCelkemVydelano());
        assertEquals(2, s.getCisloSmeny());
        assertEquals(0, s.getTrzbaSmeny());
    }

    @Test
    void datumSmenyZacinaPrvnimLednem2026() {
        assertEquals(java.time.LocalDate.of(2026, 1, 1), StavHry.datumSmeny(1));
        assertEquals(java.time.LocalDate.of(2026, 2, 1), StavHry.datumSmeny(32));
    }

    @Test
    void obcankaVyhodnotiVekPlatnostAFotku() {
        java.time.LocalDate dnes = java.time.LocalDate.of(2026, 1, 1);
        ObcanskyPrukaz ok = new ObcanskyPrukaz("A", "B", "1", java.time.LocalDate.of(2008, 1, 1),
                java.time.LocalDate.of(2026, 1, 1), true);
        assertTrue(ok.smiKoupit(dnes));
        assertFalse(new ObcanskyPrukaz("A", "B", "1", java.time.LocalDate.of(2008, 1, 2),
                java.time.LocalDate.of(2030, 1, 1), true).smiKoupit(dnes));
        assertFalse(new ObcanskyPrukaz("A", "B", "1", java.time.LocalDate.of(2001, 1, 1),
                java.time.LocalDate.of(2025, 12, 31), true).smiKoupit(dnes));
        assertFalse(new ObcanskyPrukaz("A", "B", "1", java.time.LocalDate.of(2001, 1, 1),
                java.time.LocalDate.of(2030, 1, 1), false).smiKoupit(dnes));
    }

    @Test
    void datumyDokladuJsouZhrubaZOsmdesatiProcentSpravne() {
        java.util.Random r = new java.util.Random(7);
        java.time.LocalDate dnes = StavHry.datumSmeny(5);
        int platneObcanky = 0, platneKarty = 0, pocet = 4000;
        for (int i = 0; i < pocet; i++) {
            ObcanskyPrukaz p = ObcanskyPrukaz.vygeneruj("A", "B", false, dnes, r);
            if (p.jeDospely(dnes) && p.jePlatny(dnes)) platneObcanky++;
            if (VernostniKarta.vygeneruj(dnes, r).jePlatna(dnes)) platneKarty++;
            assertTrue(p.datumNarozeni.getYear() >= 2000 && p.datumNarozeni.getYear() <= 2012);
            assertTrue(p.platnost.getYear() >= 2018 && p.platnost.getYear() <= 2030);
        }
        assertEquals(0.8, platneObcanky / (double) pocet, 0.03);
        assertEquals(0.8, platneKarty / (double) pocet, 0.03);
    }

    @Test
    void spatnaKontrolaStrhneCtvrtinuTrzby() {
        StavHry s = new StavHry();
        s.zahajNovouSmenu();
        s.zaevidujNakup(400);
        assertEquals(100, s.strhniZTrzbySmeny(s.getSrazkaZaSpatnouKontrolu()));
        assertEquals(300, s.getTrzbaSmeny());
    }

    @Test
    void obtiznostMeniSrazkuTrpelivostACilSmeny() {
        StavHry s = new StavHry();
        assertEquals(Obtiznost.NORMALNI, s.getObtiznost());
        int cilNormalni = StavHry.vypoctiCilSmeny(1, 1);

        s.setObtiznost(Obtiznost.TEZKA);
        assertEquals(0.40, s.getSrazkaZaSpatnouKontrolu(), 1e-9);
        assertEquals(0.75, s.getNasobicTrpelivosti(), 1e-9);
        s.zahajNovouSmenu();
        assertTrue(s.getCilSmeny() > cilNormalni);

        s.setObtiznost(Obtiznost.LEHKA);
        assertEquals(0.15, s.getSrazkaZaSpatnouKontrolu(), 1e-9);
        assertEquals(1.25, s.getNasobicTrpelivosti(), 1e-9);
        s.zahajNovouSmenu();
        assertTrue(s.getCilSmeny() < cilNormalni);
    }

    @Test
    void obtiznostZTextuPouzijeNormalniPriNeznameHodnote() {
        assertEquals(Obtiznost.TEZKA, Obtiznost.zTextu("TEZKA"));
        assertEquals(Obtiznost.NORMALNI, Obtiznost.zTextu(null));
        assertEquals(Obtiznost.NORMALNI, Obtiznost.zTextu("nesmysl"));
    }

    @Test
    void platbaKartouSeOdemykaVylepsenim() {
        StavHry s = new StavHry();
        assertFalse(s.maPlatbuKartou());
        assertEquals(1, s.zvysUrovenVylepseni(StavHry.Vylepseni.PLATBA_KARTOU));
        assertTrue(s.maPlatbuKartou());
    }

    @Test
    void obnovRozehranouSmenuZachovaTrzbuACil() {
        StavHry s = new StavHry();
        s.setCisloSmeny(3);

        s.obnovRozehranouSmenu(450, 1700);

        assertEquals(450, s.getTrzbaSmeny());
        assertEquals(1700, s.getCilSmeny());
        assertFalse(s.jeCilSmenySplnen());
    }

    @Test
    void obnovRozehranouSmenuDopocitaChybejiciCil() {
        StavHry s = new StavHry();
        s.setCisloSmeny(2);

        s.obnovRozehranouSmenu(100, 0);

        assertEquals(StavHry.vypoctiCilSmeny(2, s.getLevel()), s.getCilSmeny());
        assertEquals(100, s.getTrzbaSmeny());
    }

    @Test
    void obnovRozehranouSmenuNepustiZapornouTrzbu() {
        StavHry s = new StavHry();
        s.obnovRozehranouSmenu(-50, 900);
        assertEquals(0, s.getTrzbaSmeny());
    }
}
