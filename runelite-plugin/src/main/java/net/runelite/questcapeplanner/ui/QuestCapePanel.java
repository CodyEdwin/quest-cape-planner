package net.runelite.questcapeplanner.ui;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.hiscores.RuneScapeName;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.requirements.QuestCapeRequirements;
import net.runelite.client.ui.PluginPanel;
import net.runelite.questcapeplanner.data.HiscoresClient;
import net.runelite.questcapeplanner.data.HiscoresLookupException;
import net.runelite.questcapeplanner.data.Profile;
import net.runelite.questcapeplanner.data.ProfileRepository;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Point;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

/**
 * RuneLite sidebar panel and controller. Owns view state (active view, expanded
 * goals, delete confirmation, refresh/flash/error messages) and coordinates the
 * repository, background highscores lookups and the Swing views on the EDT.
 */
public final class QuestCapePanel extends PluginPanel {
    private static final int FLASH_DURATION_MS = 7000;

    private final ProfileRepository repository;
    private final HiscoresClient hiscoresClient;
    private final QuestCapePlanner planner;
    private final QuestCapeRequirements requirements;
    private final Executor executor;

    private final ScrollableContent content;
    private final JScrollPane scrollPane;

    private final Set<Skill> expandedSkills = new LinkedHashSet<>();

    private PlanView currentPlanView;
    private ProfileFormView currentFormView;
    private String formProfileId;
    private int formToken;

    private boolean refreshInFlight;
    private int refreshToken;

    private boolean confirmDelete;
    private String errorMessage;
    private String flashMessage;
    private String flashProfileId;
    private Timer flashTimer;
    private boolean disposed;

    private final PlanView.Listener planListener = new PlanView.Listener() {
        @Override
        public void onProfileSelected(String profileId) {
            invalidateRefresh();
            clearFlash();
            confirmDelete = false;
            errorMessage = null;
            expandedSkills.clear();
            repository.setActiveProfile(profileId);
            renderPlan(false);
        }

        @Override
        public void onNewProfile() {
            openCreateForm();
        }

        @Override
        public void onEditProfile(String profileId) {
            Profile profile = repository.getProfile(profileId);
            if (profile != null) {
                openEditForm(profile);
            }
        }

        @Override
        public void onDeleteRequest(String profileId) {
            clearFlash();
            confirmDelete = true;
            errorMessage = null;
            renderPlan(true);
        }

        @Override
        public void onDeleteConfirm(String profileId) {
            invalidateRefresh();
            clearFlash();
            confirmDelete = false;
            errorMessage = null;
            expandedSkills.clear();
            repository.deleteProfile(profileId);
            renderPlan(false);
        }

        @Override
        public void onDeleteCancel() {
            confirmDelete = false;
            renderPlan(true);
        }

        @Override
        public void onSync(String profileId) {
            refreshProfile(profileId);
        }

        @Override
        public void onGoalToggled(Skill skill) {
            if (!expandedSkills.remove(skill)) {
                expandedSkills.add(skill);
            }
            clearFlash();
            renderPlan(true);
        }

        @Override
        public void onMilestoneToggled(Skill skill, int level, boolean checked) {
            Profile active = repository.getActiveProfile();
            if (active == null) {
                return;
            }
            repository.setChecklistItem(active.id(), ChecklistState.milestoneKey(skill, level), checked);
            clearFlash();
            renderPlan(true);
        }

        @Override
        public void onExtraToggled(String checklistKey, boolean checked) {
            Profile active = repository.getActiveProfile();
            if (active == null) {
                return;
            }
            repository.setChecklistItem(active.id(), checklistKey, checked);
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

        @Override
        public void onNextStepRefresh() {
            Profile active = repository.getActiveProfile();
            if (active != null) {
                refreshProfile(active.id());
            }
        }
    };

    private final ProfileFormView.Listener formListener = new ProfileFormView.Listener() {
        @Override
        public void onSubmit() {
            submitForm();
        }

        @Override
        public void onSaveOffline() {
            saveFormOffline();
        }

        @Override
        public void onCancel() {
            cancelForm();
        }
    };

    public QuestCapePanel(ProfileRepository repository, HiscoresClient hiscoresClient,
                          QuestCapePlanner planner, QuestCapeRequirements requirements,
                          Executor executor) {
        super(false);
        this.repository = repository;
        this.hiscoresClient = hiscoresClient;
        this.planner = planner;
        this.requirements = requirements;
        this.executor = executor;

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

    /** Stops timers and invalidates pending callbacks when the plugin shuts down. */
    public void dispose() {
        disposed = true;
        if (flashTimer != null) {
            flashTimer.stop();
            flashTimer = null;
        }
        refreshToken++;
        formToken++;
    }

    // ---------------------------------------------------------------------
    // View rendering
    // ---------------------------------------------------------------------

    private void renderPlan(boolean preserveScroll) {
        if (disposed) {
            return;
        }
        Point previous = preserveScroll ? scrollPane.getViewport().getViewPosition() : null;
        List<Profile> profiles = repository.getProfiles();
        Profile active = repository.getActiveProfile();
        QuestPlan plan = null;
        if (active != null && active.hasStats()) {
            plan = planner.buildPlan(active.stats(), requirements, active.checklist());
        }
        String flash = flashMessage != null && active != null && active.id().equals(flashProfileId)
                ? flashMessage : null;
        currentFormView = null;
        currentPlanView = new PlanView(profiles, active, plan, expandedSkills, refreshInFlight,
                confirmDelete, errorMessage, flash, planListener);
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

    // ---------------------------------------------------------------------
    // Flash / error messages
    // ---------------------------------------------------------------------

    private void setFlash(String message, String profileId) {
        if (flashTimer != null) {
            flashTimer.stop();
        }
        flashMessage = message;
        flashProfileId = profileId;
        flashTimer = new Timer(FLASH_DURATION_MS, e -> {
            flashMessage = null;
            flashProfileId = null;
            flashTimer = null;
            if (!disposed && currentFormView == null) {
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
        flashProfileId = null;
    }

    // ---------------------------------------------------------------------
    // Profile form (create / edit)
    // ---------------------------------------------------------------------

    private void openCreateForm() {
        invalidateRefresh();
        clearFlash();
        confirmDelete = false;
        errorMessage = null;
        formProfileId = null;
        formToken++;
        currentPlanView = null;
        currentFormView = new ProfileFormView(false, "", "", formListener);
        setContent(currentFormView, null);
        currentFormView.focusFirstField();
    }

    private void openEditForm(Profile profile) {
        invalidateRefresh();
        clearFlash();
        confirmDelete = false;
        errorMessage = null;
        formProfileId = profile.id();
        formToken++;
        currentPlanView = null;
        currentFormView = new ProfileFormView(true, profile.name(), profile.username(), formListener);
        setContent(currentFormView, null);
        currentFormView.focusFirstField();
    }

    private void cancelForm() {
        formToken++;
        currentFormView = null;
        formProfileId = null;
        renderPlan(false);
    }

    private String[] validateForm() {
        if (currentFormView == null) {
            return null;
        }
        String rawName = currentFormView.profileName();
        String rawUsername = currentFormView.username();
        String name = rawName == null ? "" : rawName.trim();
        String username = RuneScapeName.normalize(rawUsername == null ? "" : rawUsername);

        currentFormView.clearFieldErrors();
        currentFormView.clearLookupError();
        boolean valid = true;
        if (name.isEmpty()) {
            currentFormView.setNameError("Enter a profile name.");
            valid = false;
        }
        if (!RuneScapeName.isValid(username)) {
            currentFormView.setUsernameError(
                    "Enter a valid RuneScape name: 1-12 letters, numbers, spaces or underscores.");
            valid = false;
        }
        return valid ? new String[]{name, username} : null;
    }

    private void submitForm() {
        if (disposed || currentFormView == null) {
            return;
        }
        String[] input = validateForm();
        if (input == null) {
            return;
        }
        final String profileName = input[0];
        final String username = input[1];
        final boolean editing = formProfileId != null;
        final Profile original = editing ? repository.getProfile(formProfileId) : null;
        if (editing && original == null) {
            cancelForm();
            return;
        }

        // Same character: rename / case-only RSN change does not need a lookup.
        if (editing && original.hasStats() && username.equalsIgnoreCase(original.username())) {
            repository.updateIdentity(original.id(), profileName, username);
            formToken++;
            currentFormView = null;
            formProfileId = null;
            clearFlash();
            renderPlan(true);
            return;
        }

        final int token = ++formToken;
        final String editingProfileId = formProfileId;
        currentFormView.setLoading(true);
        currentFormView.showOfflineOption(false);
        executor.execute(() -> {
            try {
                PlayerStats stats = hiscoresClient.fetch(username);
                SwingUtilities.invokeLater(() ->
                        onFormLookupSuccess(token, editing, editingProfileId, profileName, username, stats));
            } catch (HiscoresLookupException e) {
                SwingUtilities.invokeLater(() -> onFormLookupError(token, e.getMessage()));
            } catch (Throwable t) {
                SwingUtilities.invokeLater(() -> onFormLookupError(token,
                        "Lookup failed: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage())));
            }
        });
    }

    private void onFormLookupSuccess(int token, boolean editing, String editingProfileId,
                                     String profileName, String username, PlayerStats stats) {
        if (disposed || token != formToken || currentFormView == null) {
            return;
        }
        long now = System.currentTimeMillis();
        currentFormView = null;
        formProfileId = null;
        expandedSkills.clear();
        confirmDelete = false;
        errorMessage = null;

        if (editing) {
            Profile updated = repository.replaceCharacter(editingProfileId, profileName, username, stats, now);
            if (updated == null) {
                renderPlan(false);
                return;
            }
            setFlash("Character updated \u00b7 " + updated.name(), updated.id());
            renderPlan(false);
        } else {
            Profile created = repository.createProfile(profileName, username, stats, now);
            repository.setActiveProfile(created.id());
            QuestPlan plan = planner.buildPlan(created.stats(), requirements, created.checklist());
            setFlash(planReadyMessage(plan), created.id());
            renderPlan(false);
        }
    }

    private void onFormLookupError(int token, String message) {
        if (disposed || token != formToken || currentFormView == null) {
            return;
        }
        currentFormView.setLoading(false);
        currentFormView.showLookupError(message);
        currentFormView.showOfflineOption(true);
    }

    private void saveFormOffline() {
        if (disposed || currentFormView == null) {
            return;
        }
        String[] input = validateForm();
        if (input == null) {
            return;
        }
        String profileName = input[0];
        String username = input[1];
        long now = System.currentTimeMillis();
        formToken++;
        boolean editing = formProfileId != null;
        String editingProfileId = formProfileId;
        currentFormView = null;
        formProfileId = null;
        expandedSkills.clear();
        confirmDelete = false;
        errorMessage = null;

        Profile saved;
        if (editing) {
            saved = repository.replaceCharacter(editingProfileId, profileName, username, null, now);
        } else {
            saved = repository.createProfile(profileName, username, null, now);
            if (saved != null) {
                repository.setActiveProfile(saved.id());
            }
        }
        if (saved == null) {
            renderPlan(false);
            return;
        }
        setFlash("Profile saved without highscores.", saved.id());
        renderPlan(false);
    }

    private static String planReadyMessage(QuestPlan plan) {
        if (plan.allSkillTargetsMet()) {
            return "Plan ready: every skill target is already met!";
        }
        int remaining = plan.remainingSkillCount();
        return "Plan ready: " + remaining + (remaining == 1 ? " skill" : " skills") + " still to train.";
    }

    // ---------------------------------------------------------------------
    // Highscores refresh
    // ---------------------------------------------------------------------

    private void invalidateRefresh() {
        refreshToken++;
        refreshInFlight = false;
    }

    private void refreshProfile(String profileId) {
        if (disposed || refreshInFlight) {
            return;
        }
        Profile profile = repository.getProfile(profileId);
        if (profile == null) {
            renderPlan(false);
            return;
        }
        final String username = profile.username();
        final boolean hadStats = profile.hasStats();
        final int previousMet = hadStats
                ? planner.buildPlan(profile.stats(), requirements, profile.checklist()).metSkillCount()
                : -1;
        final int token = ++refreshToken;

        clearFlash();
        refreshInFlight = true;
        errorMessage = null;
        confirmDelete = false;
        renderPlan(true);

        executor.execute(() -> {
            try {
                PlayerStats stats = hiscoresClient.fetch(username);
                SwingUtilities.invokeLater(() -> onRefreshSuccess(
                        token, profileId, username, hadStats, previousMet, stats));
            } catch (HiscoresLookupException e) {
                SwingUtilities.invokeLater(() -> onRefreshError(token, e.getMessage()));
            } catch (Throwable t) {
                SwingUtilities.invokeLater(() -> onRefreshError(token,
                        "Lookup failed: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage())));
            }
        });
    }

    private void onRefreshSuccess(int token, String profileId, String username,
                                  boolean hadStats, int previousMet, PlayerStats stats) {
        if (disposed || token != refreshToken) {
            return;
        }
        refreshInFlight = false;

        Profile latest = repository.getProfile(profileId);
        if (latest == null) {
            renderPlan(false);
            return;
        }
        if (!latest.username().equalsIgnoreCase(username)) {
            // Profile was pointed at another character while the request was in flight.
            renderPlan(true);
            return;
        }

        Profile updated = repository.recordLookup(profileId, stats, System.currentTimeMillis());
        if (updated == null) {
            renderPlan(false);
            return;
        }
        errorMessage = null;
        String message;
        if (!hadStats) {
            message = planReadyMessage(planner.buildPlan(updated.stats(), requirements, updated.checklist()));
        } else {
            QuestPlan after = planner.buildPlan(updated.stats(), requirements, updated.checklist());
            int newlyMet = after.metSkillCount() - previousMet;
            if (newlyMet > 0) {
                message = "Highscores synced \u00b7 " + newlyMet
                        + (newlyMet == 1 ? " new skill target complete!" : " new skill targets complete!");
            } else {
                message = "Highscores synced.";
            }
        }
        setFlash(message, updated.id());
        renderPlan(true);
    }

    private void onRefreshError(int token, String message) {
        if (disposed || token != refreshToken) {
            return;
        }
        refreshInFlight = false;
        errorMessage = message;
        renderPlan(true);
    }
}
