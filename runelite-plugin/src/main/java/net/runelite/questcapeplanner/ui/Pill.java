package net.runelite.questcapeplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Small rounded pill label used for tags, chips and counters. */
public final class Pill extends JLabel {
    private final Color background;

    public Pill(String text, Color background, Color foreground, float fontSize) {
        super(text);
        this.background = background;
        setOpaque(false);
        setFont(QuestFonts.bold(fontSize));
        setForeground(foreground);
        setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(background);
        int h = getHeight();
        g2.fillRoundRect(0, 0, getWidth() - 1, h - 1, h, h);
        g2.dispose();
        super.paintComponent(g);
    }
}
