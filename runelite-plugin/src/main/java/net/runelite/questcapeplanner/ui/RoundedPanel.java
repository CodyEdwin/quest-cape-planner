package net.runelite.questcapeplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * Rounded card panel with a flat or vertical gradient fill and optional 1px border.
 * Uses {@link VStackLayout} for its children and an internal padding border.
 */
public class RoundedPanel extends JPanel {
    private final Color fillTop;
    private final Color fillBottom;
    private final Color borderColor;
    private final int radius;

    public RoundedPanel(Color fill, Color borderColor, int radius, int gap, Insets padding) {
        this(fill, null, borderColor, radius, gap, padding);
    }

    public RoundedPanel(Color fillTop, Color fillBottom, Color borderColor, int radius,
                        int gap, Insets padding) {
        this.fillTop = fillTop;
        this.fillBottom = fillBottom;
        this.borderColor = borderColor;
        this.radius = radius;
        setOpaque(false);
        setLayout(new VStackLayout(gap));
        setBorder(BorderFactory.createEmptyBorder(padding.top, padding.left, padding.bottom, padding.right));
    }

    public static RoundedPanel surface(int gap, int pad) {
        return new RoundedPanel(Palette.SURFACE, Palette.BORDER, 14, gap, new Insets(pad, pad, pad, pad));
    }

    public static RoundedPanel elevated(int gap, int pad) {
        return new RoundedPanel(Palette.ELEVATED, Palette.BORDER, 14, gap, new Insets(pad, pad, pad, pad));
    }

    public static RoundedPanel hero(int gap, int pad) {
        return new RoundedPanel(Palette.HERO_TOP, Palette.HERO_BOTTOM, Palette.HERO_BORDER, 18, gap,
                new Insets(pad, pad, pad, pad));
    }

    public static RoundedPanel option(int gap, int pad) {
        return new RoundedPanel(Palette.ELEVATED, Palette.BORDER, 11, gap, new Insets(pad, pad, pad, pad));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            g2.dispose();
            return;
        }
        if (fillBottom != null) {
            g2.setPaint(new GradientPaint(0, 0, fillTop, w, h, fillBottom));
        } else {
            g2.setColor(fillTop);
        }
        g2.fillRoundRect(0, 0, w - 1, h - 1, radius * 2, radius * 2);
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius * 2, radius * 2);
        }
        g2.dispose();
    }
}
