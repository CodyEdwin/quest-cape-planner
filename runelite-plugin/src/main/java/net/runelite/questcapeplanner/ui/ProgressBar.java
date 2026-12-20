package net.runelite.questcapeplanner.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Slim custom progress bar with rounded ends. */
public final class ProgressBar extends JComponent {
    private double fraction;
    private Color fillColor;
    private final Color trackColor;
    private final int thickness;

    public ProgressBar(int thickness, Color fillColor, Color trackColor) {
        this.thickness = Math.max(3, thickness);
        this.fillColor = fillColor;
        this.trackColor = trackColor;
        setOpaque(false);
        setPreferredSize(new Dimension(100, this.thickness));
        setMinimumSize(new Dimension(20, this.thickness));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, this.thickness));
    }

    public void setFraction(double fraction) {
        double clamped = Math.max(0.0, Math.min(1.0, fraction));
        if (this.fraction != clamped) {
            this.fraction = clamped;
            repaint();
        }
    }

    public void setFillColor(Color color) {
        if (color != null && !color.equals(fillColor)) {
            fillColor = color;
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(trackColor);
        g2.fillRoundRect(0, 0, w, h, h, h);
        if (fraction > 0.0) {
            int fillWidth = (int) Math.round(w * fraction);
            fillWidth = Math.max(h, Math.min(w, fillWidth));
            g2.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, h, h));
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, fillWidth, h, h, h);
        }
        g2.dispose();
    }
}
