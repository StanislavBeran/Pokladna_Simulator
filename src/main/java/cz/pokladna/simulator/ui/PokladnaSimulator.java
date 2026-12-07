package cz.pokladna.simulator.ui;

import cz.pokladna.simulator.model.*;
import cz.pokladna.simulator.io.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public class PokladnaSimulator extends JPanel {
    private Menu hlavniOkno;
    private JLayeredPane vrstvy;
    private Menu.BackgroundPanel bgPanel;
    private JLabel settingsLabel;

    List<Zbozi> zboziList = new ArrayList<>();

    private PokladnaObrazovka panelObrazovky;
    private PenizePanel panelPenez;
    private TutorialPruvodce tutorial;
    private KonecSmenyOkno konecSmeny;
    private ZakaznikPanel zakaznikPanel;
    private boolean vypinacObrazovky = true;
    private NotifikacniBanner notifikacniBanner;
    private SmenaLista smenaLista;
    private VracenePenize panelVracenychPenez;
    private HerniMenu herniMenu;
    private ObchodMenu obchodMenu;
    private DatumPanel datumPanel;
    private KontrolaDokladuOkno kontrolaDokladu;
    private NapovedaKliknuti napovedaTerminalu;
    private InteraktivniZona terminal;

    private static final String NAZEV_TERMINALU = "Platební terminál";
    private final java.util.Random nahoda = new java.util.Random();
    private final java.util.Map<Integer, Integer> zakazniciPodleCisla = new java.util.HashMap<>();
    private int priplatekZaDospele = 0;
    private double nasobicTrzbyNakupu = 1.0;

    private JPanel fullscreenOverlay;
    private boolean isFullscreen = false;
    private final int FS_W = 1230;
    private final int FS_H = 667;

    private List<InteraktivniZona> hotspoty = new ArrayList<>();

    private final int SCREEN_X = 466;
    private final int SCREEN_Y = 95;
    private final int SCREEN_W = 420;
    private final int SCREEN_H = 218;

    private static final int ZAKAZNIK_PRAVY_X = 1268;
    private static final int ZAKAZNIK_LEVY_MIN_X = 918;
    private static final int ZAKAZNIK_Y = 18;
    private static final int ZAKAZNIK_VYSKA = 295;

    private AnimovanyGif pasGif;
    private final int PAS_X = 0;
    private final int PAS_Y = 362;
    private final int PAS_W = 596;
    private final int PAS_H = 191;

    private static final String iconPath = "/nastaveni.png";
    private static final String backgroundPath = "/pokladna.png";

    private SpravcePasu spravcePasu;

    private boolean cekaNaPlatbu = false;
    private boolean platbaKartou = false;
    private int cenaNakupu = 0;
    private int castkaVratit = 0;
    private int castkaVraceno = 0;

    private final StavHry stav = new StavHry();

    private static final int XP_DELITEL_CENY = 5;      // část ceny zboží převedená na XP
    private static final int XP_ZA_KUSOVE_ZBOZI = 1;   // bonus za zboží prodávané na kusy (typ 0)
    private static final int XP_ZA_VAZENE_ZBOZI = 5;   // bonus za zboží z kategorií 1-4
    private static final int XP_BONUS_ZA_VAHU = 15;    // bonus za zboží, které se váží
    private static final int XP_ZA_UROVEN_ODEMKNUTI = 10;
    private static final int XP_FINALNI_DELITEL = 4;   // zmírnění celkového zisku XP
    private static final int XP_MINIMUM = 5;           // minimální XP za jakýkoli nákup

    private static final double PRAH_SPOKOJENOSTI_KOMBO = 0.6; // nad = kombo roste
    private static final double PRAH_NASTVANI = 0.3;           // pod = kombo se ruší
    private static final double SANCE_PLATBY_KARTOU = 0.5;

    public PokladnaSimulator(Menu okno) {
        this.hlavniOkno = okno;
        setLayout(new BorderLayout());
        vrstvy = new JLayeredPane();
        zboziList = SpravceSouboru.nactiZbozi();
        stav.setPlanSmen(SpravceSouboru.nactiPlanSmen());
        try {
            bgPanel = okno.new BackgroundPanel(backgroundPath);
            vrstvy.add(bgPanel, JLayeredPane.DEFAULT_LAYER);
            pasGif = new AnimovanyGif("/pas.gif");
            vrstvy.add(pasGif, Integer.valueOf(2));

            spravcePasu = new SpravcePasu(zboziList, pasGif, this);
            vrstvy.add(spravcePasu, Integer.valueOf(3));

            panelPenez = new PenizePanel();
            vrstvy.add(panelPenez, Integer.valueOf(5));

            zakaznikPanel = new ZakaznikPanel(() -> spravcePasu != null ? spravcePasu.getPomerTrpelivosti() : 1.0);
            zakaznikPanel.setZdrojVylepseni(stav::getUrovenVylepseni);
            vrstvy.add(zakaznikPanel, Integer.valueOf(5));


            datumPanel = new DatumPanel(stav::getDatumSmeny);
            vrstvy.add(datumPanel, Integer.valueOf(5));

            kontrolaDokladu = new KontrolaDokladuOkno(() -> zakaznikPanel != null && zakaznikPanel.isVisible()
                    ? zakaznikPanel.getBounds() : null);
            vrstvy.add(kontrolaDokladu, Integer.valueOf(6));

            napovedaTerminalu = new NapovedaKliknuti();
            vrstvy.add(napovedaTerminalu, Integer.valueOf(6));

            notifikacniBanner = new NotifikacniBanner();
            vrstvy.add(notifikacniBanner, Integer.valueOf(10));

            smenaLista = new SmenaLista();
            vrstvy.add(smenaLista, Integer.valueOf(5));

            panelVracenychPenez = new VracenePenize();
            vrstvy.add(panelVracenychPenez, Integer.valueOf(4));

            herniMenu = new HerniMenu(this, hlavniOkno);
            herniMenu.setVisible(false);
            vrstvy.add(herniMenu, Integer.valueOf(8));

            obchodMenu = new ObchodMenu(this);
            obchodMenu.setVisible(false);
            vrstvy.add(obchodMenu, Integer.valueOf(9));

            konecSmeny = new KonecSmenyOkno();
            vrstvy.add(konecSmeny, Integer.valueOf(11));

            tutorial = new TutorialPruvodce(vytvorCileTutorialu(), () -> {
                if (spravcePasu != null) spravcePasu.setTutorialRezim(false);
            });
            vrstvy.add(tutorial, Integer.valueOf(7));

            ImageIcon settingsIcon = new ImageIcon(getClass().getResource(iconPath));
            Image scaledImg = settingsIcon.getImage().getScaledInstance(60, 60, Image.SCALE_SMOOTH);
            settingsLabel = new JLabel(new ImageIcon(scaledImg));
            settingsLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            settingsLabel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (herniMenu != null) {
                        herniMenu.setVisible(true);
                    }
                }
            });
            vrstvy.add(settingsLabel, JLayeredPane.PALETTE_LAYER);

            panelObrazovky = new PokladnaObrazovka(false, zboziList, this::toggleFullscreen, this, TypZbozi.KATEGORIE_VSE, "", "", new ArrayList<>());
            vrstvy.add(panelObrazovky, Integer.valueOf(4));

            terminal = new InteraktivniZona(745, 476, 41, 72, NAZEV_TERMINALU, this);
            terminal.setVisible(false);
            hotspoty.add(terminal);
            hotspoty.add(new InteraktivniZona(800, 330, 20, 20, "vypínač", true, this));

            hotspoty.add(new InteraktivniZona(532, 580, 38, 72, "100 Kč", this));
            hotspoty.add(new InteraktivniZona(576, 580, 38, 72, "200 Kč", this));
            hotspoty.add(new InteraktivniZona(617, 580, 38, 72, "500 Kč", this));
            hotspoty.add(new InteraktivniZona(661, 580, 38, 72, "1000 Kč", this));
            hotspoty.add(new InteraktivniZona(702, 580, 38, 72, "2000 Kč", this));
            hotspoty.add(new InteraktivniZona(742, 580, 38, 72, "5000 Kč", this));

            hotspoty.add(new InteraktivniZona(533, 661, 36, 36, "1 Kč", true, this));
            hotspoty.add(new InteraktivniZona(576, 661, 36, 36, "2 Kč", true, this));
            hotspoty.add(new InteraktivniZona(617, 661, 36, 36, "5 Kč", true, this));
            hotspoty.add(new InteraktivniZona(661, 661, 36, 36, "10 Kč", true, this));
            hotspoty.add(new InteraktivniZona(703, 661, 36, 36, "20 Kč", true, this));
            hotspoty.add(new InteraktivniZona(745, 661, 36, 36, "50 Kč", true, this));

            for (InteraktivniZona zona : hotspoty) {
                vrstvy.add(zona, Integer.valueOf(1));
            }

        } catch (Exception e) {
            System.err.println("Chyba při načítání prvků: " + e.getMessage());
            setBackground(Color.DARK_GRAY);
        }

        this.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                aktualizujRozmery();
            }
        });

        add(vrstvy, BorderLayout.CENTER);
    }

    public boolean dispatchKlavesa(java.awt.event.KeyEvent e) {
        if (e.getKeyCode() != java.awt.event.KeyEvent.VK_SPACE) return false;
        if (panelObrazovky != null && panelObrazovky.piseDoVyhledavani()) return false;

        if (e.getID() == java.awt.event.KeyEvent.KEY_PRESSED) {
            if (panelObrazovky == null || !panelObrazovky.isVisible()) return false;
            if (konecSmeny != null && konecSmeny.isVisible()) return true;
            if (kontrolaDokladu != null && kontrolaDokladu.isVisible()) return true;
            if (herniMenu != null && herniMenu.isVisible()) return false;
            if (obchodMenu != null && obchodMenu.isVisible()) return false;
            if (potvrdTutorial()) return true;
            if (spravcePasu != null) spravcePasu.zpracujSpaceBar();
        }
        return true;
    }

    public void registrujKlavesy(javax.swing.JRootPane rootPane) {
        Object[][] mapovani = {
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_0, 0), '0' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_1, 0), '1' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_2, 0), '2' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_3, 0), '3' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_4, 0), '4' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_5, 0), '5' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_6, 0), '6' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_7, 0), '7' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_8, 0), '8' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_9, 0), '9' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD0, 0), '0' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD1, 0), '1' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD2, 0), '2' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD3, 0), '3' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD4, 0), '4' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD5, 0), '5' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD6, 0), '6' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD7, 0), '7' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD8, 0), '8' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_NUMPAD9, 0), '9' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_MULTIPLY, 0), '*' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_8, java.awt.event.InputEvent.SHIFT_DOWN_MASK), '*' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_COMMA, 0), ',' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_PERIOD, 0), ',' },
            { KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_DECIMAL, 0), ',' },
        };

        for (Object[] par : mapovani) {
            KeyStroke ks = (KeyStroke) par[0];
            char znak = (char) par[1];
            String akce = "gl_" + ks.toString();
            rootPane.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(ks, akce);
            rootPane.getActionMap().put(akce, new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (panelObrazovky != null && panelObrazovky.isVisible())
                        panelObrazovky.zpracujGlobalniKlavesu(znak);
                }
            });
        }

        for (KeyStroke ks : new KeyStroke[]{
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_BACK_SPACE, 0),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_DELETE, 0) }) {
            String akce = "gl_" + ks.toString();
            rootPane.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(ks, akce);
            rootPane.getActionMap().put(akce, new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (panelObrazovky != null && panelObrazovky.isVisible())
                        panelObrazovky.zpracujGlobalniKlavesu('\b');
                }
            });
        }

        for (KeyStroke ks : new KeyStroke[]{
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ENTER, 0),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ENTER, 0) }) {
            rootPane.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(ks, "gl_enter");
            rootPane.getActionMap().put("gl_enter", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (panelObrazovky != null && panelObrazovky.isVisible())
                        panelObrazovky.zpracujGlobalniKlavesu('\n');
                }
            });
        }

        rootPane.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_SPACE, 0), "gl_space");
        rootPane.getActionMap().put("gl_space", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (spravcePasu != null) spravcePasu.zpracujSpaceBar();
            }
        });
    }

    private void aktualizujRozmery() {
        int w = getWidth();
        int h = getHeight();
        vrstvy.setBounds(0, 0, w, h);

        if (bgPanel != null) bgPanel.setBounds(0, 0, w, h);
        if (settingsLabel != null) {
            settingsLabel.setBounds(w - 80, h - 80, 60, 60);
        }
        if (pasGif != null) {
            double scaleW = Rozmery.scaleX(getWidth());
            double scaleH = Rozmery.scaleY(getHeight());
            int scaledX = (int)(PAS_X * scaleW);
            int scaledY = (int)(PAS_Y * scaleH);
            int scaledW = (int)(PAS_W * scaleW);
            int scaledH = (int)(PAS_H * scaleH);
            pasGif.setBounds(scaledX, scaledY, scaledW, scaledH);
            if (spravcePasu != null) {
                spravcePasu.setBounds(scaledX, scaledY, (int)(Rozmery.REF_SIRKA * scaleW), scaledH);
            }

        }

        double scaleW = Rozmery.scaleX(w);
        double scaleH = Rozmery.scaleY(h);

        if (isFullscreen && fullscreenOverlay != null) {
            int fw = (int)(FS_W * scaleW);
            int fh = (int)(FS_H * scaleH);
            fullscreenOverlay.setBounds((w - fw) / 2, (h - fh) / 2, fw, fh);
            panelObrazovky.setBounds(0, 0, fw, fh);
        } else if (panelObrazovky != null) {
            panelObrazovky.setBounds((int)(SCREEN_X * scaleW), (int)(SCREEN_Y * scaleH),
                    (int)(SCREEN_W * scaleW), (int)(SCREEN_H * scaleH));
        }
        int vyskaHud = (int) (42 * scaleH);
        int horniOkraj = (int) (16 * scaleH);
        if (panelPenez != null) {
            panelPenez.setBounds((int) (20 * scaleW), horniOkraj, (int) (230 * scaleW), vyskaHud);
            if (datumPanel != null) {
                datumPanel.setBounds((int) (20 * scaleW), horniOkraj + vyskaHud + (int) (6 * scaleH),
                        (int) (170 * scaleW), (int) (30 * scaleH));
            }
        }
        if (smenaLista != null) {
            int sirka = (int) (540 * scaleW);
            smenaLista.setBounds((w - sirka) / 2, horniOkraj, sirka, vyskaHud);
        }
        if (zakaznikPanel != null) {
            int pravyX = (int) (ZAKAZNIK_PRAVY_X * scaleW);
            int maxSirka = pravyX - (int) (ZAKAZNIK_LEVY_MIN_X * scaleW);
            int vyskaKarty = (int) (ZAKAZNIK_VYSKA * scaleH);
            int sirkaKarty = (int) Math.round(vyskaKarty * ZakaznikPanel.POMER_STRAN);
            if (sirkaKarty > maxSirka) {
                sirkaKarty = maxSirka;
                vyskaKarty = (int) Math.round(sirkaKarty / ZakaznikPanel.POMER_STRAN);
            }
            zakaznikPanel.setBounds(pravyX - sirkaKarty, (int) (ZAKAZNIK_Y * scaleH), sirkaKarty, vyskaKarty);
        }
        if (kontrolaDokladu != null) kontrolaDokladu.setBounds(0, 0, w, h);
        if (napovedaTerminalu != null) napovedaTerminalu.setBounds(0, 0, w, h);
        if (notifikacniBanner != null) {
            notifikacniBanner.setBounds(0, 0, w, h);
            if (panelObrazovky != null) {
                int sx = (int)(SCREEN_X * scaleW);
                int sy = (int)(SCREEN_Y * scaleH);
                int sw = (int)(SCREEN_W * scaleW);
                notifikacniBanner.nastavPoziciPokladny(sx, sy, sw);
            }
        }
        if (panelVracenychPenez != null) {
            panelVracenychPenez.setBounds((int)(1120 * scaleW), (int)(320 * scaleH), (int)(150 * scaleW), (int)(150 * scaleH));
        }
        if (herniMenu != null) {
            herniMenu.setBounds(0, 0, w, h);
        }
        if (obchodMenu != null) {
            obchodMenu.setBounds(0, 0, w, h);
        }
        if (konecSmeny != null) {
            konecSmeny.setBounds(0, 0, w, h);
        }
        for (InteraktivniZona zona : hotspoty) {
            zona.aktualizujPozici(scaleW, scaleH);
        }
        if (tutorial != null) {
            tutorial.setBounds(0, 0, w, h);
        }
        revalidate();
        repaint();
    }
    public void pridejZboziNaUctenku(Zbozi z, int mnozstvi) {
        if (panelObrazovky != null) {
            panelObrazovky.pridejPolozkuNaUctenku(z, mnozstvi);
        }
    }
    public boolean overZboziZeScanneru(int id, int mnozstvi) {
        if (spravcePasu != null) {
            boolean spravne = spravcePasu.overAOdjedZeScanneru(id, mnozstvi);
            if (spravne && tutorial != null) tutorial.kodPotvrzen();
            return spravne;
        }
        return false;
    }

    public void polozkaDojelaNaScanner(Zbozi z, int pocetKusu, int vaha) {
        if (tutorial != null) tutorial.polozkaNaScanneru(z, pocetKusu, vaha);
    }
    private void toggleFullscreen() {
        int ulozenaKategorie = panelObrazovky.getAktualniKategorie();
        String ulozeneHledani = panelObrazovky.getHledanyText();
        String ulozenyNumpad = panelObrazovky.getNumpadText();
        List<Zbozi> ulozenaUctenka = panelObrazovky.getPolozkyNaUctence();

        isFullscreen = !isFullscreen;

        if (isFullscreen) {
            vrstvy.remove(panelObrazovky);
            panelObrazovky = new PokladnaObrazovka(true, zboziList, this::toggleFullscreen, this, ulozenaKategorie, ulozeneHledani, ulozenyNumpad, ulozenaUctenka);
            if (fullscreenOverlay == null) {
                fullscreenOverlay = new JPanel(new BorderLayout());
                fullscreenOverlay.setOpaque(false);
            }
            fullscreenOverlay.removeAll();
            fullscreenOverlay.add(panelObrazovky, BorderLayout.CENTER);

            vrstvy.add(fullscreenOverlay, JLayeredPane.DRAG_LAYER);
            fullscreenOverlay.setVisible(true);
        } else {
            if (fullscreenOverlay != null) {
                fullscreenOverlay.remove(panelObrazovky);
                vrstvy.remove(fullscreenOverlay);
                fullscreenOverlay.setVisible(false);
            }
            panelObrazovky = new PokladnaObrazovka(false, zboziList, this::toggleFullscreen, this,
                    ulozenaKategorie, ulozeneHledani, ulozenyNumpad, ulozenaUctenka);
            vrstvy.add(panelObrazovky, Integer.valueOf(3));
        }

        panelObrazovky.setVisible(vypinacObrazovky);
        aktualizujRozmery();
    }

    public void prepniVypinac() {
        vypinacObrazovky = !vypinacObrazovky;
        if (panelObrazovky != null) {
            panelObrazovky.setVisible(vypinacObrazovky);
        }
    }
    public void spustSimulaci() {
        if (spravcePasu != null) {
            spravcePasu.odstartujPas();
        }
        ukazObsluhovanehoZakaznika();
    }

    private int indexZakaznika(int cisloZakaznika) {
        if (zakaznikPanel == null) return -1;
        return zakazniciPodleCisla.computeIfAbsent(cisloZakaznika,
                c -> zakaznikPanel.nahodnyIndexPodleVah(stav.getPlanSmen().vahyZakazniku(stav.getCisloSmeny()),
                        zakazniciPodleCisla.getOrDefault(c - 1, -1)));
    }

    public List<Integer> getPreferovaneZbozi(int cisloZakaznika) {
        int index = indexZakaznika(cisloZakaznika);
        if (index < 0) return new ArrayList<>();
        return zakaznikPanel.getProfil(index).preferovaneNakupy;
    }

    private void ukazObsluhovanehoZakaznika() {
        if (zakaznikPanel == null || spravcePasu == null) return;
        int cislo = spravcePasu.getObsluhovanyZakaznik();
        zakazniciPodleCisla.keySet().removeIf(c -> c < cislo - 1);
        zakaznikPanel.novyZakaznik(indexZakaznika(cislo));
    }

    public void nactiPenize(int penize) {
        stav.setPenize(penize);
        if (panelPenez != null) {
            panelPenez.setPenize(penize);
        }
    }
    public String getJmenoObchodu(){
        return stav.getJmenoObchodu();
    }
    public void nactiXp(int celkoveXp) {
        stav.setCelkoveXp(celkoveXp);
    }
    public void nactiVylepseni(String vylepseni) {
        stav.setVylepseni(vylepseni);
        aplikujVsechnaVylepseni();
    }
    /** Obnoví seznam zboží v pokladně podle plánu směn (po změně čísla směny). */
    private void obnovDostupneZbozi() {
        if (panelObrazovky != null) {
            panelObrazovky.obnovSeznamZbozi();
        }
    }
    public void zahajTutorial() {
        if (tutorial == null) return;
        if (spravcePasu != null) spravcePasu.setTutorialRezim(true);
        tutorial.spust();
    }

    private TutorialPruvodce.Cile vytvorCileTutorialu() {
        return new TutorialPruvodce.Cile() {
            @Override public Rectangle smenaLista() { return naTutorial(smenaLista); }
            @Override public Rectangle penize() { return naTutorial(panelPenez); }
            @Override public Rectangle obrazovkaPokladny() { return naTutorial(panelObrazovky); }

            @Override public Rectangle platidla() {
                Rectangle spolecny = null;
                for (InteraktivniZona zona : hotspoty) {
                    if (!zona.getNazev().endsWith("Kč")) continue;
                    Rectangle r = naTutorial(zona);
                    if (r == null) continue;
                    spolecny = (spolecny == null) ? r : spolecny.union(r);
                }
                return spolecny;
            }

            @Override public Rectangle polozkaNaPase() { return ohraniceniZPasu(false); }
            @Override public Rectangle delitko() { return ohraniceniZPasu(true); }

            @Override public void nastartujPas() {
                spustSimulaci();
                if (spravcePasu != null) spravcePasu.nastavVelikostNakupu(1);
            }
        };
    }

    private Rectangle naTutorial(Component c) {
        if (c == null || tutorial == null || c.getParent() == null || !c.isVisible()) return null;
        return SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), tutorial);
    }

    private Rectangle ohraniceniZPasu(boolean delitko) {
        if (spravcePasu == null || tutorial == null) return null;
        Rectangle r = spravcePasu.ohraniceniNaPase(delitko);
        return r == null ? null : SwingUtilities.convertRectangle(spravcePasu, r, tutorial);
    }

    public boolean potvrdTutorial() {
        if (tutorial != null && tutorial.cekaNaPotvrzeni()) {
            tutorial.potvrd();
            return true;
        }
        return false;
    }
    public List<Integer> getOdemceneZbozi(){
        return stav.getOdemceneZbozi();
    }
    public void zobrazVahu(int vaha) {
        if (panelObrazovky != null) {
            panelObrazovky.nastavVahu(vaha);
        }
    }
    public void vypisDoKonzole(String text) {
        if (text.contains("Chyba")) {
            SpravceZvuku.prehraj("chyba");
            boolean chybaVObchode = obchodMenu != null && obchodMenu.isVisible();
            if (!chybaVObchode) stav.zaevidujChybuSmeny();
            String detail = text.startsWith("Chyba: ") ? text.substring(7) : text;
            if (notifikacniBanner != null) {
                notifikacniBanner.zobraz(NotifikacniBanner.Typ.CHYBA, "Chyba", detail, 1400);
            }
        } else {
            if (notifikacniBanner != null) {
                notifikacniBanner.zobraz(NotifikacniBanner.Typ.INFO, text, "", 2500);
            }
        }
    }
    public boolean cekaNaPlatbu() {
        return cekaNaPlatbu;
    }
    public void zahajPlatbu() {
        cenaNakupu = panelObrazovky.getCelkovaCena();
        if (cenaNakupu == 0) {
            if (notifikacniBanner != null) {
                notifikacniBanner.zobraz(NotifikacniBanner.Typ.INFO, "Prázdný nákup", "Zákazník nic nekoupil.", 2200);
            }
            dokonciPlatbu(false);
            return;
        }

        cekaNaPlatbu = true;
        platbaKartou = false;
        priplatekZaDospele = 0;
        nasobicTrzbyNakupu = 1.0;
        if (kontrolaDokladu != null && zakaznikPanel != null && panelObrazovky.obsahujeZboziProDospele()) {
            spustKontroluVeku();
        } else {
            pokracujPoKontroleVeku();
        }
    }

    private boolean tutorialBezi() {
        return tutorial != null && tutorial.jeAktivni();
    }

    private void spustKontroluVeku() {
        int index = zakaznikPanel.getAktualniIndex();
        ProfilZakaznika profil = zakaznikPanel.getProfil(index);
        java.time.LocalDate dnes = stav.getDatumSmeny();
        ObcanskyPrukaz prukaz = ObcanskyPrukaz.vygeneruj(profil.jmeno, profil.prijmeni,
                zakaznikPanel.getPocetZakazniku() > 1, dnes, nahoda);
        int indexFotky = prukaz.spravnaFotka ? index : zakaznikPanel.nahodnyIndexMimo(index);

        kontrolaDokladu.zobrazObcanku(prukaz, zakaznikPanel.getFotka(indexFotky), schvaleno -> {
            boolean smi = prukaz.smiKoupit(dnes);
            if (schvaleno == smi) {
                oznamSpravnouKontrolu(schvaleno ? "Doklad je v pořádku." : "Prodej zboží pro dospělé zamítnut.");
            } else {
                String duvod;
                if (smi) duvod = "Doklad byl v pořádku.";
                else if (!prukaz.spravnaFotka) duvod = "Fotka na dokladu nepatří zákazníkovi.";
                else if (!prukaz.jeDospely(dnes)) duvod = "Zákazník ještě není plnoletý.";
                else duvod = "Doklad už není platný.";
                int srazka = stav.strhniZTrzbySmeny(stav.getSrazkaZaSpatnouKontrolu());
                oznamSpatnouKontrolu(duvod, "−" + Vzhled.kc(srazka) + " z tržby směny");
            }

            if (schvaleno) {
                priplatekZaDospele = panelObrazovky.getCenaZboziProDospele();
            } else {
                panelObrazovky.odeberZboziProDospele();
                cenaNakupu = panelObrazovky.getCelkovaCena();
                if (cenaNakupu == 0) {
                    dokonciPlatbu(false);
                    return;
                }
            }
            pokracujPoKontroleVeku();
        });
    }

    private void pokracujPoKontroleVeku() {
        if (kontrolaDokladu != null && stav.maVernostniKarty() && !tutorialBezi()
                && nahoda.nextDouble() < VernostniKarta.SANCE_UPLATNENI) {
            java.time.LocalDate dnes = stav.getDatumSmeny();
            VernostniKarta karta = VernostniKarta.vygeneruj(dnes, nahoda);
            kontrolaDokladu.zobrazVernostniKartu(karta, uznano -> {
                if (uznano == karta.jePlatna(dnes)) {
                    nasobicTrzbyNakupu = VernostniKarta.NASOBIC_SPRAVNE;
                    oznamSpravnouKontrolu("Tržba tohoto nákupu +20 %.");
                } else {
                    nasobicTrzbyNakupu = VernostniKarta.NASOBIC_SPATNE;
                    oznamSpatnouKontrolu(karta.jePlatna(dnes) ? "Karta byla platná." : "Karta už propadla.",
                            "Tržba tohoto nákupu −50 %");
                }
                zahajSamotnouPlatbu();
            });
        } else {
            zahajSamotnouPlatbu();
        }
    }

    private void oznamSpravnouKontrolu(String detail) {
        if (notifikacniBanner != null) {
            notifikacniBanner.zobraz(NotifikacniBanner.Typ.USPECH, "Správně", detail, 1800);
        }
    }

    private void oznamSpatnouKontrolu(String duvod, String dusledek) {
        SpravceZvuku.prehraj("chyba");
        stav.zaevidujChybuSmeny();
        if (smenaLista != null) {
            smenaLista.aktualizuj(stav.getCisloSmeny(), stav.getTrzbaSmeny(), stav.getCilSmeny());
                if (datumPanel != null) datumPanel.repaint();
        }
        if (notifikacniBanner != null) {
            notifikacniBanner.zobraz(NotifikacniBanner.Typ.CHYBA, "Špatné rozhodnutí", duvod + " " + dusledek, 2600);
        }
    }

    private void zahajSamotnouPlatbu() {
        platbaKartou = stav.maPlatbuKartou() && !tutorialBezi() && nahoda.nextDouble() < SANCE_PLATBY_KARTOU;
        if (platbaKartou) {
            if (notifikacniBanner != null) {
                notifikacniBanner.zobrazTrvale(NotifikacniBanner.Typ.PLATBA,
                        "Platba kartou", Vzhled.kc(cenaNakupu));
            }
            panelObrazovky.nastavStavPlatby(false, 0, 0);
            if (terminal != null) terminal.setVisible(true);
            if (napovedaTerminalu != null) {
                napovedaTerminalu.zobraz(() -> terminal != null && terminal.isVisible() ? terminal.getBounds() : null,
                        "Klikni na terminál", "Zákazník platí kartou " + Vzhled.kc(cenaNakupu));
            }
        } else {
            int[] bankovky = {10, 20, 50, 100, 150, 200, 500, 1000, 2000, 5000};
            int dalZakanik = 0;
            for (int b : bankovky) {
                if (b > cenaNakupu) {
                    dalZakanik = b;
                    break;
                }
            }
            if (dalZakanik == 0) dalZakanik = cenaNakupu + 1000;

            castkaVratit = dalZakanik - cenaNakupu;
            castkaVraceno = 0;

            if (notifikacniBanner != null) {
                notifikacniBanner.zobrazTrvale(NotifikacniBanner.Typ.PLATBA_HOTOVE,
                        "Platba hotově", "vrátit " + castkaVratit + " Kč");
            }
            panelObrazovky.nastavStavPlatby(true, castkaVratit, castkaVraceno);
            if (panelVracenychPenez != null) panelVracenychPenez.nastavCil(castkaVratit);
            if (tutorial != null) tutorial.platbaZahajena(castkaVratit);
        }
    }

    private void skryjTerminal() {
        if (terminal != null) terminal.setVisible(false);
        if (napovedaTerminalu != null) napovedaTerminalu.skryj();
    }

    public void zpracujKliknutiNaPolozku(String nazev) {
        if (!cekaNaPlatbu || (kontrolaDokladu != null && kontrolaDokladu.isVisible())) return;

        if (platbaKartou) {
            if (NAZEV_TERMINALU.equals(nazev)) {
                SpravceZvuku.prehraj("pipnuti");
                skryjTerminal();
                if (notifikacniBanner != null) notifikacniBanner.skryj();
                dokonciPlatbu(true);
            }
            return;
        }
        if (NAZEV_TERMINALU.equals(nazev)) return;

        try {
            int hodnota = Integer.parseInt(nazev.replace(" Kč", "").trim());
            castkaVraceno += hodnota;
            panelObrazovky.nastavStavPlatby(true, castkaVratit, castkaVraceno);
            if (panelVracenychPenez != null) {
                panelVracenychPenez.pridejPenize(hodnota);
            }
            if (castkaVraceno == castkaVratit) {
                if (panelVracenychPenez != null) panelVracenychPenez.uspech();
                if (notifikacniBanner != null) notifikacniBanner.skryj();
                dokonciPlatbu(true);
            } else if (castkaVraceno > castkaVratit) {
                castkaVraceno = 0;
                panelObrazovky.nastavStavPlatby(true, castkaVratit, castkaVraceno);
                if (panelVracenychPenez != null) {
                    panelVracenychPenez.chyba();
                }
                SpravceZvuku.prehraj("chyba");
                stav.zaevidujChybuSmeny();
                if (notifikacniBanner != null) {
                    notifikacniBanner.zobraz(NotifikacniBanner.Typ.CHYBA, "Příliš mnoho!", "Vracíš víc než máš. Reset na 0.", 1400);
                }
            }
        } catch (NumberFormatException e) {
            if (notifikacniBanner != null) {
                notifikacniBanner.zobraz(NotifikacniBanner.Typ.CHYBA, "Chyba", "Neznámá hodnota platidla.", 1100);
            }
        }
    }

    private void dokonciPlatbu(boolean uspesne) {
        cekaNaPlatbu = false;
        skryjTerminal();
        if (kontrolaDokladu != null) kontrolaDokladu.skryj();
        if (panelVracenychPenez != null) {
            panelVracenychPenez.zrus();
        }
        if (uspesne) {
            if (tutorial != null) tutorial.platbaDokoncena();
            if (!platbaKartou) SpravceZvuku.prehraj("mince");
            double spokojenost = (spravcePasu != null) ? spravcePasu.getPomerTrpelivosti() : 1.0;

            if (spokojenost >= PRAH_SPOKOJENOSTI_KOMBO) {
                stav.zvysKombo();
            } else if (spokojenost < PRAH_NASTVANI) {
                stav.vynulujKombo();
            }
            stav.zaevidujZakaznikaSmeny(spokojenost >= PRAH_SPOKOJENOSTI_KOMBO, spokojenost < PRAH_NASTVANI);

            double faktorSpokojenosti = 0.5 + 0.5 * spokojenost;
            double nasobicXp = stav.getNasobicKomba() * faktorSpokojenosti;

            int zakladXp = vypocitejXpZaNakup(panelObrazovky.getPolozkyNaUctence());
            int xpZaNakup = Math.max(1, (int) Math.round(zakladXp * nasobicXp));
            nactiXp(stav.getCelkoveXp() + xpZaNakup);

            int trzbaNakupu = (int) Math.round((cenaNakupu + priplatekZaDospele) * nasobicTrzbyNakupu);
            boolean cilSplnen = stav.zaevidujNakup(trzbaNakupu);

            if (smenaLista != null) {
                smenaLista.aktualizuj(stav.getCisloSmeny(), stav.getTrzbaSmeny(), stav.getCilSmeny());
                if (datumPanel != null) datumPanel.repaint();
            }

            String titulek = platbaKartou ? "Zaplaceno kartou" : "Zaplaceno";
            if (stav.getKomboSerie() >= 2) titulek += " · kombo ×" + stav.getKomboSerie();
            if (notifikacniBanner != null) {
                notifikacniBanner.zobraz(NotifikacniBanner.Typ.USPECH, titulek, "tržba +" + Vzhled.kc(trzbaNakupu), 2000);
            }

            if (spokojenost < PRAH_NASTVANI) {
                if (notifikacniBanner != null) {
                    notifikacniBanner.zobraz(NotifikacniBanner.Typ.CHYBA, "Zákazník odešel naštvaný", "Kombo ztraceno.", 1250);
                }
            }

            if (cilSplnen) {
                oznamSplneniCile();
            }
        }
        panelObrazovky.vycistiUctenku();

        if (spravcePasu != null) {
            spravcePasu.dokonciNakupAZacniNovy();
        }
        ukazObsluhovanehoZakaznika();
    }


    private void oznamSplneniCile() {
        SouhrnSmeny souhrn = stav.uzavriSmenu();
        nactiPenize(stav.getPenize());
        if (smenaLista != null) {
            smenaLista.aktualizuj(stav.getCisloSmeny(), stav.getTrzbaSmeny(), stav.getCilSmeny());
                if (datumPanel != null) datumPanel.repaint();
        }
        if (obchodMenu != null) obchodMenu.aktualizujNabidku();
        obnovDostupneZbozi();
        // Zákazník, který už čeká na další pozici, se vybral podle pravidel staré směny; vybereme ho znovu.
        if (spravcePasu != null) {
            int obsluhovany = spravcePasu.getObsluhovanyZakaznik();
            zakazniciPodleCisla.keySet().removeIf(c -> c > obsluhovany);
        }

        if (konecSmeny == null) return;
        if (spravcePasu != null) spravcePasu.pozastav();
        if (notifikacniBanner != null) notifikacniBanner.skryj();
        SpravceZvuku.prehraj("mince");

        int dalsiSmena = stav.getCisloSmeny();
        konecSmeny.zobraz(souhrn, noveZboziVeSmene(dalsiSmena), popisSpecialniSmeny(dalsiSmena), () -> {
            obnovHru();
            if (notifikacniBanner != null) {
                String nazev = stav.getPlanSmen().getNazev(stav.getCisloSmeny());
                notifikacniBanner.zobraz(NotifikacniBanner.Typ.NOVA_SMENA,
                        "Směna " + stav.getCisloSmeny() + (nazev != null ? " · " + nazev : ""),
                        "Cíl " + Vzhled.kc(stav.getCilSmeny()), 2200);
            }
        }, this::zobrazObchod);
    }

    /** Názvy zboží, které se poprvé objeví v dané směně podle plánu směn. */
    private List<String> noveZboziVeSmene(int cisloSmeny) {
        List<Integer> noveId = stav.getPlanSmen().noveZbozi(cisloSmeny);
        List<String> nove = new ArrayList<>();
        for (int id : noveId) {
            for (Zbozi z : zboziList) {
                if (z.id == id) {
                    nove.add(z.nazev.replace('_', ' '));
                    break;
                }
            }
        }
        return nove;
    }

    /** Popis speciální směny (omezená nabídka), nebo null u běžné směny. */
    private String popisSpecialniSmeny(int cisloSmeny) {
        PlanSmen plan = stav.getPlanSmen();
        if (!plan.jeOmezenaNaVybraneZbozi(cisloSmeny)) return null;
        List<String> nazvy = new ArrayList<>();
        for (int id : plan.dostupneZbozi(cisloSmeny)) {
            for (Zbozi z : zboziList) {
                if (z.id == id) {
                    nazvy.add(z.nazev.replace('_', ' '));
                    break;
                }
            }
        }
        String nazev = plan.getNazev(cisloSmeny);
        return (nazev != null ? nazev : "Speciální směna") + ": jen " + String.join(", ", nazvy);
    }

    private int vypocitejXpZaNakup(List<Zbozi> uctenka) {
        int ziskaneXp = 0;

        for (Zbozi z : uctenka) {
            int xpZaPolozku = z.cena / XP_DELITEL_CENY;
            if (z.jeKusove()) {
                xpZaPolozku += XP_ZA_KUSOVE_ZBOZI;
            } else if (z.jeSkenovane()) {
                xpZaPolozku += XP_ZA_VAZENE_ZBOZI;
            }
            if (z.minVaha > 0 && z.maxVaha > 0) {
                xpZaPolozku += XP_BONUS_ZA_VAHU;
            }
            xpZaPolozku += z.lvlOdemknuti * XP_ZA_UROVEN_ODEMKNUTI;
            if (z.minVaha == 0 && z.maxVaha == 0) {
                ziskaneXp += xpZaPolozku * Math.max(1, z.maxPocet);
            } else {
                ziskaneXp += xpZaPolozku;
            }
        }

        return Math.max(XP_MINIMUM, ziskaneXp / XP_FINALNI_DELITEL);
    }
    public String getVybranaHudba() {
        return stav.getVybranaHudba();
    }
    public List<String> getOdemcenaHudba() {
        return stav.getOdemcenaHudba();
    }
    public void nastavVybranouHudbu(String hudba) {
        stav.setVybranaHudba(hudba);
    }
    public void nastavDetailyHry(int slot, String jmeno, String vybrana, List<String> odemcena) {
        stav.setAktualniSlot(slot);
        stav.setJmenoObchodu(jmeno);
        stav.setHraNactena(true);
        if (panelObrazovky != null) {
            panelObrazovky.vycistiUctenku();
        }
        stav.setVybranaHudba(vybrana);
        stav.setOdemcenaHudba(odemcena);

        stav.vynulujKombo();
        if (smenaLista != null) {
            smenaLista.aktualizuj(stav.getCisloSmeny(), stav.getTrzbaSmeny(), stav.getCilSmeny());
                if (datumPanel != null) datumPanel.repaint();
        }
    }

    public void nactiStatistiky(int celkemObslouzeno, int nejlepsiKombo, int nejlepsiTrzbaSmeny,
                                int celkemVydelano, int cisloSmeny, int trzbaSmeny, int cilSmeny) {
        stav.setCelkemObslouzeno(celkemObslouzeno);
        stav.setNejlepsiKombo(nejlepsiKombo);
        stav.setNejlepsiTrzbaSmeny(nejlepsiTrzbaSmeny);
        stav.setCelkemVydelano(celkemVydelano);
        stav.setCisloSmeny(cisloSmeny);
        stav.obnovRozehranouSmenu(trzbaSmeny, cilSmeny);
        obnovDostupneZbozi();
    }

    public void nactiStatistikySmeny(int zakaznici, int spokojeni, int nastvani, int chyby, int nejlepsiKombo) {
        stav.obnovStatistikySmeny(zakaznici, spokojeni, nastvani, chyby, nejlepsiKombo);
    }
    public int getAktualniPenize() {
        return stav.getPenize();
    }

    public int getCisloSmeny() {
        return stav.getCisloSmeny();
    }

    public void odectiPenize(int castka) {
        nactiPenize(stav.getPenize() - castka);
    }

    public int getLevel() {
        return stav.getLevel();
    }

    public List<Zbozi> getZboziList() {
        return zboziList;
    }

    public void ulozHru() {
        if (!stav.jeHraNactena()) return;
        SpravceSouboru.ulozHruDoSouboru(stav.getAktualniSlot(), stav.getJmenoObchodu(), String.valueOf(stav.getPenize()),
                stav.getCelkoveXp(), stav.getVylepseni(), stav.getVybranaHudba(), stav.getOdemcenaHudba(),
                stav.getCelkemObslouzeno(), stav.getNejlepsiKombo(), stav.getNejlepsiTrzbaSmeny(),
                stav.getCelkemVydelano(), stav.getCisloSmeny(),
                stav.getTrzbaSmeny(), stav.getCilSmeny(),
                stav.getZakazniciSmeny(), stav.getSpokojeniSmeny(), stav.getNastvaniSmeny(),
                stav.getChybySmeny(), stav.getNejlepsiKomboSmeny(), stav.getObtiznost());
    }

    public void nastavObtiznost(Obtiznost obtiznost) {
        stav.setObtiznost(obtiznost);
    }
    public void zobrazObchod() {
        if (obchodMenu != null) {
            obchodMenu.aktualizujNabidku();
            obchodMenu.setVisible(true);
        }
    }

    public void pozastavHru() {
        if (tutorial != null && !tutorial.pasSmiBezet()) return;
        if (spravcePasu != null) spravcePasu.pozastav();
    }

    public void obnovHru() {
        if (tutorial != null && !tutorial.pasSmiBezet()) return;
        if (konecSmeny != null && konecSmeny.isVisible()) return;
        if (spravcePasu != null && stav.jeHraNactena()) spravcePasu.obnov();
    }
    public int getUrovenRychlostiPasu() {
        return stav.getUrovenRychlostiPasu();
    }

    public void zvysUrovenRychlostiPasu() {
        int novaUroven = stav.zvysUrovenRychlostiPasu();
        if (novaUroven >= 0 && spravcePasu != null) {
            spravcePasu.aplikujVylepseniRychlosti(novaUroven);
        }
    }

    public double getNasobicTrpelivosti() {
        return stav.getNasobicTrpelivosti();
    }

    public boolean maAutoSkenKusove() {
        return stav.maAutoSkenKusove();
    }

    public int getUrovenVylepseni(StavHry.Vylepseni v) {
        return stav.getUrovenVylepseni(v);
    }

    public boolean kupVylepseni(StavHry.Vylepseni druh, int cena) {
        if (stav.getPenize() < cena) {
            vypisDoKonzole("Chyba: Nedostatek peněz na vylepšení!");
            return false;
        }
        int novaUroven = stav.zvysUrovenVylepseni(druh);
        if (novaUroven < 0) {
            vypisDoKonzole("Chyba: Toto vylepšení je už na maximu!");
            return false;
        }
        odectiPenize(cena);
        aplikujVsechnaVylepseni();
        return true;
    }

    private void aplikujVsechnaVylepseni() {
        if (spravcePasu != null) {
            spravcePasu.aplikujVylepseniRychlosti(stav.getUrovenRychlostiPasu());
        }
    }
    public void resetujHerniPole() {
        if (tutorial != null) tutorial.zrus();
        if (konecSmeny != null) konecSmeny.setVisible(false);
        if (zakaznikPanel != null) zakaznikPanel.vycisti();
        stav.setHraNactena(false);
        cekaNaPlatbu = false;
        platbaKartou = false;
        zrusKontrolyAPlatbu();
        if (spravcePasu != null) {
            spravcePasu.vycistiVsechno();
        }
        if (panelObrazovky != null) {
            panelObrazovky.vycistiUctenku();
            panelObrazovky.nastavVahu(0);
            panelObrazovky.nastavStavPlatby(false, 0, 0);
        }
        if (panelVracenychPenez != null) {
            panelVracenychPenez.zrus();
        }

    }

    private void zrusKontrolyAPlatbu() {
        skryjTerminal();
        if (kontrolaDokladu != null) kontrolaDokladu.skryj();
        if (notifikacniBanner != null) notifikacniBanner.skryj();
        zakazniciPodleCisla.clear();
        priplatekZaDospele = 0;
        nasobicTrzbyNakupu = 1.0;
    }

    public void resetujZakaznika() {
        cekaNaPlatbu = false;
        platbaKartou = false;
        zrusKontrolyAPlatbu();
        if (spravcePasu != null) {
            spravcePasu.vycistiVsechno();
        }
        if (panelObrazovky != null) {
            panelObrazovky.vycistiUctenku();
            panelObrazovky.nastavVahu(0);
            panelObrazovky.nastavStavPlatby(false, 0, 0);
        }
        if (panelVracenychPenez != null) {
            panelVracenychPenez.zrus();
        }
        stav.vynulujKombo();
        if (tutorial != null) {
            tutorial.zakaznikResetovan();
            if (!tutorial.pasSmiBezet()) return;
        }
        spustSimulaci();
        if (tutorial != null && tutorial.jePrvniZakaznik() && spravcePasu != null) {
            spravcePasu.nastavVelikostNakupu(1);
        }
    }
    public boolean kupHudbu(String souborHudby, int cena) {
        StavHry.KoupeneHudby vysledek = stav.zkusKoupitHudbu(souborHudby, cena);
        switch (vysledek) {
            case KOUPENO:
                nactiPenize(stav.getPenize());
                vypisDoKonzole("Zakoupena nová hudba! Můžeš ji změnit v Nastavení.");
                return true;
            case VLASTNI:
                vypisDoKonzole("Chyba: Tuto hudbu už vlastníš!");
                return false;
            case NEDOSTATEK_PENEZ:
            default:
                vypisDoKonzole("Chyba: Nedostatek peněz!");
                return false;
        }
    }
}