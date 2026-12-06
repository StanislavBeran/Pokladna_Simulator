package cz.pokladna.simulator.ui;

import cz.pokladna.simulator.io.*;
import cz.pokladna.simulator.model.Obtiznost;

import javax.swing.*;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class NovaHraMenu extends JPanel {
    private Menu hlavniOkno;

    public NovaHraMenu(Menu okno) {
        this.hlavniOkno = okno;
        setLayout(new BorderLayout());

        Menu.BackgroundPanel bgPanel = okno.new BackgroundPanel("/pozadi.png");
        bgPanel.setLayout(new GridBagLayout());

        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setOpaque(false);

        addLabel(container, "Zadejte název tvého obchodu:");
        container.add(Box.createVerticalStrut(5));

        JTextField txtNazev = new JTextField();
        txtNazev.setMaximumSize(new Dimension(300, 36));
        txtNazev.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        txtNazev.setBackground(new Color(42, 42, 54));
        txtNazev.setForeground(Color.WHITE);
        txtNazev.setCaretColor(Color.WHITE);
        txtNazev.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 90), 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        txtNazev.setAlignmentX(Component.CENTER_ALIGNMENT);
        container.add(txtNazev);
        container.add(Box.createVerticalStrut(14));

        addLabel(container, "Vyber pozici pro uložení:");
        container.add(Box.createVerticalStrut(5));
        JComboBox<String> cbSlot = vytvorComboBox(new String[]{"Pozice 1", "Pozice 2", "Pozice 3"});
        container.add(cbSlot);
        container.add(Box.createVerticalStrut(14));

        addLabel(container, "Obtížnost:");
        container.add(Box.createVerticalStrut(5));
        VyberObtiznosti vyberObtiznosti = new VyberObtiznosti();
        container.add(vyberObtiznosti);
        container.add(Box.createVerticalStrut(24));

        JButton btnVytvorit = Menu.vytvorTlacitko("Vytvořit hru");
        btnVytvorit.addActionListener(e -> {
            String surovyNazev = txtNazev.getText().trim();
            int indexSlotu = cbSlot.getSelectedIndex() + 1;
            Obtiznost obtiznost = vyberObtiznosti.getVybrana();

            if (!surovyNazev.isEmpty()) {
                String jmenoHry = SpravceSouboru.ocistiJmeno(surovyNazev);
                List<Integer> startovniZbozi = new ArrayList<>();
                startovniZbozi.add(16);
                SpravceSouboru.ulozHruDoSouboru(indexSlotu, jmenoHry, "0", 0, "000000",
                        startovniZbozi, "obchod_theme", new ArrayList<>(List.of("obchod_theme")), obtiznost);
                PokladnaSimulator simulator = hlavniOkno.getSimulator();
                simulator.nastavObtiznost(obtiznost);
                simulator.nactiPenize(0);
                simulator.nactiXp(0);
                simulator.nactiVylepseni("000000");
                simulator.nactiOdemceneZbozi(startovniZbozi);
                simulator.nactiStatistiky(0, 0, 0, 0, 1, 0, 0);
                simulator.nastavDetailyHry(indexSlotu, jmenoHry, "obchod_theme", null);
                SpravceZvuku.zastav("obchodak_theme_sound");
                SpravceZvuku.prehraj("hra_hudba_v_pozadi", "obchod_theme", 0, true);
                hlavniOkno.zobrazObrazovku("POKLADNA_SIMULATOR");
                simulator.zahajTutorial();
            } else {
                JOptionPane.showMessageDialog(this, "Musíš zadat název!");
            }
        });

        JButton btnZpet = Menu.vytvorTlacitko("Zpět do menu");
        btnZpet.addActionListener(e -> hlavniOkno.zobrazObrazovku("HLAVNI_MENU"));

        container.add(btnVytvorit);
        container.add(Box.createVerticalStrut(10));
        container.add(btnZpet);

        bgPanel.add(container);
        add(bgPanel, BorderLayout.CENTER);
    }

    private static class VyberObtiznosti extends JComponent {
        private static final int SIRKA = 300;
        private static final int VYSKA_ZALOZKY = 38;
        private static final int MEZERA = 8;
        private static final int PAD = 14;
        private static final int RADEK_STATISTIKY = 22;
        private static final Font FONT_ZALOZKA = new Font("Segoe UI", Font.BOLD, 14);
        private static final Font FONT_NAZEV = new Font("Segoe UI", Font.BOLD, 17);
        private static final Font FONT_POPIS = new Font("Segoe UI", Font.PLAIN, 13);
        private static final Font FONT_STATISTIKA = new Font("Segoe UI", Font.PLAIN, 13);
        private static final Font FONT_HODNOTA = new Font("Segoe UI", Font.BOLD, 13);

        private final Obtiznost[] hodnoty = Obtiznost.values();
        private int vybrana = Obtiznost.VYCHOZI.ordinal();
        private int nad = -1;

        VyberObtiznosti() {
            setFocusable(true);
            setAlignmentX(Component.CENTER_ALIGNMENT);
            setName("Obtížnost");

            java.awt.event.MouseAdapter mys = new java.awt.event.MouseAdapter() {
                @Override
                public void mouseMoved(java.awt.event.MouseEvent e) {
                    int index = zalozkaNa(e.getX(), e.getY());
                    if (index != nad) {
                        nad = index;
                        setCursor(index >= 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                        repaint();
                    }
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    nad = -1;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }

                @Override
                public void mousePressed(java.awt.event.MouseEvent e) {
                    requestFocusInWindow();
                    int index = zalozkaNa(e.getX(), e.getY());
                    if (index >= 0) vyber(index);
                }
            };
            addMouseListener(mys);
            addMouseMotionListener(mys);

            getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("LEFT"), "predchozi");
            getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("RIGHT"), "dalsi");
            getActionMap().put("predchozi", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { vyber(vybrana - 1); }
            });
            getActionMap().put("dalsi", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { vyber(vybrana + 1); }
            });
        }

        Obtiznost getVybrana() {
            return hodnoty[vybrana];
        }

        private void vyber(int index) {
            int novy = Math.max(0, Math.min(hodnoty.length - 1, index));
            if (novy != vybrana) {
                vybrana = novy;
                repaint();
            }
        }

        private int sirkaZalozky() {
            return (SIRKA - (hodnoty.length - 1) * MEZERA) / hodnoty.length;
        }

        private int zalozkaNa(int x, int y) {
            if (y < 0 || y > VYSKA_ZALOZKY) return -1;
            int sirka = sirkaZalozky();
            for (int i = 0; i < hodnoty.length; i++) {
                int zacatek = i * (sirka + MEZERA);
                if (x >= zacatek && x < zacatek + sirka) return i;
            }
            return -1;
        }

        private static Color barva(Obtiznost o) {
            switch (o) {
                case LEHKA: return Vzhled.ZELENA;
                case TEZKA: return Vzhled.CERVENA;
                default: return Vzhled.AKCENT;
            }
        }

        private static String zmena(double nasobic) {
            long procent = Math.round(Math.abs(nasobic - 1.0) * 100);
            if (procent == 0) return "běžná";
            return (nasobic > 1.0 ? "+" : "−") + procent + " %";
        }

        private int vyskaKarty() {
            FontMetrics fmPopis = getFontMetrics(FONT_POPIS);
            int nejviceRadku = 1;
            for (Obtiznost o : hodnoty) {
                nejviceRadku = Math.max(nejviceRadku, Vzhled.zalom(o.getPopis(), fmPopis, SIRKA - 2 * PAD).size());
            }
            return PAD + getFontMetrics(FONT_NAZEV).getHeight() + 4 + nejviceRadku * fmPopis.getHeight()
                    + 12 + 3 * RADEK_STATISTIKY + PAD - 4;
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(SIRKA, VYSKA_ZALOZKY + 10 + vyskaKarty());
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Vzhled.vyhlazene(g);
            Obtiznost aktualni = hodnoty[vybrana];
            Color barvaAktualni = barva(aktualni);

            int sirka = sirkaZalozky();
            g2.setFont(FONT_ZALOZKA);
            FontMetrics fmZ = g2.getFontMetrics();
            for (int i = 0; i < hodnoty.length; i++) {
                int x = i * (sirka + MEZERA);
                boolean aktivni = i == vybrana;
                Color pozadi = aktivni ? barva(hodnoty[i]) : (i == nad ? Vzhled.PANEL_HOVER : Vzhled.PANEL_SVETLY);
                g2.setColor(pozadi);
                g2.fill(new java.awt.geom.RoundRectangle2D.Float(x, 0, sirka, VYSKA_ZALOZKY, 12, 12));
                g2.setColor(aktivni ? Color.WHITE : Vzhled.TEXT);
                String text = hodnoty[i].getNazev();
                g2.drawString(text, x + (sirka - fmZ.stringWidth(text)) / 2,
                        (VYSKA_ZALOZKY + fmZ.getAscent() - fmZ.getDescent()) / 2);
                if (aktivni && isFocusOwner()) {
                    g2.setColor(new Color(255, 255, 255, 170));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.draw(new java.awt.geom.RoundRectangle2D.Float(2, 2, sirka - 4, VYSKA_ZALOZKY - 4, 10, 10));
                    g2.setStroke(new BasicStroke(1f));
                }
            }

            int kartaY = VYSKA_ZALOZKY + 10;
            int kartaH = vyskaKarty();
            g2.setColor(new Color(24, 27, 36, 245));
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(0, kartaY, SIRKA, kartaH, 14, 14));
            g2.setColor(new Color(barvaAktualni.getRed(), barvaAktualni.getGreen(), barvaAktualni.getBlue(), 170));
            g2.draw(new java.awt.geom.RoundRectangle2D.Float(0.5f, kartaY + 0.5f, SIRKA - 1, kartaH - 1, 14, 14));
            g2.setColor(barvaAktualni);
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(PAD, kartaY + 9, 4, getFontMetrics(FONT_NAZEV).getHeight() - 2, 4, 4));

            g2.setFont(FONT_NAZEV);
            FontMetrics fmN = g2.getFontMetrics();
            int y = kartaY + PAD + fmN.getAscent() - 4;
            g2.setColor(Vzhled.TEXT);
            g2.drawString(aktualni.getNazev(), PAD + 12, y);

            g2.setFont(FONT_POPIS);
            FontMetrics fmP = g2.getFontMetrics();
            g2.setColor(new Color(204, 208, 220));
            y = kartaY + PAD + fmN.getHeight() + 4 - 4;
            for (String radek : Vzhled.zalom(aktualni.getPopis(), fmP, SIRKA - 2 * PAD)) {
                y += fmP.getHeight();
                g2.drawString(radek, PAD, y);
            }

            int radkyPopisu = 1;
            for (Obtiznost o : hodnoty) {
                radkyPopisu = Math.max(radkyPopisu, Vzhled.zalom(o.getPopis(), fmP, SIRKA - 2 * PAD).size());
            }
            int oddelovacY = kartaY + PAD + fmN.getHeight() + 4 + radkyPopisu * fmP.getHeight() + 4;
            g2.setColor(new Color(255, 255, 255, 28));
            g2.drawLine(PAD, oddelovacY, SIRKA - PAD, oddelovacY);

            String[] popisky = {"Trpělivost zákazníků", "Cíle směn", "Srážka za chybu v kontrole"};
            String[] hodnotyText = {
                    zmena(aktualni.getNasobicTrpelivosti()),
                    zmena(aktualni.getNasobicCile()),
                    Math.round(aktualni.getSrazkaZaSpatnouKontrolu() * 100) + " % tržby"
            };
            FontMetrics fmS = g2.getFontMetrics(FONT_STATISTIKA);
            FontMetrics fmH = g2.getFontMetrics(FONT_HODNOTA);
            int radekY = oddelovacY + 8;
            for (int i = 0; i < popisky.length; i++) {
                int zakladna = radekY + (RADEK_STATISTIKY + fmS.getAscent() - fmS.getDescent()) / 2;
                g2.setFont(FONT_STATISTIKA);
                g2.setColor(new Color(170, 176, 192));
                g2.drawString(popisky[i], PAD, zakladna);
                g2.setFont(FONT_HODNOTA);
                g2.setColor(Vzhled.TEXT);
                g2.drawString(hodnotyText[i], SIRKA - PAD - fmH.stringWidth(hodnotyText[i]), zakladna);
                radekY += RADEK_STATISTIKY;
            }
            g2.dispose();
        }
    }

    private void addLabel(JPanel parent, String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lbl.setForeground(new Color(190, 190, 205));
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        parent.add(lbl);
    }

    private JComboBox<String> vytvorComboBox(String[] polozky) {
        JComboBox<String> cb = new JComboBox<String>(polozky) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setPaint(new GradientPaint(0, 0, new Color(52, 52, 65), 0, h, new Color(33, 33, 44)));
                g2.fillRoundRect(0, 0, w, h, 8, 8);
                g2.setColor(new Color(255, 255, 255, 40));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 8, 8);
                Object sel = getSelectedItem();
                if (sel != null) {
                    g2.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                    g2.setColor(Color.WHITE);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(sel.toString(), 10, (h + fm.getAscent() - fm.getDescent()) / 2);
                }
                int ax = w - 20, ay = h / 2;
                g2.setColor(new Color(180, 180, 200));
                g2.fillPolygon(new int[]{ax, ax + 10, ax + 5}, new int[]{ay - 3, ay - 3, ay + 4}, 3);
                g2.dispose();
            }
        };
        cb.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setBorder(null);
                b.setVisible(false);
                return b;
            }
            @Override protected ComboPopup createPopup() {
                BasicComboPopup popup = new BasicComboPopup(comboBox) {
                    @Override
                    protected void configureList() {
                        super.configureList();
                        list.setBackground(new Color(42, 42, 54));
                        list.setForeground(Color.WHITE);
                        list.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                        list.setSelectionBackground(new Color(55, 110, 200));
                        list.setSelectionForeground(Color.WHITE);
                        list.setBorder(null);
                    }
                };
                popup.setBorder(BorderFactory.createLineBorder(new Color(70, 70, 90), 1));
                return popup;
            }
        });
        cb.setOpaque(false);
        cb.setBorder(null);
        cb.setFocusable(false);
        cb.setMaximumSize(new Dimension(300, 36));
        cb.setPreferredSize(new Dimension(300, 36));
        cb.setAlignmentX(Component.CENTER_ALIGNMENT);
        return cb;
    }
}
