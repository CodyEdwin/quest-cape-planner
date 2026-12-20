package net.runelite.questcapeplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Flat rounded button with custom colours, hover/pressed states and Nerd Font text. */
public final class FlatButton extends JButton {
    private final Color fill;
    private final Color hoverFill;
    private final Color pressedFill;
    private final Color normalForeground;
    private final Color disabledForeground;
    private final Color borderColor;
    private final int radius;

    FlatButton(String text, Color fill, Color hoverFill, Color pressedFill,
               Color foreground, Color disabledForeground, Color borderColor,
               int radius, Font font, int padV, int padH) {
        super(text);
        this.fill = fill;
        this.hoverFill = hoverFill;
        this.pressedFill = pressedFill;
        this.normalForeground = foreground;
        this.disabledForeground = disabledForeground;
        this.borderColor = borderColor;
        this.radius = radius;
        setFont(font);
        setForeground(foreground);
        setFocusPainted(false);
        setFocusable(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(padV, padH, padV, padH));
    }

    public static FlatButton primary(String text) {
        return new FlatButton(text, Palette.GOLD, Palette.GOLD_BRIGHT, Palette.GOLD_PRESSED,
                Palette.ON_GOLD, new Color(0x8A, 0x7A, 0x55), null,
                12, QuestFonts.bold(11.5f), 8, 10);
    }

    public static FlatButton outline(String text, Color fg, Color border, Color hoverBg) {
        return new FlatButton(text, Palette.ELEVATED, hoverBg, Palette.ROW_HOVER,
                fg, Palette.TEXT3, border, 10, QuestFonts.bold(10.5f), 6, 8);
    }

    public static FlatButton outline(String text) {
        return outline(text, Palette.TEXT, Palette.BORDER_STRONG, Palette.ROW_HOVER);
    }

    public static FlatButton teal(String text) {
        return new FlatButton(text, Palette.TEAL_CONTAINER, new Color(0x18, 0x44, 0x3F), new Color(0x0D, 0x28, 0x25),
                Palette.TEAL, Palette.TEXT3, Palette.TEAL_BORDER, 10, QuestFonts.bold(10.5f), 6, 8);
    }

    public static FlatButton compact(String text) {
        return new FlatButton(text, Palette.ELEVATED, Palette.ROW_HOVER, Palette.ROW,
                Palette.TEXT, Palette.TEXT3, Palette.BORDER, 9, QuestFonts.bold(9.5f), 5, 3);
    }

    public static FlatButton compactDanger(String text) {
        return new FlatButton(text, Palette.ELEVATED, Palette.ERROR_CONTAINER, Palette.ERROR_CONTAINER,
                Palette.ERROR, Palette.TEXT3, Palette.ERROR_BORDER, 9, QuestFonts.bold(9.5f), 5, 3);
    }

    public static FlatButton squarePlus(String glyph) {
        FlatButton button = new FlatButton(glyph, Palette.ELEVATED, Palette.ROW_HOVER, Palette.ROW,
                Palette.GOLD_BRIGHT, Palette.TEXT3, Palette.BORDER_STRONG, 9, QuestFonts.bold(13f), 4, 4);
        button.setPreferredSize(new java.awt.Dimension(30, 30));
        button.setMinimumSize(new java.awt.Dimension(30, 30));
        button.setMaximumSize(new java.awt.Dimension(30, 30));
        return button;
    }

    public static FlatButton danger(String text) {
        return new FlatButton(text, Palette.ERROR, Palette.ERROR_HOVER, Palette.ERROR_PRESSED,
                Palette.ON_ERROR, new Color(0x8A, 0x6A, 0x68), null,
                10, QuestFonts.bold(10.5f), 6, 8);
    }

    public static FlatButton ghost(String text, Color fg) {
        return new FlatButton(text, null, Palette.ROW_HOVER, Palette.ROW,
                fg, Palette.TEXT3, null, 10, QuestFonts.bold(10.5f), 6, 8);
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (normalForeground == null) {
            return;
        }
        setForeground(enabled ? normalForeground : disabledForeground);
        setCursor(enabled ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        Color bg;
        if (!isEnabled()) {
            bg = Palette.dim(fill);
        } else if (getModel().isPressed()) {
            bg = pressedFill;
        } else if (getModel().isRollover()) {
            bg = hoverFill;
        } else {
            bg = fill;
        }
        if (bg != null) {
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius * 2, radius * 2);
        }
        if (borderColor != null) {
            g2.setColor(isEnabled() ? borderColor : Palette.BORDER);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius * 2, radius * 2);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
