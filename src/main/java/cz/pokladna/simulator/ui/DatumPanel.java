package cz.pokladna.simulator.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.util.function.Supplier;

public class DatumPanel extends JPanel {

    private static final String[] DNY = {"po", "út", "st", "čt", "pá", "so", "ne"};

    private final Supplier<LocalDate> zdrojData;

    public DatumPanel(Supplier<LocalDate> zdrojData) {
        this.zdrojData = zdrojData;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        LocalDate datum = zdrojData.get();
        if (datum == null) return;
        Graphics2D g2 = Vzhled.vyhlazene(g);
        int w = getWidth(), h = getHeight();

        g2.setColor(new Color(18, 21, 28, 225));
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
        g2.setColor(new Color(255, 255, 255, 30));
        g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, h, h));

        int d = (int) (h * 0.56);
        int ix = (int) (h * 0.32), iy = (h - d) / 2;
        g2.setColor(new Color(236, 238, 244));
        g2.fill(new RoundRectangle2D.Float(ix, iy, d, d, d * 0.25f, d * 0.25f));
        g2.setColor(Vzhled.CERVENA);
        Shape puvodni = g2.getClip();
        g2.clip(new RoundRectangle2D.Float(ix, iy, d, d, d * 0.25f, d * 0.25f));
        g2.fillRect(ix, iy, d, (int) (d * 0.32));
        g2.setClip(puvodni);
        g2.setColor(new Color(60, 66, 80));
        g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(6, (int) (d * 0.5))));
        String den = String.valueOf(datum.getDayOfMonth());
        FontMetrics fmD = g2.getFontMetrics();
        g2.drawString(den, ix + (d - fmD.stringWidth(den)) / 2, iy + d - (int) (d * 0.12));

        String text = DNY[datum.getDayOfWeek().getValue() - 1] + " " + datum.getDayOfMonth() + ". "
                + datum.getMonthValue() + ". " + datum.getYear();
        Font font = new Font("Segoe UI", Font.BOLD, Math.max(9, (int) (h * 0.46)));
        FontMetrics fm = g2.getFontMetrics(font);
        g2.setFont(font);
        g2.setColor(Vzhled.TEXT);
        g2.drawString(text, ix + d + (int) (h * 0.3), (h + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }
}
