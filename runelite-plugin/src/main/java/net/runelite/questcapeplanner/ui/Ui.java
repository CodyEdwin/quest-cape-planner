package net.runelite.questcapeplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Locale;
import java.util.function.Consumer;

/** Shared Swing helpers: Nerd Font labels and glyphs, HTML wrapping, cards and inputs. */
public final class Ui {
    private Ui() {
    }

    // Nerd Font (Font Awesome) glyphs; all verified present in the bundled JetBrainsMono NF fonts.
    public static final String ICO_SHIELD = "\uf132";
    public static final String ICO_CHECK = "\uf00c";
    public static final String ICO_PLUS = "\uf067";
    public static final String ICO_REFRESH = "\uf021";
    public static final String ICO_EDIT = "\uf040";
    public static final String ICO_TRASH = "\uf1f8";
    public static final String ICO_CHEVRON_DOWN = "\uf078";
    public static final String ICO_CHEVRON_RIGHT = "\uf054";
    public static final String ICO_USER = "\uf007";
    public static final String ICO_CLOCK = "\uf017";
    public static final String ICO_CHECK_CIRCLE = "\uf058";
    public static final String ICO_CIRCLE_O = "\uf10c";
    public static final String ICO_TIMES_CIRCLE = "\uf057";
    public static final String ICO_INFO = "\uf05a";
    public static final String ICO_TROPHY = "\uf091";
    public static final String ICO_SEARCH = "\uf002";
    public static final String ICO_BOOK = "\uf02d";
    public static final String ICO_BOLT = "\uf0e7";
    public static final String ICO_FLAG = "\uf024";
    public static final String ICO_STAR = "\uf005";

    // Fixed HTML wrap widths tuned for the 225px sidebar (242px outer incl. scrollbar).
    public static final int WIDTH_PAGE = 200;
    public static final int WIDTH_CARD = 180;
    public static final int WIDTH_OPTION = 166;
    public static final int WIDTH_GOAL = 126;
    public static final int WIDTH_EXTRA = 152;
    public static final int WIDTH_CHECK = 158;

    public static final String HEX_TEXT = "#F4EFE4";
    public static final String HEX_TEXT2 = "#A8B6C4";
    public static final String HEX_TEXT3 = "#74879A";
    public static final String HEX_GOLD = "#F6C85F";
    public static final String HEX_TEAL = "#4FB9A9";
    public static final String HEX_SUCCESS = "#5BC98C";
    public static final String HEX_ERROR = "#F07A75";

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    /** Escapes text for Swing's HTML renderer. */
    public static String esc(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    /** Wraps plain text in HTML at a fixed pixel width so its preferred height is stable. */
    public static JLabel wrapped(String plainText, Font font, Color color, int width) {
        return rich(esc(plainText), font, color, width);
    }

    /** Wraps an HTML fragment (already escaped where needed) in a fixed-width body. */
    public static JLabel rich(String htmlBody, Font font, Color color, int width) {
        JLabel label = new JLabel("<html><body style='width:" + width + "px; margin:0; padding:0;'>"
                + htmlBody + "</body></html>");
        label.setFont(font);
        label.setForeground(color);
        label.setVerticalAlignment(JLabel.TOP);
        return label;
    }

    /** Centred variant of {@link #rich(String, Font, Color, int)} for empty states. */
    public static JLabel richCenter(String htmlBody, Font font, Color color, int width) {
        JLabel label = new JLabel("<html><body style='width:" + width
                + "px; margin:0; padding:0;'><div align='center'>" + htmlBody
                + "</div></body></html>");
        label.setFont(font);
        label.setForeground(color);
        label.setVerticalAlignment(JLabel.TOP);
        return label;
    }

    public static JPanel centered(Component component) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        panel.setOpaque(false);
        panel.add(component);
        return panel;
    }

    public static String span(String text, String hexColor) {
        return "<span style='color:" + hexColor + "'>" + text + "</span>";
    }

    public static String bold(String html) {
        return "<b>" + html + "</b>";
    }

    public static JLabel eyebrow(String text) {
        JLabel label = new JLabel(text.toUpperCase(Locale.US));
        label.setFont(QuestFonts.bold(9.5f));
        label.setForeground(Palette.GOLD);
        return label;
    }

    public static JComponent divider() {
        JComponent line = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Palette.BORDER);
                g.fillRect(0, 0, getWidth(), 1);
            }
        };
        line.setOpaque(false);
        line.setPreferredSize(new Dimension(10, 1));
        line.setMinimumSize(new Dimension(10, 1));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return line;
    }

    public static JComponent vspace(int height) {
        JComponent space = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                // transparent spacer
            }
        };
        space.setOpaque(false);
        space.setPreferredSize(new Dimension(1, height));
        space.setMinimumSize(new Dimension(1, height));
        space.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return space;
    }

    /** Horizontal flow row (left aligned) for badges, chips and small controls. */
    public static JPanel row(int hgap, Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, hgap, 0));
        row.setOpaque(false);
        for (Component component : components) {
            row.add(component);
        }
        return row;
    }

    public static JPanel indent(Component child, int left) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, left, 0, 0));
        panel.add(child, BorderLayout.CENTER);
        return panel;
    }

    /** Registers a left-click handler on a component and all of its descendants. */
    public static void makeClickable(Component component, Runnable onClick) {
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) {
                    onClick.run();
                }
            }
        });
        if (component instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) component).getComponents()) {
                makeClickable(child, onClick);
            }
        }
    }

    /** Branded panel header with the shield icon and title. */
    public static JPanel appHeader() {
        JPanel header = new JPanel(new BorderLayout(9, 0));
        header.setOpaque(false);
        JLabel icon = new JLabel(new ImageIcon(Icons.brandIcon(32)));
        icon.setPreferredSize(new Dimension(32, 32));
        header.add(icon, BorderLayout.WEST);

        JPanel text = new JPanel(new VStackLayout(1));
        text.setOpaque(false);
        text.add(label("Quest Cape Planner", QuestFonts.bold(13.5f), Palette.TEXT));
        text.add(label("OSRS Quest Cape plans", QuestFonts.regular(9.5f), Palette.TEXT3));
        header.add(text, BorderLayout.CENTER);
        return header;
    }

    /** Custom themed single-line text field with a maximum length. */
    public static JTextField textField(int maxLength) {
        JTextField field = new JTextField();
        field.setFont(QuestFonts.regular(11.5f));
        field.setForeground(Palette.TEXT);
        field.setCaretColor(Palette.GOLD_BRIGHT);
        field.setBackground(Palette.ELEVATED);
        field.setSelectionColor(Palette.GOLD_CONTAINER);
        field.setSelectedTextColor(Palette.TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Palette.BORDER_STRONG, 1, true),
                BorderFactory.createEmptyBorder(7, 8, 7, 8)));
        field.setPreferredSize(new Dimension(170, 32));
        if (maxLength > 0) {
            limitLength(field, maxLength);
        }
        return field;
    }

    private static void limitLength(JTextField field, int max) {
        AbstractDocument document = (AbstractDocument) field.getDocument();
        document.setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
                    throws BadLocationException {
                replace(fb, offset, 0, text, attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                int remaining = max - (fb.getDocument().getLength() - length);
                String addition = text == null ? "" : text;
                if (remaining <= 0) {
                    return;
                }
                if (addition.length() > remaining) {
                    addition = addition.substring(0, remaining);
                }
                super.replace(fb, offset, length, addition, attrs);
            }
        });
    }

    /**
     * Custom themed checkbox whose label accepts an HTML fragment wrapped at {@code width}.
     */
    public static JCheckBox checkBox(String htmlBody, int width, boolean selected, float fontSize,
                                     Consumer<Boolean> onChange) {
        String text = "<html><body style='width:" + width + "px; margin:0; padding:0;'>"
                + htmlBody + "</body></html>";
        JCheckBox box = new JCheckBox(text, selected);
        box.setFont(QuestFonts.regular(fontSize));
        box.setForeground(Palette.TEXT);
        box.setOpaque(false);
        box.setContentAreaFilled(false);
        box.setFocusPainted(false);
        box.setBorderPainted(false);
        box.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        box.setIconTextGap(8);
        box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Icon off = new CheckIcon(false, false);
        Icon offHover = new CheckIcon(false, true);
        Icon on = new CheckIcon(true, false);
        Icon onHover = new CheckIcon(true, true);
        box.setIcon(off);
        box.setRolloverIcon(offHover);
        box.setSelectedIcon(on);
        box.setRolloverSelectedIcon(onHover);
        box.addActionListener(e -> onChange.accept(box.isSelected()));
        return box;
    }

    public static String initialOf(String name, String fallback) {
        String source = name == null ? "" : name.trim();
        if (source.isEmpty() && fallback != null) {
            source = fallback.trim();
        }
        return source.isEmpty() ? "?" : source.substring(0, 1).toUpperCase(Locale.US);
    }

    /** Transparent panel with no layout, used only to space rows manually if needed. */
    public static JComponent spacer() {
        JComponent c = new JPanel();
        c.setOpaque(false);
        return c;
    }
}
