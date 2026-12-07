package cz.pokladna.simulator.io;

import cz.pokladna.simulator.model.ProfilZakaznika;
import cz.pokladna.simulator.model.StavHry;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SpravceSouboruTest {

    @Test
    void zakazniciMajiKonverzaceOdemykaneVylepsenimZeSouboru() {
        Map<Integer, ProfilZakaznika> profily = SpravceSouboru.nactiProfilyZakazniku();
        ProfilZakaznika karel = profily.get(1);
        assertNotNull(karel);

        StavHry s = new StavHry();
        assertEquals(1, karel.dostupneKonverzace(s::getUrovenVylepseni).size());

        s.zvysUrovenVylepseni(StavHry.Vylepseni.PLATBA_KARTOU);
        assertEquals(2, karel.dostupneKonverzace(s::getUrovenVylepseni).size());
        assertTrue(karel.dostupneKonverzace(s::getUrovenVylepseni).get(1).contains("kartou"));
    }
}
