package cz.pokladna.simulator.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;

public class NapovedaKliknuti extends JComponent {

    private static final Font FONT_TITULEK = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_TEXT = new Font("Segoe UI", Font.PLAIN, 12);

    private final Timer animace;
    private Supplier<Rectangle> cil;
    private String titulek = "";
    private String text = "";
    private long zacatek;

    public NapovedaKliknuti() {
        setOpaque(false);
        setVisible(false);
        animace = new Timer(33, e -> repaint());
    }

    public void zobraz(Supplier<Rectangle> cil, String titulek, String text) {
        this.cil = cil;
        this.titulek = titulek;
        this.text = text;
        zacatek = System.currentTimeMillis();
        setVisible(true);
        animace.start();
        repaint();
    }

    public void skryj() {
        animace.stop();
        setVisible(false);
    }

    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Rectangle r = cil != null ? cil.get() : null;
        if (r == null) return;
        Graphics2D g2 = Vzhled.vyhlazene(g);

        double t = ((System.currentTimeMillis() - zacatek) % 1200) / 1200.0;
        double puls = 0.5 + 0.5 * Math.sin(t * Math.PI * 2);
        int okraj = (int) (4 + puls * 4);
        float roh = Math.min(r.width, r.height) * 0.35f + okraj;
        g2.setColor(new Color(255, 200, 40, (int) (60 + puls * 60)));
        g2.setStroke(new BasicStroke(6f));
        g2.draw(new RoundRectangle2D.Float(r.x - okraj, r.y - okraj, r.width + 2 * okraj, r.height + 2 * okraj, roh, roh));
        g2.setColor(Vzhled.ZLATA);
        g2.setStroke(new BasicStroke(2.2f));
        g2.draw(new RoundRectangle2D.Float(r.x - 3, r.y - 3, r.width + 6, r.height + 6, roh, roh));

        FontMetrics fmT = g2.getFontMetrics(FONT_TITULEK);
        FontMetrics fmX = g2.getFontMetrics(FONT_TEXT);
        int pad = 12;
        int bw = Math.max(fmT.stringWidth(titulek), fmX.stringWidth(text)) + 2 * pad;
        int bh = fmT.getHeight() + fmX.getHeight() + 2 * pad - 4;
        int sipka = 10;
        int posun = (int) (puls * 5);
        int bx = r.x + r.width + 14 + sipka + posun;
        int by = r.y + r.height / 2 - bh / 2;
        if (bx + bw > getWidth() - 4) bx = getWidth() - 4 - bw;
        by = Math.max(4, Math.min(by, getHeight() - bh - 4));

        Path2D.Float bublina = new Path2D.Float();
        bublina.append(new RoundRectangle2D.Float(bx, by, bw, bh, 14, 14), false);
        int stredY = r.y + r.height / 2;
        stredY = Math.max(by + 10, Math.min(stredY, by + bh - 10));
        bublina.moveTo(bx + 1, stredY - sipka);
        bublina.lineTo(bx - sipka, stredY);
        bublina.lineTo(bx + 1, stredY + sipka);
        bublina.closePath();

        Vzhled.kresliStin(g2, bx, by, bw, bh, 14);
        g2.setColor(Vzhled.ZLATA);
        g2.fill(bublina);

        g2.setColor(new Color(30, 24, 8));
        g2.setFont(FONT_TITULEK);
        int y = by + pad - 2 + fmT.getAscent();
        g2.drawString(titulek, bx + pad, y);
        g2.setFont(FONT_TEXT);
        g2.setColor(new Color(70, 56, 16));
        g2.drawString(text, bx + pad, y + fmX.getHeight());
        g2.dispose();
    }
}
