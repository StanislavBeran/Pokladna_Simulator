package cz.pokladna.simulator.ui;

import cz.pokladna.simulator.model.ObcanskyPrukaz;
import cz.pokladna.simulator.model.VernostniKarta;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.geom.Area;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class KontrolaDokladuOkno extends JPanel {

    private enum Druh { OBCANKA, VERNOSTNI }

    private static final DateTimeFormatter FORMAT_DATA = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final Font FONT_TITULEK = new Font("Segoe UI", Font.BOLD, 17);
    private static final Font FONT_TEXT = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_TLACITKO = new Font("Segoe UI", Font.BOLD, 14);

    private static final Rectangle REF_KARTA = new Rectangle(130, 318, 540, 338);
    private static final int REF_VYSKA_TLACITEK = 40;
    private static final int REF_MEZERA = 10;

    private static final double OBCANKA_W = 2610, OBCANKA_H = 1632;
    private static final Rectangle OBCANKA_FOTKA = new Rectangle(126, 484, 690, 847);
    private static final Rectangle OBCANKA_JMENO = new Rectangle(917, 556, 1571, 105);
    private static final Rectangle OBCANKA_PRIJMENI = new Rectangle(917, 775, 1571, 106);
    private static final Rectangle OBCANKA_CISLO = new Rectangle(917, 995, 1571, 106);
    private static final Rectangle OBCANKA_NAROZENI = new Rectangle(917, 1216, 1013, 106);
    private static final Rectangle OBCANKA_PLATNOST = new Rectangle(917, 1438, 1013, 103);

    private static final double VERNOSTNI_W = 2028, VERNOSTNI_H = 1291;
    private static final Rectangle VERNOSTNI_PLATNOST = new Rectangle(1150, 633, 768, 270);

    private final BufferedImage obrazekObcanky = nacti("/obcanskyPrukaz.png");
    private final BufferedImage obrazekVernostni = nacti("/vernostniKarta.png");
    private final Supplier<Rectangle> nevyztmavovat;

    private final JButton btnZkontrolovat;
    private final JButton btnSchvalit;
    private final JButton btnZamitnout;

    private Druh druh = Druh.OBCANKA;
    private boolean odhaleno = false;
    private ObcanskyPrukaz prukaz;
    private BufferedImage fotka;
    private VernostniKarta vernostniKarta;
    private Consumer<Boolean> naRozhodnuti;

    private BufferedImage zmensenaKarta;
    private BufferedImage zdrojZmensene;

    public KontrolaDokladuOkno(Supplier<Rectangle> nevyztmavovat) {
        this.nevyztmavovat = nevyztmavovat;
        setOpaque(false);
        setLayout(null);
        setVisible(false);
        addMouseListener(new MouseAdapter() {});

        btnZkontrolovat = Vzhled.primarni("", FONT_TLACITKO);
        btnZkontrolovat.addActionListener(e -> {
            odhaleno = true;
            aktualizujTlacitka();
            repaint();
        });
        btnSchvalit = Vzhled.tlacitko("", Vzhled.ZELENA, Vzhled.ZELENA.brighter(), Vzhled.ZELENA.darker(), FONT_TLACITKO, Color.WHITE);
        btnSchvalit.addActionListener(e -> rozhodni(true));
        btnZamitnout = Vzhled.tlacitko("", Vzhled.CERVENA, Vzhled.CERVENA.brighter(), Vzhled.CERVENA.darker(), FONT_TLACITKO, Color.WHITE);
        btnZamitnout.addActionListener(e -> rozhodni(false));
        add(btnZkontrolovat);
        add(btnSchvalit);
        add(btnZamitnout);
    }

    private static BufferedImage nacti(String cesta) {
        URL url = KontrolaDokladuOkno.class.getResource(cesta);
        if (url == null) return null;
        try {
            return ImageIO.read(url);
        } catch (IOException e) {
            System.err.println("Nepodařilo se načíst obrázek " + cesta + ": " + e.getMessage());
            return null;
        }
    }

    public void zobrazObcanku(ObcanskyPrukaz prukaz, BufferedImage fotka, Consumer<Boolean> naRozhodnuti) {
        this.druh = Druh.OBCANKA;
        this.prukaz = prukaz;
        this.fotka = fotka;
        otevri(naRozhodnuti);
    }

    public void zobrazVernostniKartu(VernostniKarta karta, Consumer<Boolean> naRozhodnuti) {
        this.druh = Druh.VERNOSTNI;
        this.vernostniKarta = karta;
        otevri(naRozhodnuti);
    }

    private void otevri(Consumer<Boolean> naRozhodnuti) {
        this.naRozhodnuti = naRozhodnuti;
        odhaleno = false;
        boolean obcanka = druh == Druh.OBCANKA;
        btnZkontrolovat.setText(obcanka ? "Zkontroluj věk zákazníka" : "Zkontroluj věrnostní kartu");
        btnSchvalit.setText(obcanka ? "Schválit" : "Uznat kartu");
        btnZamitnout.setText(obcanka ? "Zamítnout" : "Odmítnout kartu");
        aktualizujTlacitka();
        setVisible(true);
        rozloz();
        repaint();
    }

    public void skryj() {
        naRozhodnuti = null;
        setVisible(false);
    }

    private void rozhodni(boolean schvaleno) {
        Consumer<Boolean> akce = naRozhodnuti;
        skryj();
        if (akce != null) akce.accept(schvaleno);
    }

    private void aktualizujTlacitka() {
        btnZkontrolovat.setVisible(!odhaleno);
        btnSchvalit.setVisible(odhaleno);
        btnZamitnout.setVisible(odhaleno);
    }

    @Override
    public void setBounds(int x, int y, int w, int h) {
        super.setBounds(x, y, w, h);
        rozloz();
    }

    private double sx() { return getWidth() / 1280.0; }
    private double sy() { return getHeight() / 720.0; }

    private Rectangle oblastKarty() {
        double pomer = druh == Druh.OBCANKA ? OBCANKA_W / OBCANKA_H : VERNOSTNI_W / VERNOSTNI_H;
        int maxW = (int) (REF_KARTA.width * sx());
        int maxH = (int) (REF_KARTA.height * sy());
        int w = maxW, h = (int) Math.round(w / pomer);
        if (h > maxH) {
            h = maxH;
            w = (int) Math.round(h * pomer);
        }
        int x = (getWidth() - w) / 2;
        int y = (int) (REF_KARTA.y * sy());
        return new Rectangle(x, y, w, h);
    }

    private Rectangle oblastVyzvy() {
        Rectangle k = oblastKarty();
        int w = (int) Math.min(k.width, 400 * sx());
        int h = (int) Math.max(130, 150 * sy());
        return new Rectangle(k.x + (k.width - w) / 2, k.y + (k.height - h) / 2, w, h);
    }

    private void rozloz() {
        if (getWidth() <= 0) return;
        Rectangle k = oblastKarty();
        int vyska = (int) Math.max(34, REF_VYSKA_TLACITEK * sy());
        int mezera = (int) (REF_MEZERA * sy());
        int sirka = (k.width - mezera) / 2;
        int y = k.y + k.height + mezera;
        btnSchvalit.setBounds(k.x, y, sirka, vyska);
        btnZamitnout.setBounds(k.x + k.width - sirka, y, sirka, vyska);

        Rectangle v = oblastVyzvy();
        int sirkaVyzvy = v.width - 40;
        btnZkontrolovat.setBounds(v.x + 20, v.y + v.height - vyska - 18, sirkaVyzvy, vyska);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Vzhled.vyhlazene(g);
        Area tma = new Area(new Rectangle(0, 0, getWidth(), getHeight()));
        Rectangle vyrez = nevyztmavovat != null ? nevyztmavovat.get() : null;
        if (vyrez != null) tma.subtract(new Area(vyrez));
        g2.setColor(new Color(6, 8, 12, 150));
        g2.fill(tma);

        if (odhaleno) kresliKartu(g2);
        else kresliVyzvu(g2);
        g2.dispose();
    }

    private void kresliVyzvu(Graphics2D g2) {
        Rectangle v = oblastVyzvy();
        Vzhled.kresliStin(g2, v.x, v.y, v.width, v.height, 18);
        g2.setColor(Vzhled.POZADI);
        g2.fill(new RoundRectangle2D.Float(v.x, v.y, v.width, v.height, 18, 18));
        g2.setColor(new Color(255, 200, 40, 120));
        g2.draw(new RoundRectangle2D.Float(v.x + 0.5f, v.y + 0.5f, v.width - 1, v.height - 1, 18, 18));

        boolean obcanka = druh == Druh.OBCANKA;
        String titulek = obcanka ? "Kontrola věku" : "Věrnostní karta";
        String text = obcanka
                ? "Zákazník kupuje zboží pro dospělé. Než zaplatí, zkontroluj mu občanku."
                : "Zákazník chce uplatnit věrnostní kartu. Zkontroluj, jestli je platná.";

        g2.setFont(FONT_TITULEK);
        g2.setColor(Vzhled.ZLATA);
        FontMetrics fmT = g2.getFontMetrics();
        int y = v.y + 18 + fmT.getAscent();
        g2.drawString(titulek, v.x + 20, y);

        g2.setFont(FONT_TEXT);
        g2.setColor(Vzhled.TEXT);
        FontMetrics fm = g2.getFontMetrics();
        y += 8;
        for (String radek : Vzhled.zalom(text, fm, v.width - 40)) {
            y += fm.getHeight();
            g2.drawString(radek, v.x + 20, y);
        }
    }

    private void kresliKartu(Graphics2D g2) {
        Rectangle k = oblastKarty();
        boolean obcanka = druh == Druh.OBCANKA;
        BufferedImage pozadi = obcanka ? obrazekObcanky : obrazekVernostni;
        Vzhled.kresliStin(g2, k.x, k.y, k.width, k.height, 20);

        BufferedImage zmensena = zmensenaKarta(pozadi, k.width, k.height);
        if (zmensena != null) {
            g2.drawImage(zmensena, k.x, k.y, null);
        } else {
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Float(k.x, k.y, k.width, k.height, 20, 20));
        }

        if (obcanka) {
            double mx = k.width / OBCANKA_W, my = k.height / OBCANKA_H;
            kresliFotku(g2, prevod(OBCANKA_FOTKA, k, mx, my));
            Color modra = new Color(18, 44, 92);
            kresliPole(g2, prevod(OBCANKA_JMENO, k, mx, my), prukaz.jmeno, modra);
            kresliPole(g2, prevod(OBCANKA_PRIJMENI, k, mx, my), prukaz.prijmeni, modra);
            kresliPole(g2, prevod(OBCANKA_CISLO, k, mx, my), prukaz.cisloDokladu, modra);
            kresliPole(g2, prevod(OBCANKA_NAROZENI, k, mx, my), prukaz.datumNarozeni.format(FORMAT_DATA), modra);
            kresliPole(g2, prevod(OBCANKA_PLATNOST, k, mx, my), prukaz.platnost.format(FORMAT_DATA), modra);
        } else {
            double mx = k.width / VERNOSTNI_W, my = k.height / VERNOSTNI_H;
            Rectangle pole = prevod(VERNOSTNI_PLATNOST, k, mx, my);
            kresliPole(g2, pole, vernostniKarta.platnost.format(FORMAT_DATA), new Color(120, 24, 28), 0.42, true);
        }
    }

    private static Rectangle prevod(Rectangle r, Rectangle karta, double mx, double my) {
        return new Rectangle(karta.x + (int) Math.round(r.x * mx), karta.y + (int) Math.round(r.y * my),
                (int) Math.round(r.width * mx), (int) Math.round(r.height * my));
    }

    private void kresliPole(Graphics2D g2, Rectangle r, String text, Color barva) {
        kresliPole(g2, r, text, barva, 0.62, false);
    }

    private void kresliPole(Graphics2D g2, Rectangle r, String text, Color barva, double podilVysky, boolean naStred) {
        float velikost = (float) Math.max(8, r.height * podilVysky);
        Font font = new Font("Consolas", Font.BOLD, 1).deriveFont(velikost);
        FontMetrics fm = g2.getFontMetrics(font);
        while (fm.stringWidth(text) > r.width * 0.92 && velikost > 7f) {
            velikost -= 1f;
            font = font.deriveFont(velikost);
            fm = g2.getFontMetrics(font);
        }
        int x = naStred ? r.x + (r.width - fm.stringWidth(text)) / 2 : r.x + (int) (r.height * 0.3);
        int y = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
        g2.setFont(font);
        g2.setColor(barva);
        g2.drawString(text, x, y);
    }

    private void kresliFotku(Graphics2D g2, Rectangle r) {
        if (fotka == null) return;
        double meritko = Math.max(r.getWidth() / fotka.getWidth(), r.getHeight() / fotka.getHeight());
        int fw = (int) Math.ceil(fotka.getWidth() * meritko);
        int fh = (int) Math.ceil(fotka.getHeight() * meritko);
        Shape puvodni = g2.getClip();
        float roh = r.width * 0.06f;
        g2.clip(new RoundRectangle2D.Float(r.x, r.y, r.width, r.height, roh, roh));
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(fotka, r.x + (r.width - fw) / 2, r.y, fw, fh, null);
        g2.setClip(puvodni);
    }

    private BufferedImage zmensenaKarta(BufferedImage zdroj, int w, int h) {
        if (zdroj == null || w <= 0 || h <= 0) return null;
        if (zmensenaKarta != null && zdrojZmensene == zdroj
                && zmensenaKarta.getWidth() == w && zmensenaKarta.getHeight() == h) {
            return zmensenaKarta;
        }
        BufferedImage aktualni = zdroj;
        int cw = zdroj.getWidth(), ch = zdroj.getHeight();
        while (cw / 2 >= w && ch / 2 >= h) {
            cw /= 2;
            ch /= 2;
            aktualni = vykresli(aktualni, cw, ch);
        }
        zmensenaKarta = vykresli(aktualni, w, h);
        zdrojZmensene = zdroj;
        return zmensenaKarta;
    }

    private static BufferedImage vykresli(BufferedImage zdroj, int w, int h) {
        BufferedImage cil = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = cil.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(zdroj, 0, 0, w, h, null);
        g.dispose();
        return cil;
    }
}
