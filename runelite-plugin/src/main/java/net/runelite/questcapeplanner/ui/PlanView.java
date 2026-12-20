package net.runelite.questcapeplanner.ui;

import com.questcape.core.model.Skill;
import com.questcape.core.plan.ExtraRequirement;
import com.questcape.core.plan.Milestone;
import com.questcape.core.plan.PlanProgress;
import com.questcape.core.plan.PlanStage;
import com.questcape.core.plan.PlanStageTier;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.plan.SkillGoal;
import com.questcape.core.requirements.TrainingOption;
import net.runelite.questcapeplanner.data.Profile;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the sidebar plan view: profile switcher, summary hero, "Up next" card,
 * non-skill requirements, staged skill goals with training paths and checklists,
 * plus onboarding and no-stats states. Rebuilt by {@link QuestCapePanel} on state
 * changes; expanded goals are restored from the panel's expanded-skill set.
 */
final class PlanView extends JPanel {
    interface Listener {
        void onProfileSelected(String profileId);

        void onNewProfile();

        void onEditProfile(String profileId);

        void onDeleteRequest(String profileId);

        void onDeleteConfirm(String profileId);

        void onDeleteCancel();

        void onSync(String profileId);

        void onGoalToggled(Skill skill);

        void onMilestoneToggled(Skill skill, int level, boolean checked);

        void onExtraToggled(String checklistKey, boolean checked);

        void onNextStep(Skill skill);

        void onNextStepRefresh();
    }

    private static final Color PROGRESS_TRACK = new Color(0x33, 0x47, 0x5C);

    private final Listener listener;
    private final Map<Skill, JComponent> goalCards = new EnumMap<>(Skill.class);

    PlanView(List<Profile> profiles, Profile activeProfile, QuestPlan plan,
             Set<Skill> expandedSkills, boolean refreshing, boolean confirmDelete,
             String errorMessage, String flashMessage, Listener listener) {
        this.listener = listener;
        setOpaque(false);
        setLayout(new VStackLayout(10));

        add(Ui.appHeader());
        if (flashMessage != null && !flashMessage.isEmpty()) {
            add(flashCard(flashMessage));
        }

        if (profiles == null || profiles.isEmpty() || activeProfile == null) {
            add(onboardingCard());
            return;
        }

        add(profileBarCard(profiles, activeProfile, refreshing));
        if (confirmDelete) {
            add(confirmDeleteCard(activeProfile));
        }
        if (errorMessage != null && !errorMessage.isEmpty()) {
            add(errorCard(errorMessage));
        }

        if (!activeProfile.hasStats() || plan == null) {
            add(noStatsCard(activeProfile, refreshing));
            return;
        }

        add(summaryCard(activeProfile, plan));
        if (!plan.allSkillTargetsMet()) {
            add(nextCard(plan));
        }
        add(extrasCard(plan));

        for (PlanStage stage : plan.stages()) {
            add(stageHeader(stage));
            for (SkillGoal goal : stage.goals()) {
                JComponent card = goalCard(goal, expandedSkills.contains(goal.skill()));
                goalCards.put(goal.skill(), card);
                add(card);
            }
        }
        add(Ui.centered(Ui.richCenter(Ui.esc("Requirements checked Dec 2026 \u00b7 OSRS Wiki"),
                QuestFonts.regular(8.5f), Palette.TEXT3, 190)));
    }

    /** The goal card for {@code skill} in this view, or {@code null} when it is not shown. */
    JComponent goalComponent(Skill skill) {
        return goalCards.get(skill);
    }

    private JComponent flashCard(String message) {
        RoundedPanel card = new RoundedPanel(Palette.TEAL_CONTAINER, Palette.TEAL_BORDER, 12, 0,
                new Insets(8, 9, 8, 9));
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.add(Ui.label(Ui.ICO_CHECK_CIRCLE, QuestFonts.regular(11f), Palette.TEAL), BorderLayout.WEST);
        row.add(Ui.rich(Ui.esc(message), QuestFonts.regular(9.5f), Palette.TEAL, Ui.WIDTH_CARD), BorderLayout.CENTER);
        card.add(row);
        return card;
    }

    private JComponent errorCard(String message) {
        RoundedPanel card = new RoundedPanel(Palette.ERROR_CONTAINER, Palette.ERROR_BORDER, 12, 4,
                new Insets(8, 9, 8, 9));
        card.add(Ui.label(Ui.ICO_INFO + "  HIGHSCORES LOOKUP FAILED", QuestFonts.bold(9f), Palette.ERROR));
        card.add(Ui.rich(Ui.esc(message), QuestFonts.regular(9.5f), Palette.ERROR, Ui.WIDTH_CARD));
        return card;
    }

    private JComponent onboardingCard() {
        RoundedPanel card = RoundedPanel.hero(8, 14);
        card.add(Ui.centered(new JLabel(new ImageIcon(Icons.brandIcon(56)))));
        card.add(Ui.richCenter(Ui.esc("Create your first profile"),
                QuestFonts.bold(13.5f), Palette.TEXT, 176));
        card.add(Ui.richCenter(Ui.esc("Profiles keep separate plans for each character. "
                        + "Name your profile, enter a RuneScape username, and we'll look up your "
                        + "highscores to build the plan."),
                QuestFonts.regular(9.5f), Palette.TEXT2, 176));
        FlatButton create = FlatButton.primary(Ui.ICO_PLUS + "  Create profile");
        create.addActionListener(e -> listener.onNewProfile());
        card.add(create);
        return card;
    }

    private JComponent profileBarCard(List<Profile> profiles, Profile activeProfile, boolean refreshing) {
        RoundedPanel card = RoundedPanel.surface(7, 10);
        card.add(Ui.eyebrow("PROFILE"));

        JComboBox<Profile> combo = new JComboBox<>(profiles.toArray(new Profile[0]));
        combo.setSelectedItem(activeProfile);
        combo.setFont(QuestFonts.regular(10f));
        combo.setForeground(Palette.TEXT);
        combo.setBackground(Palette.ELEVATED);
        combo.setFocusable(false);
        combo.setBorder(BorderFactory.createLineBorder(Palette.BORDER_STRONG, 1, true));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                if (value instanceof Profile) {
                    String name = ((Profile) value).name();
                    if (name.length() > 20) {
                        name = name.substring(0, 19) + "\u2026";
                    }
                    label.setText(name);
                }
                label.setFont(QuestFonts.regular(10f));
                label.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
                label.setBackground(isSelected ? Palette.ROW_HOVER : Palette.ELEVATED);
                label.setForeground(Palette.TEXT);
                return label;
            }
        });
        combo.setPreferredSize(new Dimension(120, 30));
        combo.addActionListener(e -> {
            Object selected = combo.getSelectedItem();
            if (selected instanceof Profile
                    && !((Profile) selected).id().equals(activeProfile.id())) {
                listener.onProfileSelected(((Profile) selected).id());
            }
        });

        FlatButton plus = FlatButton.squarePlus(Ui.ICO_PLUS);
        plus.setToolTipText("New profile");
        plus.addActionListener(e -> listener.onNewProfile());

        JPanel comboRow = new JPanel(new BorderLayout(6, 0));
        comboRow.setOpaque(false);
        comboRow.add(combo, BorderLayout.CENTER);
        comboRow.add(plus, BorderLayout.EAST);
        card.add(comboRow);

        FlatButton sync = FlatButton.compact(Ui.ICO_REFRESH + " "
                + (refreshing ? "Syncing" : activeProfile.hasStats() ? "Sync" : "Look up"));
        sync.setEnabled(!refreshing);
        sync.setToolTipText("Refresh highscores");
        sync.addActionListener(e -> listener.onSync(activeProfile.id()));

        FlatButton edit = FlatButton.compact(Ui.ICO_EDIT + " Edit");
        edit.addActionListener(e -> listener.onEditProfile(activeProfile.id()));

        FlatButton delete = FlatButton.compactDanger(Ui.ICO_TRASH + " Delete");
        delete.addActionListener(e -> listener.onDeleteRequest(activeProfile.id()));

        JPanel actions = new JPanel(new GridLayout(1, 3, 5, 0));
        actions.setOpaque(false);
        actions.add(sync);
        actions.add(edit);
        actions.add(delete);
        card.add(actions);

        String status;
        Color statusColor;
        if (refreshing) {
            status = activeProfile.username() + "  \u00b7  Syncing...";
            statusColor = Palette.TEAL;
        } else if (activeProfile.hasStats()) {
            status = activeProfile.username() + "  \u00b7  Synced "
                    + Format.relativeTime(activeProfile.lastSyncedAtMillis(), System.currentTimeMillis());
            statusColor = Palette.TEXT3;
        } else {
            status = activeProfile.username() + "  \u00b7  Not synced yet";
            statusColor = Palette.TEXT3;
        }
        card.add(Ui.label(status, QuestFonts.regular(8.5f), statusColor));
        return card;
    }

    private JComponent confirmDeleteCard(Profile profile) {
        RoundedPanel card = new RoundedPanel(Palette.ERROR_CONTAINER, Palette.ERROR_BORDER, 12, 6,
                new Insets(9, 9, 9, 9));
        card.add(Ui.rich(Ui.esc("Delete " + profile.name() + "?"),
                QuestFonts.bold(11f), Palette.TEXT, Ui.WIDTH_CARD));
        card.add(Ui.rich(Ui.esc("This removes the highscores snapshot, plan progress and checklist "
                        + "for this profile. It can't be undone."),
                QuestFonts.regular(9f), Palette.TEXT2, Ui.WIDTH_CARD));
        FlatButton confirm = FlatButton.danger(Ui.ICO_TRASH + "  Delete");
        confirm.addActionListener(e -> listener.onDeleteConfirm(profile.id()));
        FlatButton cancel = FlatButton.outline("Cancel");
        cancel.addActionListener(e -> listener.onDeleteCancel());
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.setOpaque(false);
        buttons.add(confirm);
        buttons.add(cancel);
        card.add(buttons);
        return card;
    }

    private JComponent noStatsCard(Profile profile, boolean refreshing) {
        RoundedPanel card = RoundedPanel.hero(7, 12);
        card.add(Ui.centered(new JLabel(new ImageIcon(Icons.brandIcon(48)))));
        card.add(Ui.richCenter(Ui.esc("No highscores yet"),
                QuestFonts.bold(13f), Palette.TEXT, 176));
        card.add(Ui.richCenter(Ui.esc("Look up " + profile.username()
                        + " on the official OSRS highscores to build the Quest Cape plan."),
                QuestFonts.regular(9.5f), Palette.TEXT2, 176));
        FlatButton lookup = FlatButton.primary(refreshing
                ? Ui.ICO_REFRESH + "  Looking up..."
                : Ui.ICO_REFRESH + "  Look up highscores");
        lookup.setEnabled(!refreshing);
        lookup.addActionListener(e -> listener.onSync(profile.id()));
        card.add(lookup);
        return card;
    }

    private JComponent summaryCard(Profile profile, QuestPlan plan) {
        int percent = PlanProgress.xpPercent(profile.baselineXpRemaining(), plan.xpRemaining());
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
            card.add(Ui.rich(Ui.esc(plan.metSkillCount() + " of " + plan.totalSkillCount()
                            + " skills are already at target. Follow the stages below and tick "
                            + "milestones as you train."),
                    QuestFonts.regular(9.5f), Palette.TEXT2, Ui.WIDTH_CARD));
        }

        JPanel progressRow = new JPanel(new BorderLayout(10, 0));
        progressRow.setOpaque(false);
        JLabel percentLabel = Ui.label(Format.percent(percent / 100.0),
                QuestFonts.bold(25f), Palette.GOLD_BRIGHT);
        progressRow.add(percentLabel, BorderLayout.WEST);
        JPanel progressText = new JPanel(new VStackLayout(1));
        progressText.setOpaque(false);
        progressText.add(Ui.label("XP progress", QuestFonts.bold(10f), Palette.TEXT));
        String stepsText = plan.allSkillTargetsMet()
                ? "All targets met"
                : plan.checkedMilestones() + "/" + plan.totalMilestones() + " steps ticked";
        progressText.add(Ui.label(stepsText, QuestFonts.regular(8.5f), Palette.TEXT2));
        progressRow.add(progressText, BorderLayout.CENTER);
        card.add(progressRow);

        ProgressBar bar = new ProgressBar(8, Palette.GOLD_BRIGHT, PROGRESS_TRACK);
        bar.setFraction(percent / 100.0);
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

    private JComponent nextCard(QuestPlan plan) {
        RoundedPanel card = new RoundedPanel(Palette.ELEVATED, Palette.GOLD_DIM, 14, 6,
                new Insets(10, 10, 10, 10));
        card.add(Ui.eyebrow("UP NEXT"));

        SkillGoal nextGoal = plan.nextGoal();
        if (nextGoal != null) {
            Milestone milestone = nextGoal.firstUncheckedMilestone();
            if (milestone != null) {
                card.add(nextRow(nextGoal.skill(),
                        "Reach level " + milestone.targetLevel() + " " + nextGoal.skill().displayName(),
                        "+" + Format.number(milestone.xpRequired()) + " XP  \u00b7  "
                                + nextGoal.checkedMilestones() + "/" + nextGoal.milestoneCount() + " steps",
                        nextGoal.skill().badge(), colorFor(nextGoal.skill()), Palette.WHITE));
                FlatButton view = FlatButton.teal(Ui.ICO_CHEVRON_RIGHT + "  View steps");
                view.addActionListener(e -> listener.onNextStep(nextGoal.skill()));
                card.add(view);
                return card;
            }
        }

        card.add(nextRow(null, "Checklist complete!",
                "You've ticked every step. Refresh highscores to sync your levels.",
                "\u2713", Palette.GOLD, Palette.ON_GOLD));
        FlatButton refresh = FlatButton.teal(Ui.ICO_REFRESH + "  Refresh highscores");
        refresh.addActionListener(e -> listener.onNextStepRefresh());
        card.add(refresh);
        return card;
    }

    private static JComponent nextRow(Skill skill, String title, String subtitle,
                                      String badgeText, Color badgeColor, Color badgeFg) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        float badgeFont = skill == null ? 14f : (badgeText.length() >= 3 ? 9f : 10f);
        row.add(new SkillBadge(badgeText, badgeColor, badgeFg, 34, badgeFont), BorderLayout.WEST);
        JPanel text = new JPanel(new VStackLayout(2));
        text.setOpaque(false);
        text.add(Ui.rich(Ui.esc(title), QuestFonts.bold(11.5f), Palette.TEXT, 140));
        text.add(Ui.rich(Ui.esc(subtitle), QuestFonts.regular(9f), Palette.TEXT2, 140));
        row.add(text, BorderLayout.CENTER);
        return row;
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
        JPanel row = new JPanel(new VStackLayout(3));
        row.setOpaque(false);
        if (extra.isManual()) {
            String titleHtml = Ui.bold(Ui.esc(extra.title()));
            JCheckBox box = Ui.checkBox(titleHtml, 160, extra.manuallyChecked(), 11f,
                    checked -> listener.onExtraToggled(extra.checklistKey(), checked));
            row.add(box);
            String detail = Ui.esc(extra.detail()) + "<br>"
                    + Ui.span(Ui.esc("Required: " + extra.targetValue()), Ui.HEX_TEXT3);
            row.add(Ui.indent(Ui.rich(detail, QuestFonts.regular(9f), Palette.TEXT2, Ui.WIDTH_EXTRA), 24));
            return row;
        }

        boolean met = extra.status() == ExtraRequirement.Status.MET;
        JPanel titleRow = new JPanel(new BorderLayout(6, 0));
        titleRow.setOpaque(false);
        titleRow.add(Ui.label(met ? Ui.ICO_CHECK_CIRCLE : Ui.ICO_CIRCLE_O,
                QuestFonts.regular(11f), met ? Palette.SUCCESS : Palette.ERROR), BorderLayout.WEST);
        titleRow.add(Ui.label(extra.title(), QuestFonts.bold(11f), Palette.TEXT), BorderLayout.CENTER);
        row.add(titleRow);

        String valueLine = Ui.span(met ? "Met" : "Not met yet", met ? Ui.HEX_SUCCESS : Ui.HEX_ERROR)
                + "  \u00b7  " + Ui.esc("Current: " + extra.currentValue()
                + "  \u00b7  Required: " + extra.targetValue());
        String detail = Ui.esc(extra.detail()) + "<br>" + valueLine;
        row.add(Ui.indent(Ui.rich(detail, QuestFonts.regular(9f), Palette.TEXT2, Ui.WIDTH_EXTRA), 24));
        return row;
    }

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

    private JComponent goalCard(SkillGoal goal, boolean expanded) {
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

        JPanel metaRow = new JPanel(new BorderLayout(4, 0));
        metaRow.setOpaque(false);
        metaRow.add(Ui.label(Format.number(goal.xpRemaining()) + " XP left",
                QuestFonts.regular(9.5f), Palette.TEXT2), BorderLayout.WEST);
        metaRow.add(Ui.label(goal.isChecklistComplete()
                        ? "Checklist complete"
                        : goal.checkedMilestones() + " of " + goal.milestoneCount() + " steps",
                QuestFonts.bold(9f), goal.isChecklistComplete() ? Palette.SUCCESS : Palette.TEXT2),
                BorderLayout.EAST);
        card.add(metaRow);

        ProgressBar bar = new ProgressBar(5,
                goal.isChecklistComplete() ? Palette.SUCCESS : color, Palette.ELEVATED);
        bar.setFraction(goal.checklistFraction());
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
            for (Milestone milestone : goal.milestones()) {
                String xpSpan = Ui.span("+" + Format.number(milestone.xpRequired()) + " XP",
                        milestone.checked() ? Ui.HEX_SUCCESS : Ui.HEX_TEXT2);
                String body = Ui.esc("Reach level " + milestone.targetLevel()) + " " + xpSpan;
                JCheckBox box = Ui.checkBox(body, Ui.WIDTH_CHECK, milestone.checked(), 10f,
                        checked -> listener.onMilestoneToggled(skill, milestone.targetLevel(), checked));
                card.add(box);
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
}
