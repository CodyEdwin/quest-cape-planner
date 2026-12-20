package net.runelite.questcapeplanner.ui;

import com.questcape.core.model.Skill;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.requirements.QuestCapeRequirements;
import net.runelite.client.ui.PluginPanel;
import net.runelite.questcapeplanner.data.CharacterSnapshot;
import net.runelite.questcapeplanner.data.CharacterTracker;
import net.runelite.questcapeplanner.data.TrackedCharacter;
import net.runelite.questcapeplanner.plan.LivePlan;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Point;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * RuneLite sidebar panel and controller for live character tracking. No profiles:
 * the panel shows a login prompt until RuneLite reports a logged-in character, then
 * renders a live plan from the character's real levels. The first snapshot for a
 * character is saved as its baseline, and every level gained afterwards counts
 * toward progress. All public callbacks must be invoked on the Swing EDT.
 */
public final class QuestCapePanel extends PluginPanel {
    private static final int FLASH_DURATION_MS = 7000;
    private static final long XP_ONLY_RENDER_INTERVAL_MS = 3000L;

    private final CharacterTracker tracker;
    private final QuestCapePlanner planner;
    private final QuestCapeRequirements requirements;

    private final ScrollableContent content;
    private final JScrollPane scrollPane;
    private final Set<Skill> expandedSkills = new LinkedHashSet<>();

    private PlanView currentPlanView;
    private CharacterSnapshot currentSnapshot;
    private TrackedCharacter currentCharacter;
    private LivePlan livePlan;
    private String flashMessage;
    private Timer flashTimer;
    private long lastXpRenderAt;
    private boolean disposed;

    private final PlanView.Listener planListener = new PlanView.Listener() {
        @Override
        public void onGoalToggled(Skill skill) {
            if (!expandedSkills.remove(skill)) {
                expandedSkills.add(skill);
            }
            clearFlash();
            renderPlan(true);
        }

        @Override
        public void onNextStep(Skill skill) {
            expandedSkills.add(skill);
            clearFlash();
            renderPlan(true);
            scrollToGoalAfterLayout(skill);
        }
    };

    public QuestCapePanel(CharacterTracker tracker, QuestCapePlanner planner,
                          QuestCapeRequirements requirements) {
        super(false);
        this.tracker = tracker;
        this.planner = planner;
        this.requirements = requirements;

        setLayout(new BorderLayout());
        setBackground(Palette.BG);

        content = new ScrollableContent(new VStackLayout(10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 16, 10));

        scrollPane = new JScrollPane(content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setBackground(Palette.BG);
        scrollPane.getViewport().setBackground(Palette.BG);
        ThinScrollBarUI.install(scrollPane.getVerticalScrollBar());
        add(scrollPane, BorderLayout.CENTER);

        renderPlan(false);
    }

    /** Stops timers and ignores any callbacks posted after plugin shutdown. */
    public void dispose() {
        disposed = true;
        if (flashTimer != null) {
            flashTimer.stop();
            flashTimer = null;
        }
    }

    // ------------------------------------------------------------------
    // Callbacks from the plugin (EDT)
    // ------------------------------------------------------------------

    /** RuneLite is at the login screen (or logged out): show the login prompt. */
    public void onLoggedOut() {
        if (disposed || (currentSnapshot == null && livePlan == null)) {
            return;
        }
        currentSnapshot = null;
        currentCharacter = null;
        livePlan = null;
        expandedSkills.clear();
        clearFlash();
        lastXpRenderAt = 0L;
        renderPlan(false);
    }

    /**
     * A fresh reading of the logged-in character's real levels, XP and quest points.
     * The first reading for a character creates its baseline; later readings update the
     * plan, tick checklist steps automatically and bump progress for each new level.
     */
    public void onCharacterSnapshot(CharacterSnapshot snapshot) {
        if (disposed || snapshot == null) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean hadCharacter = currentSnapshot != null && currentCharacter != null;
        boolean sameCharacter = hadCharacter
                && currentSnapshot.name().equalsIgnoreCase(snapshot.name());
        boolean firstTime = tracker.find(snapshot.name()) == null;
        TrackedCharacter character = tracker.ensure(snapshot.name(), snapshot.stats(), now);
        LivePlan newPlan = LivePlan.build(character, snapshot, planner, requirements);

        List<String> gained = new ArrayList<>();
        boolean levelsChanged = !sameCharacter;
        boolean questPointsChanged = !sameCharacter || currentSnapshot == null
                || currentSnapshot.questPoints() != snapshot.questPoints();
        if (sameCharacter && currentSnapshot != null) {
            for (Skill skill : Skill.values()) {
                int before = currentSnapshot.stats().level(skill);
                int after = snapshot.stats().level(skill);
                if (after > before) {
                    gained.add(skill.displayName() + " " + after);
                    levelsChanged = true;
                } else if (after < before) {
                    levelsChanged = true;
                }
            }
        }

        currentSnapshot = snapshot;
        currentCharacter = character;
        livePlan = newPlan;

        if (!sameCharacter) {
            expandedSkills.clear();
            clearFlash();
            if (firstTime) {
                setFlash(startTrackingMessage(newPlan));
            }
            lastXpRenderAt = now;
            renderPlan(false);
            return;
        }

        if (!gained.isEmpty()) {
            setFlash(levelUpMessage(gained, newPlan));
        }
        if (levelsChanged || questPointsChanged) {
            lastXpRenderAt = now;
            renderPlan(true);
            return;
        }

        // XP-only changes: refresh remaining-XP labels at a calm interval.
        if (now - lastXpRenderAt >= XP_ONLY_RENDER_INTERVAL_MS) {
            lastXpRenderAt = now;
            renderPlan(true);
        }
    }

    // ------------------------------------------------------------------
    // Messages
    // ------------------------------------------------------------------

    private static String startTrackingMessage(LivePlan plan) {
        if (plan.allSkillTargetsMet()) {
            return "Tracking started for " + plan.character().name()
                    + " - all skill targets are already met!";
        }
        return "Tracking started for " + plan.character().name() + " \u00b7 "
                + plan.initialLevelsNeeded()
                + " levels to the Quest Cape. Every level you gain from now on counts toward progress.";
    }

    private static String levelUpMessage(List<String> gained, LivePlan plan) {
        if (plan.allSkillTargetsMet()) {
            return "All skill targets met! Finish any remaining quests and requirements to claim the cape.";
        }
        String progress = plan.initialLevelsNeeded() > 0
                ? " \u00b7 " + plan.levelsGained() + " of " + plan.initialLevelsNeeded() + " levels gained"
                : "";
        if (gained.size() == 1) {
            return "Level up! " + gained.get(0) + progress;
        }
        return "Level up! +" + gained.size() + " levels" + progress;
    }

    // ------------------------------------------------------------------
    // Rendering and scrolling
    // ------------------------------------------------------------------

    private void renderPlan(boolean preserveScroll) {
        if (disposed) {
            return;
        }
        Point previous = preserveScroll ? scrollPane.getViewport().getViewPosition() : null;
        currentPlanView = new PlanView(livePlan, expandedSkills, flashMessage,
                tracker.trackedCount(), planListener);
        setContent(currentPlanView, previous);
    }

    private void setContent(JComponent view, Point scrollPosition) {
        content.removeAll();
        content.add(view);
        content.revalidate();
        content.repaint();
        SwingUtilities.invokeLater(() -> {
            if (disposed) {
                return;
            }
            content.validate();
            scrollPane.validate();
            JViewport viewport = scrollPane.getViewport();
            if (scrollPosition == null) {
                viewport.setViewPosition(new Point(0, 0));
            } else {
                int maxY = Math.max(0, content.getHeight() - viewport.getExtentSize().height);
                viewport.setViewPosition(new Point(0, Math.min(scrollPosition.y, maxY)));
            }
        });
    }

    private void scrollToGoalAfterLayout(final Skill skill) {
        SwingUtilities.invokeLater(() -> {
            if (disposed || currentPlanView == null) {
                return;
            }
            JComponent card = currentPlanView.goalComponent(skill);
            if (card == null) {
                return;
            }
            content.validate();
            Point location = SwingUtilities.convertPoint(card, 0, 0, content);
            JViewport viewport = scrollPane.getViewport();
            int maxY = Math.max(0, content.getHeight() - viewport.getExtentSize().height);
            int targetY = Math.max(0, Math.min(location.y - 6, maxY));
            viewport.setViewPosition(new Point(0, targetY));
        });
    }

    private void setFlash(String message) {
        if (flashTimer != null) {
            flashTimer.stop();
        }
        flashMessage = message;
        flashTimer = new Timer(FLASH_DURATION_MS, e -> {
            flashTimer = null;
            flashMessage = null;
            if (!disposed && livePlan != null) {
                renderPlan(true);
            }
        });
        flashTimer.setRepeats(false);
        flashTimer.start();
    }

    private void clearFlash() {
        if (flashTimer != null) {
            flashTimer.stop();
            flashTimer = null;
        }
        flashMessage = null;
    }
}
