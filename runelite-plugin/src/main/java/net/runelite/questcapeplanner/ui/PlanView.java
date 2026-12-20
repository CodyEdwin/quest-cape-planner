package net.runelite.questcapeplanner.ui;

import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.plan.ExtraRequirement;
import com.questcape.core.plan.PlanStage;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.plan.SkillGoal;
import com.questcape.core.requirements.TrainingOption;
import net.runelite.questcapeplanner.data.TrackedCharacter;
import net.runelite.questcapeplanner.plan.LiveMilestone;
import net.runelite.questcapeplanner.plan.LivePlan;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.Insets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Builds the sidebar views from live character data:
 * - logged out: a "log in to your character" card (no profiles, no forms);
 * - logged in: character card, hero progress (levels gained since the character's
 *   first-seen baseline), "Up next", other requirements (live quest points) and the
 *   staged skill goals with training paths and automatically ticked live checklists.
 */
final class PlanView extends JPanel {
    interface Listener {
        void onGoalToggled(Skill skill);

        void onNextStep(Skill skill);
    }

    private static final Color PROGRESS_TRACK = new Color(0x33, 0x47, 0x5C);

    private final Listener listener;
    private final Map<Skill, JComponent> goalCards = new EnumMap<>(Skill.class);

    PlanView(LivePlan livePlan, Set<Skill> expandedSkills, String flashMessage,
             int trackedCharacters, Listener listener) {
        this.listener = listener;
        setOpaque(false);
        setLayout(new VStackLayout(10));

        add(Ui.appHeader());

        if (livePlan == null) {
            add(loggedOutCard(trackedCharacters));
            add(footer(Ui.esc("No profiles needed \u00b7 characters are detected automatically")));
            return;
        }

        if (flashMessage != null && !flashMessage.isEmpty()) {
            add(flashCard(flashMessage));
        }
        add(characterCard(livePlan));
        add(summaryCard(livePlan));

        QuestPlan questPlan = livePlan.questPlan();
        if (!questPlan.allSkillTargetsMet()) {
            add(nextCard(livePlan));
        }
        add(extrasCard(questPlan));

        for (PlanStage stage : questPlan.stages()) {
            add(stageHeader(stage));
            for (SkillGoal goal : stage.goals()) {
                JComponent card = goalCard(goal, livePlan, expandedSkills.contains(goal.skill()));
                goalCards.put(goal.skill(), card);
                add(card);
            }
        }
        add(footer(Ui.esc("Live levels from RuneLite \u00b7 Requirements Dec 2026")));
    }

    /** The goal card for {@code skill} in this view, or {@code null} when it is not shown. */
    JComponent goalComponent(Skill skill) {
        return goalCards.get(skill);
    }

    // ------------------------------------------------------------------
    // Header / logged-out states
    // ------------------------------------------------------------------

    private JComponent flashCard(String message) {
        RoundedPanel card = new RoundedPanel(Palette.TEAL_CONTAINER, Palette.TEAL_BORDER, 12, 0,
                new Insets(8, 9, 8, 9));
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.add(Ui.label(Ui.ICO_CHECK_CIRCLE, QuestFonts.regular(11f), Palette.TEAL), BorderLayout.WEST);
        row.add(Ui.rich(Ui.esc(message), QuestFonts.regular(9.5f), Palette.TEAL, Ui.WIDTH_CARD),
                BorderLayout.CENTER);
        card.add(row);
        return card;
    }

    private JComponent loggedOutCard(int trackedCharacters) {
        RoundedPanel card = RoundedPanel.hero(8, 14);
        card.add(Ui.centered(new JLabel(new ImageIcon(Icons.brandIcon(56)))));
        card.add(Ui.richCenter(Ui.esc("Log in to your character"),
                QuestFonts.bold(13.5f), Palette.TEXT, 176));
        card.add(Ui.richCenter(Ui.esc("Log in to RuneScape and the planner reads your live skill "
                        + "levels automatically. The first time it sees a character it saves that "
                        + "starting point - every level you gain after that counts toward progress."),
                QuestFonts.regular(9.5f), Palette.TEXT2, 176));
        if (trackedCharacters > 0) {
            String tracked = trackedCharacters == 1
                    ? "1 character is already tracked and resumes when you log in."
                    : trackedCharacters + " characters are already tracked and resume when you log in.";
            card.add(Ui.richCenter(Ui.esc(tracked), QuestFonts.regular(8.5f), Palette.TEXT3, 176));
        }
        return card;
    }

    private JComponent footer(String htmlBody) {
        return Ui.centered(Ui.richCenter(htmlBody, QuestFonts.regular(8.5f), Palette.TEXT3, 190));
    }

    // ------------------------------------------------------------------
    // Character card (replaces the old profile bar)
    // ------------------------------------------------------------------

    private JComponent characterCard(LivePlan livePlan) {
        TrackedCharacter character = livePlan.character();
        PlayerStats stats = livePlan.stats();
        RoundedPanel card = RoundedPanel.surface(6, 10);

        JPanel row = new JPanel(new BorderLayout(9, 0));
        row.setOpaque(false);
        row.add(new SkillBadge(Ui.initialOf(character.name(), "?"), Palette.GOLD,
                Palette.ON_GOLD, 36, 15f), BorderLayout.WEST);

        JPanel text = new JPanel(new VStackLayout(2));
        text.setOpaque(false);
        text.add(Ui.label(character.name(), QuestFonts.bold(13f), Palette.TEXT));
        text.add(Ui.label("Combat " + stats.combatLevel() + "  \u00b7  Total level " + stats.totalLevel(),
                QuestFonts.regular(9f), Palette.TEXT2));
        String gained = "+" + livePlan.levelsGained()
                + (livePlan.levelsGained() == 1 ? " level" : " levels");
        String since = "Started " + formatDate(character.firstSeenAtMillis()) + "  \u00b7  "
                + Ui.span(gained, Ui.HEX_GOLD);
        text.add(Ui.rich(Ui.esc(since), QuestFonts.regular(8.5f), Palette.TEXT3, 142));
        row.add(text, BorderLayout.CENTER);
        card.add(row);
        return card;
    }

    // ------------------------------------------------------------------
    // Summary / next / extras
    // ------------------------------------------------------------------

    private JComponent summaryCard(LivePlan livePlan) {
        QuestPlan plan = livePlan.questPlan();
        RoundedPanel card = RoundedPanel.hero(6, 12);
        card.add(Ui.eyebrow("QUEST CAPE PLAN"));

        if (plan.allSkillTargetsMet()) {
            card.add(Ui.rich(Ui.esc("All skill targets met!"),
                    QuestFonts.bold(13f), Palette.TEXT, Ui.WIDTH_CARD));
            card.add(Ui.rich(Ui.esc("Every Quest Cape skill requirement is covered. Finish your "
                            + "remaining quests and other requirements to claim the cape."),
                    QuestFonts.regular(9.5f), Palette.TEXT2, Ui.WIDTH_CARD));
        } else {
            card.add(Ui.rich(Ui.esc("Quest Cape roadmap"),
                    QuestFonts.bold(13f), Palette.TEXT, Ui.WIDTH_CARD));
            String subtitle = plan.metSkillCount() + " of " + plan.totalSkillCount()
                    + " skills at target. Every level you gain from your starting point counts "
                    + "toward progress.";
            card.add(Ui.rich(Ui.esc(subtitle),
                    QuestFonts.regular(9.5f), Palette.TEXT2, Ui.WIDTH_CARD));
        }

        JPanel progressRow = new JPanel(new BorderLayout(10, 0));
        progressRow.setOpaque(false);
        progressRow.add(Ui.label(Format.percent(livePlan.percent() / 100.0),
                QuestFonts.bold(25f), Palette.GOLD_BRIGHT), BorderLayout.WEST);
        JPanel progressText = new JPanel(new VStackLayout(1));
        progressText.setOpaque(false);
        progressText.add(Ui.label("Progress since start", QuestFonts.bold(10f), Palette.TEXT));
        String levelsText = livePlan.initialLevelsNeeded() > 0
                ? livePlan.levelsGained() + " of " + livePlan.initialLevelsNeeded() + " levels gained"
                : "Targets met from the start";
        progressText.add(Ui.rich(Ui.esc(levelsText), QuestFonts.regular(8.5f), Palette.TEXT2, 118));
        progressRow.add(progressText, BorderLayout.CENTER);
        card.add(progressRow);

        ProgressBar bar = new ProgressBar(8,
                plan.allSkillTargetsMet() ? Palette.SUCCESS : Palette.GOLD_BRIGHT, PROGRESS_TRACK);
        bar.setFraction(livePlan.progressFraction());
        card.add(bar);

        JPanel stats = new JPanel(new GridLayout(2, 2, 6, 6));
        stats.setOpaque(false);
        stats.add(statCell("Skills left", String.valueOf(plan.remainingSkillCount())));
        stats.add(statCell("Levels left", String.valueOf(plan.levelsRemaining())));
        stats.add(statCell("XP left", Format.compactXp(plan.xpRemaining())));
        stats.add(statCell("Targets met", plan.metSkillCount() + "/" + plan.totalSkillCount()));
        card.add(stats);
        return card;
    }

    private static JComponent statCell(String caption, String value) {
        JPanel cell = new JPanel(new VStackLayout(0));
        cell.setOpaque(false);
        cell.add(Ui.label(value, QuestFonts.bold(12f), Palette.TEXT));
        cell.add(Ui.label(caption, QuestFonts.regular(8.5f), Palette.TEXT3));
        return cell;
    }

    private JComponent nextCard(LivePlan livePlan) {
        RoundedPanel card = new RoundedPanel(Palette.ELEVATED, Palette.GOLD_DIM, 14, 6,
                new Insets(10, 10, 10, 10));
        card.add(Ui.eyebrow("UP NEXT"));
        if (livePlan.questPlan().goals().isEmpty()) {
            return card;
        }

        SkillGoal nextGoal = livePlan.questPlan().goals().get(0);
        Skill skill = nextGoal.skill();
        LiveMilestone milestone = livePlan.firstUncheckedMilestone(skill);
        if (milestone != null) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            String badge = skill.badge();
            row.add(new SkillBadge(badge, colorFor(skill), Palette.WHITE, 34,
                    badge.length() >= 3 ? 9f : 10f), BorderLayout.WEST);
            JPanel text = new JPanel(new VStackLayout(2));
            text.setOpaque(false);
            text.add(Ui.rich(Ui.esc("Reach level " + milestone.level() + " " + skill.displayName()),
                    QuestFonts.bold(11.5f), Palette.TEXT, 140));
            text.add(Ui.rich(Ui.esc("+" + Format.number(milestone.xpRequired()) + " XP to next level"),
                    QuestFonts.regular(9f), Palette.TEXT2, 140));
            row.add(text, BorderLayout.CENTER);
            card.add(row);

            FlatButton view = FlatButton.teal(Ui.ICO_CHEVRON_RIGHT + "  View steps");
            view.addActionListener(e -> listener.onNextStep(skill));
            card.add(view);
        }
        return card;
    }

    private JComponent extrasCard(QuestPlan plan) {
        RoundedPanel card = RoundedPanel.surface(6, 10);
        JPanel header = new JPanel(new BorderLayout(6, 0));
        header.setOpaque(false);
        JPanel titles = new JPanel(new VStackLayout(1));
        titles.setOpaque(false);
        titles.add(Ui.eyebrow("OTHER REQUIREMENTS"));
        titles.add(Ui.label("Beyond the skills", QuestFonts.bold(11.5f), Palette.TEXT));
        header.add(titles, BorderLayout.CENTER);
        header.add(Ui.label(plan.completedExtraCount() + "/" + plan.extras().size() + " done",
                QuestFonts.bold(9.5f), Palette.GOLD_BRIGHT), BorderLayout.EAST);
        card.add(header);

        for (ExtraRequirement extra : plan.extras()) {
            card.add(Ui.divider());
            card.add(extraRow(extra));
        }
        return card;
    }

    private JComponent extraRow(ExtraRequirement extra) {
        boolean met = extra.isManual() ? extra.manuallyChecked()
                : extra.status() == ExtraRequirement.Status.MET;
        JPanel row = new JPanel(new VStackLayout(3));
        row.setOpaque(false);

        JPanel titleRow = new JPanel(new BorderLayout(6, 0));
        titleRow.setOpaque(false);
        titleRow.add(Ui.label(met ? Ui.ICO_CHECK_CIRCLE : Ui.ICO_CIRCLE_O,
                QuestFonts.regular(11f), met ? Palette.SUCCESS : Palette.ERROR), BorderLayout.WEST);
        titleRow.add(Ui.label(extra.title(), QuestFonts.bold(11f), Palette.TEXT), BorderLayout.CENTER);
        row.add(titleRow);

        String statusText = extra.isManual()
                ? extra.currentValue()
                : (met ? "Met" : "Not met yet") + "  \u00b7  Current: " + extra.currentValue()
                + "  \u00b7  Required: " + extra.targetValue();
        String valueLine = extra.isManual()
                ? Ui.esc(statusText)
                : Ui.span(met ? "Met" : "Not met yet", met ? Ui.HEX_SUCCESS : Ui.HEX_ERROR)
                + "  \u00b7  " + Ui.esc("Current: " + extra.currentValue()
                + "  \u00b7  Required: " + extra.targetValue());
        String detail = Ui.esc(extra.detail()) + "<br>" + valueLine;
        row.add(Ui.indent(Ui.rich(detail, QuestFonts.regular(9f), Palette.TEXT2, Ui.WIDTH_EXTRA), 24));
        return row;
    }

    // ------------------------------------------------------------------
    // Stages and skill goals
    // ------------------------------------------------------------------

    private JComponent stageHeader(PlanStage stage) {
        JPanel header = new JPanel(new VStackLayout(2));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        String title;
        String subtitle;
        switch (stage.tier()) {
            case QUICK_WINS:
                title = "Quick wins";
                subtitle = "Under 250K XP each \u2014 short grinds first for momentum.";
                break;
            case CORE_SKILLING:
                title = "Core skilling";
                subtitle = "250K\u2013500K XP each \u2014 steady progress through the middle.";
                break;
            case LONG_GRINDS:
            default:
                title = "Long grinds";
                subtitle = "500K+ XP each \u2014 the big final push.";
                break;
        }
        int number = stage.tier().ordinal() + 1;
        header.add(Ui.label("Stage " + number + "  \u00b7  " + title,
                QuestFonts.bold(12f), Palette.TEXT));
        header.add(Ui.rich(Ui.esc(subtitle), QuestFonts.regular(9f), Palette.TEXT2, Ui.WIDTH_PAGE));
        String goals = stage.goals().size() + (stage.goals().size() == 1 ? " GOAL" : " GOALS");
        header.add(Ui.label(goals + "  \u00b7  " + Format.compactXp(stage.xpRemaining()) + " XP",
                QuestFonts.bold(8.5f), Palette.GOLD));
        return header;
    }

    private JComponent goalCard(SkillGoal goal, LivePlan livePlan, boolean expanded) {
        Skill skill = goal.skill();
        Color color = colorFor(skill);
        RoundedPanel card = RoundedPanel.surface(6, 10);

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.add(new SkillBadge(skill.badge(), color, 34), BorderLayout.WEST);

        JPanel center = new JPanel(new VStackLayout(2));
        center.setOpaque(false);
        center.add(Ui.label(skill.displayName(), QuestFonts.bold(12f), Palette.TEXT));
        int levels = goal.levelsRemaining();
        JPanel levelRow = Ui.row(6,
                Ui.label(goal.currentLevel() + " \u2192 " + goal.targetLevel(),
                        QuestFonts.bold(10.5f), Palette.TEXT),
                new Pill("+" + levels + (levels == 1 ? " level" : " levels"),
                        Palette.CHIP_BG, Palette.GOLD_BRIGHT, 8.5f));
        center.add(levelRow);
        center.add(Ui.rich(Ui.esc("Needed for " + joinQuests(goal.requirement().keyQuests())),
                QuestFonts.regular(9f), Palette.TEXT2, Ui.WIDTH_GOAL));
        header.add(center, BorderLayout.CENTER);
        header.add(Ui.label(expanded ? Ui.ICO_CHEVRON_DOWN : Ui.ICO_CHEVRON_RIGHT,
                QuestFonts.regular(11f), Palette.TEXT3), BorderLayout.EAST);
        card.add(header);

        int checkedSteps = livePlan.checkedMilestones(skill);
        int totalSteps = livePlan.totalMilestones(skill);
        JPanel metaRow = new JPanel(new BorderLayout(4, 0));
        metaRow.setOpaque(false);
        metaRow.add(Ui.label(Format.number(goal.xpRemaining()) + " XP left",
                QuestFonts.regular(9.5f), Palette.TEXT2), BorderLayout.WEST);
        metaRow.add(Ui.label(checkedSteps + " of " + totalSteps + " steps",
                QuestFonts.bold(9f), checkedSteps > 0 ? Palette.SUCCESS : Palette.TEXT2),
                BorderLayout.EAST);
        card.add(metaRow);

        ProgressBar bar = new ProgressBar(5, color, Palette.ELEVATED);
        bar.setFraction(livePlan.progressFor(skill));
        card.add(bar);

        Ui.makeClickable(header, () -> listener.onGoalToggled(skill));

        if (expanded) {
            card.add(Ui.divider());
            if (goal.requirement().hasNote()) {
                String noteHtml = Ui.bold(Ui.span("Note", Ui.HEX_GOLD)) + "  "
                        + Ui.esc(goal.requirement().note());
                card.add(Ui.rich(noteHtml, QuestFonts.regular(9.5f), Palette.TEXT2, Ui.WIDTH_CARD));
            }

            card.add(Ui.eyebrow("Ways to train"));
            for (TrainingOption option : goal.requirement().trainingOptions()) {
                RoundedPanel optionCard = RoundedPanel.option(4, 8);
                optionCard.add(Ui.row(0, new Pill(option.tag(), Palette.CHIP_BG,
                        Palette.GOLD_BRIGHT, 8.5f)));
                optionCard.add(Ui.rich(Ui.esc(option.title()),
                        QuestFonts.bold(10.5f), Palette.TEXT, Ui.WIDTH_OPTION));
                optionCard.add(Ui.rich(Ui.esc(option.detail()),
                        QuestFonts.regular(9f), Palette.TEXT2, Ui.WIDTH_OPTION));
                card.add(optionCard);
            }

            card.add(Ui.eyebrow("Checklist"));
            List<LiveMilestone> milestones = livePlan.milestonesFor(skill);
            for (LiveMilestone milestone : milestones) {
                String xpSpan = Ui.span("+" + Format.number(milestone.xpRequired()) + " XP",
                        milestone.checked() ? Ui.HEX_SUCCESS : Ui.HEX_TEXT2);
                String body = Ui.esc("Reach level " + milestone.level()) + " " + xpSpan;
                card.add(Ui.checkRow(body, Ui.WIDTH_CHECK, milestone.checked()));
            }
        }
        return card;
    }

    private static Color colorFor(Skill skill) {
        return new Color(SkillPalette.colorFor(skill), true);
    }

    private static String joinQuests(List<String> quests) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < quests.size(); i++) {
            if (i > 0) {
                builder.append("  \u00b7  ");
            }
            builder.append(quests.get(i));
        }
        return builder.toString();
    }

    private static String formatDate(long millis) {
        if (millis <= 0L) {
            return "unknown";
        }
        return new SimpleDateFormat("MMM d, yyyy", Locale.US).format(new Date(millis));
    }
}
