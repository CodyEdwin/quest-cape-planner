package net.runelite.questcapeplanner.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/** Paints the Quest Cape Planner shield-and-check icon for the sidebar nav and panel header. */
public final class Icons {
    private static final Path2D.Double OUTER_SHIELD = shield(2.3, 1.1, 13.7, 7.7, 14.9);
    private static final Path2D.Double INNER_SHIELD = shield(4.1, 2.9, 11.9, 7.7, 13.0);
    private static final Path2D.Double CHECK = check();

    private Icons() {
    }

    /** 16x16 gold shield with a dark check for RuneLite's navigation button. */
    public static BufferedImage navIcon() {
        return render(16);
    }

    /** Larger brand emblem for the panel header. */
    public static BufferedImage brandIcon(int size) {
        return render(size);
    }

    private static BufferedImage render(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double scale = size / 16.0;
        g.scale(scale, scale);

        g.setColor(Palette.GOLD);
        g.fill(OUTER_SHIELD);
        g.setColor(new Color(0x13, 0x20, 0x2C));
        g.fill(INNER_SHIELD);
        g.setColor(Palette.GOLD_BRIGHT);
        float stroke = size <= 16 ? 1.45f : 1.65f;
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(CHECK);
        g.dispose();
        return image;
    }

    private static Path2D.Double shield(double left, double top, double right, double shoulderY, double bottomY) {
        double cx = (left + right) / 2.0;
        Path2D.Double path = new Path2D.Double();
        path.moveTo(cx, top);
        path.lineTo(right, top + 2.1);
        path.lineTo(right, shoulderY);
        path.curveTo(right, shoulderY + 3.3, right - 2.4, bottomY - 1.4, cx, bottomY);
        path.curveTo(left + 2.4, bottomY - 1.4, left, shoulderY + 3.3, left, shoulderY);
        path.lineTo(left, top + 2.1);
        path.closePath();
        return path;
    }

    private static Path2D.Double check() {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(5.5, 7.9);
        path.lineTo(7.3, 9.7);
        path.lineTo(10.9, 5.4);
        return path;
    }
}
