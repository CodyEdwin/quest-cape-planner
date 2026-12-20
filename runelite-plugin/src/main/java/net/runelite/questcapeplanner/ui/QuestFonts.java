package net.runelite.questcapeplanner.ui;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;

/**
 * Loads the bundled JetBrainsMono Nerd Font (Regular + Bold) from the plugin jar.
 * Falls back to logical fonts if the runtime cannot load bundled fonts, so a
 * missing font can never prevent the plugin from starting.
 */
public final class QuestFonts {
    public static final String FAMILY = "JetBrainsMono NF";
    private static final String REGULAR_RESOURCE =
            "/net/runelite/questcapeplanner/fonts/JetBrainsMonoNerdFont-Regular.ttf";
    private static final String BOLD_RESOURCE =
            "/net/runelite/questcapeplanner/fonts/JetBrainsMonoNerdFont-Bold.ttf";

    private static boolean loaded;
    private static Font baseRegular;
    private static Font baseBold;
    private static boolean usingBundledFont;

    private QuestFonts() {
    }

    /** Warms up font loading (safe to call on any thread). */
    public static void register() {
        ensureLoaded();
    }

    /** True when the bundled Nerd Font loaded; exposed for diagnostics. */
    public static synchronized boolean isUsingBundledFont() {
        ensureLoaded();
        return usingBundledFont;
    }

    public static Font regular(float size) {
        ensureLoaded();
        return baseRegular.deriveFont(size);
    }

    public static Font bold(float size) {
        ensureLoaded();
        return baseBold.deriveFont(size);
    }

    private static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        baseRegular = load(REGULAR_RESOURCE);
        baseBold = load(BOLD_RESOURCE);
        usingBundledFont = baseRegular != null && baseBold != null;
        if (baseRegular == null) {
            baseRegular = new Font(Font.MONOSPACED, Font.PLAIN, 12);
        }
        if (baseBold == null) {
            baseBold = baseRegular.deriveFont(Font.BOLD);
        }
        try {
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            ge.registerFont(baseRegular);
            ge.registerFont(baseBold);
        } catch (Throwable ignored) {
            // Registration is only needed for lookups by family name; our code derives directly.
        }
    }

    private static Font load(String resource) {
        try (InputStream in = QuestFonts.class.getResourceAsStream(resource)) {
            if (in == null) {
                return null;
            }
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Throwable t) {
            // Headless/minimal environments may not have a native font backend; fall back gracefully.
            return null;
        }
    }
}
