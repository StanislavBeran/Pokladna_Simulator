package cz.pokladna.simulator.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class VracenePenize extends JPanel {

    private static final long DOBA_DOPADU_MS = 320;
    private static final long DOBA_ODCHODU_MS = 380;
    private static final long DOBA_ZABLESKU_MS = 650;
    private static final Color ZELENA = new Color(70, 200, 120);
    private static final Color CERVENA = new Color(230, 90, 90);

    private static class Penize {
        Image img;
        double relX, relY, uhel;
        boolean jeMince;
        long cas;
        long casOdchodu;
    }

    private final List<Penize> hromadka = new ArrayList<>();
    private final List<Penize> odchazejici = new ArrayList<>();
    private final Map<Integer, Image> obrazky = new HashMap<>();
    private final Random random = new Random();
    private final Timer animace;

    private int cil = 0;
    private int soucet = 0;
    private double zobrazenySoucet = 0;
    private float viditelnost = 0f;
    private long casZablesku = 0;
    private Color barvaZablesku = ZELENA;

    public VracenePenize() {
        setOpaque(false);
        animace = new Timer(16, e -> krok());
    }

    public void nastavCil(int castka) {
        cil = Math.max(0, castka);
        if (cil > 0) {
            soucet = 0;
            zobrazenySoucet = 0;
        }
        spust();
    }

    public void pridejPenize(int hodnota) {
        Penize p = new Penize();
        p.img = obrazek(hodnota);
        p.jeMince = hodnota <= 50;
        p.relX = 0.06 + random.nextDouble() * (p.jeMince ? 0.7 : 0.5);
        p.relY = p.jeMince ? 0.35 + random.nextDouble() * 0.5 : random.nextDouble() * 0.3;
        p.uhel = Math.toRadians(random.nextInt(31) - 15);
        p.cas = System.currentTimeMillis();
        hromadka.add(p);
        soucet += hodnota;
        spust();
    }

    public void vycistiHromadku() {
        long ted = System.currentTimeMillis();
        for (Penize p : hromadka) {
            p.casOdchodu = ted;
            odchazejici.add(p);
        }
        if (!hromadka.isEmpty() || cil > 0) soucet = 0;
        hromadka.clear();
        spust();
    }

    public void zrus() {
        vycistiHromadku();
        cil = 0;
        spust();
    }

    public void chyba() {
        zablesk(CERVENA);
        vycistiHromadku();
    }

    public void uspech() {
        zablesk(ZELENA);
        zobrazenySoucet = soucet;
        vycistiHromadku();
        soucet = cil;
        cil = 0;
    }

    private void zablesk(Color barva) {
        barvaZablesku = barva;
        casZablesku = System.currentTimeMillis();
    }

    private Image obrazek(int hodnota) {
        return obrazky.computeIfAbsent(hodnota, h -> {
            URL url = getClass().getResource("/minceBankovky/" + h + ".png");
            return url != null ? new ImageIcon(url).getImage() : null;
        });
    }

    private void spust() {
        if (!animace.isRunning()) animace.start();
        repaint();
    }

    private void krok() {
        long ted = System.currentTimeMillis();
        odchazejici.removeIf(p -> ted - p.casOdchodu > DOBA_ODCHODU_MS);

        float cilViditelnosti = (cil > 0 || !hromadka.isEmpty() || !odchazejici.isEmpty()
                || ted - casZablesku < DOBA_ZABLESKU_MS) ? 1f : 0f;
        viditelnost += (cilViditelnosti - viditelnost) * 0.2f;
        if (Math.abs(cilViditelnosti - viditelnost) < 0.01f) viditelnost = cilViditelnosti;

        zobrazenySoucet += (soucet - zobrazenySoucet) * 0.25;
        if (Math.abs(soucet - zobrazenySoucet) < 0.5) zobrazenySoucet = soucet;

        boolean dopada = false;
        for (Penize p : hromadka) {
            if (ted - p.cas < DOBA_DOPADU_MS) dopada = true;
        }
        boolean klid = !dopada && odchazejici.isEmpty() && viditelnost == cilViditelnosti
                && zobrazenySoucet == soucet && ted - casZablesku > DOBA_ZABLESKU_MS;
        if (klid) animace.stop();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (viditelnost <= 0.01f) return;
        Graphics2D g2 = Vzhled.vyhlazene(g);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, viditelnost)));

        int w = getWidth(), h = getHeight();
        long ted = System.currentTimeMillis();
        float roh = Math.min(w, h) * 0.14f;

        g2.setColor(new Color(18, 21, 28, 200));
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, roh, roh));

        float zablesk = Math.max(0f, 1f - (ted - casZablesku) / (float) DOBA_ZABLESKU_MS);
        Color okraj = zablesk > 0 ? barvaZablesku : new Color(255, 255, 255, 40);
        g2.setColor(new Color(okraj.getRed(), okraj.getGreen(), okraj.getBlue(),
                zablesk > 0 ? (int) (90 + 165 * zablesk) : 40));
        g2.setStroke(new BasicStroke(zablesk > 0 ? 2.5f : 1f));
        g2.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, roh, roh));
        if (zablesk > 0) {
            g2.setColor(new Color(barvaZablesku.getRed(), barvaZablesku.getGreen(), barvaZablesku.getBlue(), (int) (45 * zablesk)));
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, roh, roh));
        }

        int hlavicka = kresliHlavicku(g2, w, h);

        int oblastY = hlavicka;
        int oblastH = h - hlavicka - (int) (h * 0.04);
        Shape puvodni = g2.getClip();
        g2.clip(new RoundRectangle2D.Float(0, 0, w, h, roh, roh));
        for (Penize p : hromadka) kresliPenize(g2, p, w, oblastY, oblastH, ted, false);
        for (Penize p : odchazejici) kresliPenize(g2, p, w, oblastY, oblastH, ted, true);
        g2.setClip(puvodni);
        g2.dispose();
    }

    private int kresliHlavicku(Graphics2D g2, int w, int h) {
        int pad = (int) (w * 0.07);
        Font fontPopis = new Font("Segoe UI", Font.BOLD, Math.max(8, (int) (h * 0.075)));
        Font fontCastka = new Font("Segoe UI", Font.BOLD, Math.max(9, (int) (h * 0.1)));
        FontMetrics fmP = g2.getFontMetrics(fontPopis);
        FontMetrics fmC = g2.getFontMetrics(fontCastka);

        int y = pad + fmP.getAscent();
        g2.setFont(fontPopis);
        g2.setColor(Vzhled.TEXT_TLUMENY);
        g2.drawString("VRACENÍ", pad, y);

        int zobrazeno = (int) Math.round(zobrazenySoucet);
        String castka = cil > 0 ? zobrazeno + " / " + cil + " Kč" : zobrazeno + " Kč";
        y += fmC.getHeight() - 2;
        g2.setFont(fontCastka);
        g2.setColor(Vzhled.TEXT);
        g2.drawString(Vzhled.zkrat(castka, fmC, w - 2 * pad), pad, y);

        int barY = y + (int) (h * 0.04);
        int barH = Math.max(3, (int) (h * 0.035));
        int barW = w - 2 * pad;
        g2.setColor(new Color(255, 255, 255, 25));
        g2.fill(new RoundRectangle2D.Float(pad, barY, barW, barH, barH, barH));
        double podil = cil > 0 ? Math.min(1, zobrazenySoucet / cil) : (zobrazeno > 0 ? 1 : 0);
        if (podil > 0) {
            g2.setPaint(new GradientPaint(pad, 0, new Color(58, 122, 232), pad + barW, 0, ZELENA));
            g2.fill(new RoundRectangle2D.Float(pad, barY, (float) Math.max(barH, barW * podil), barH, barH, barH));
        }
        return barY + barH + (int) (h * 0.04);
    }

    private void kresliPenize(Graphics2D g2, Penize p, int w, int oblastY, int oblastH, long ted, boolean odchazi) {
        float alfa;
        double posunY, meritko;
        if (odchazi) {
            float t = Math.min(1f, (ted - p.casOdchodu) / (float) DOBA_ODCHODU_MS);
            alfa = 1f - t;
            posunY = -t * oblastH * 0.25;
            meritko = 1 - t * 0.15;
        } else {
            float t = Math.min(1f, (ted - p.cas) / (float) DOBA_DOPADU_MS);
            double e = 1 - Math.pow(1 - t, 3);
            alfa = (float) Math.min(1, t * 2);
            posunY = -(1 - e) * oblastH * 0.5;
            meritko = 1 + (1 - e) * 0.25 + Math.sin(t * Math.PI) * 0.06;
        }
        if (alfa <= 0) return;

        int imgW = (int) (w * (p.jeMince ? 0.22 : 0.36) * meritko);
        int imgH;
        if (p.img != null) {
            int ow = Math.max(1, p.img.getWidth(null));
            imgH = Math.max(1, p.img.getHeight(null) * imgW / ow);
        } else {
            imgH = p.jeMince ? imgW : imgW / 2;
        }
        double cx = p.relX * w + imgW / 2.0;
        double cy = oblastY + p.relY * Math.max(1, oblastH - imgH) + imgH / 2.0 + posunY;

        Composite puvodni = g2.getComposite();
        AffineTransform puvodniT = g2.getTransform();
        float zakladni = puvodni instanceof AlphaComposite ? ((AlphaComposite) puvodni).getAlpha() : 1f;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alfa * zakladni))));
        g2.rotate(p.uhel, cx, cy);

        g2.setColor(new Color(0, 0, 0, 60));
        if (p.jeMince) {
            g2.fillOval((int) (cx - imgW / 2.0) + 2, (int) (cy - imgH / 2.0) + 3, imgW, imgH);
        } else {
            g2.fillRect((int) (cx - imgW / 2.0) + 2, (int) (cy - imgH / 2.0) + 3, imgW, imgH);
        }
        if (p.img != null) {
            g2.drawImage(p.img, (int) (cx - imgW / 2.0), (int) (cy - imgH / 2.0), imgW, imgH, null);
        } else {
            g2.setColor(p.jeMince ? new Color(200, 150, 50) : new Color(100, 200, 100));
            if (p.jeMince) g2.fillOval((int) (cx - imgW / 2.0), (int) (cy - imgH / 2.0), imgW, imgH);
            else g2.fillRect((int) (cx - imgW / 2.0), (int) (cy - imgH / 2.0), imgW, imgH);
        }
        g2.setTransform(puvodniT);
        g2.setComposite(puvodni);
    }
}
