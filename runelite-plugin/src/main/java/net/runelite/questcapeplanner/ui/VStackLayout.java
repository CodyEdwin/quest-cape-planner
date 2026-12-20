package net.runelite.questcapeplanner.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/**
 * Vertical stack layout that stretches every visible child to the container's
 * inner width and uses each child's preferred height, separated by a fixed gap.
 * Designed for a fixed-width RuneLite sidebar whose content has width-independent
 * preferred heights (HTML labels use a fixed CSS wrap width).
 */
public final class VStackLayout implements LayoutManager {
    private final int gap;

    public VStackLayout(int gap) {
        this.gap = Math.max(0, gap);
    }

    @Override
    public void addLayoutComponent(String name, Component comp) {
    }

    @Override
    public void removeLayoutComponent(Component comp) {
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        synchronized (parent.getTreeLock()) {
            Insets insets = parent.getInsets();
            int width = parent.getWidth() > 0 ? parent.getWidth() : 230;
            int height = 0;
            int visible = 0;
            for (Component child : parent.getComponents()) {
                if (!child.isVisible()) {
                    continue;
                }
                height += child.getPreferredSize().height;
                visible++;
            }
            if (visible > 1) {
                height += gap * (visible - 1);
            }
            return new Dimension(width, height + insets.top + insets.bottom);
        }
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return preferredLayoutSize(parent);
    }

    @Override
    public void layoutContainer(Container parent) {
        synchronized (parent.getTreeLock()) {
            Insets insets = parent.getInsets();
            int width = Math.max(0, parent.getWidth() - insets.left - insets.right);
            int y = insets.top;
            for (Component child : parent.getComponents()) {
                if (!child.isVisible()) {
                    continue;
                }
                int height = child.getPreferredSize().height;
                child.setBounds(insets.left, y, width, height);
                y += height + gap;
            }
        }
    }
}
