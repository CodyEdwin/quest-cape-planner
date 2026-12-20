package net.runelite.questcapeplanner.ui;

import java.awt.Color;

/** Dark gold/teal palette matching the Android Quest Cape Planner app. */
public final class Palette {
    private Palette() {
    }

    public static final Color BG = new Color(0x0C, 0x12, 0x19);
    public static final Color SURFACE = new Color(0x14, 0x1D, 0x27);
    public static final Color ELEVATED = new Color(0x1B, 0x28, 0x35);
    public static final Color ROW = new Color(0x1E, 0x2B, 0x39);
    public static final Color ROW_HOVER = new Color(0x25, 0x36, 0x47);
    public static final Color BORDER = new Color(0x28, 0x38, 0x48);
    public static final Color BORDER_STRONG = new Color(0x36, 0x50, 0x67);

    public static final Color GOLD = new Color(0xE8, 0xB4, 0x4A);
    public static final Color GOLD_BRIGHT = new Color(0xF6, 0xC8, 0x5F);
    public static final Color GOLD_DIM = new Color(0x9C, 0x7B, 0x33);
    public static final Color GOLD_PRESSED = new Color(0xC8, 0x92, 0x2E);
    public static final Color GOLD_CONTAINER = new Color(0x33, 0x28, 0x0E);
    public static final Color CHIP_BG = new Color(0x22, 0x32, 0x44);
    public static final Color TEAL = new Color(0x4F, 0xB9, 0xA9);
    public static final Color TEAL_BORDER = new Color(0x2C, 0x6E, 0x67);
    public static final Color TEAL_CONTAINER = new Color(0x12, 0x33, 0x2F);
    public static final Color SUCCESS = new Color(0x5B, 0xC9, 0x8C);
    public static final Color ERROR = new Color(0xF0, 0x7A, 0x75);
    public static final Color ERROR_HOVER = new Color(0xF5, 0x92, 0x8E);
    public static final Color ERROR_PRESSED = new Color(0xC2, 0x5F, 0x5A);
    public static final Color ERROR_CONTAINER = new Color(0x3A, 0x1B, 0x1D);
    public static final Color ERROR_BORDER = new Color(0x6E, 0x33, 0x35);

    public static final Color TEXT = new Color(0xF4, 0xEF, 0xE4);
    public static final Color TEXT2 = new Color(0xA8, 0xB6, 0xC4);
    public static final Color TEXT3 = new Color(0x74, 0x87, 0x9A);
    public static final Color ON_GOLD = new Color(0x1A, 0x14, 0x08);
    public static final Color ON_ERROR = new Color(0x2A, 0x0F, 0x10);
    public static final Color WHITE = new Color(0xFF, 0xFF, 0xFF);

    public static final Color HERO_TOP = new Color(0x24, 0x3A, 0x4D);
    public static final Color HERO_BOTTOM = new Color(0x10, 0x19, 0x22);
    public static final Color HERO_BORDER = new Color(0x34, 0x4C, 0x63);
    public static final Color SCROLL_THUMB = new Color(0x31, 0x46, 0x5B);
    public static final Color SCROLL_THUMB_HOVER = new Color(0x4A, 0x66, 0x82);

    /** Muted version of a fill colour for disabled buttons. */
    public static Color dim(Color color) {
        if (color == null) {
            return null;
        }
        return new Color(
                Math.round(color.getRed() * 0.42f),
                Math.round(color.getGreen() * 0.42f),
                Math.round(color.getBlue() * 0.42f),
                color.getAlpha());
    }
}
