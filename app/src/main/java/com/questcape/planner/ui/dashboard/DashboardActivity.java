package com.questcape.planner.ui.dashboard;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.planner.AppContainer;
import com.questcape.planner.QuestCapeApplication;
import com.questcape.planner.R;
import com.questcape.planner.data.HiscoresClient;
import com.questcape.planner.data.HiscoresLookupException;
import com.questcape.planner.data.Profile;
import com.questcape.planner.data.ProfileRepository;
import com.questcape.planner.databinding.ActivityDashboardBinding;
import com.questcape.planner.ui.common.AppExecutors;
import com.questcape.planner.ui.profiles.ProfileFormActivity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Plan dashboard for one profile: hero summary, "up next" card, other
 * requirements, and the staged skill goals with persistent milestone checklists.
 */
public final class DashboardActivity extends AppCompatActivity {
    public static final String EXTRA_PROFILE_ID = "com.questcape.planner.extra.PROFILE_ID";
    private static final String STATE_EXPANDED = "expanded_skills";

    private ActivityDashboardBinding binding;
    private ProfileRepository repository;
    private HiscoresClient hiscoresClient;
    private QuestCapePlanner planner;
    private QuestCapeRequirements requirements;
    private AppExecutors executors;
    private DashboardAdapter adapter;
    private LinearLayoutManager layoutManager;
    private final DashboardListBuilder listBuilder = new DashboardListBuilder();

    private String profileId;
    private Profile profile;
    private final Set<Skill> expandedSkills = new LinkedHashSet<>();
    private boolean expansionInitialized;
    private boolean refreshInFlight;

    public static Intent intentFor(Context context, String profileId) {
        return new Intent(context, DashboardActivity.class).putExtra(EXTRA_PROFILE_ID, profileId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        profileId = getIntent().getStringExtra(EXTRA_PROFILE_ID);
        if (profileId == null) {
            finish();
            return;
        }

        AppContainer container = QuestCapeApplication.container(this);
        repository = container.profileRepository();
        hiscoresClient = container.hiscoresClient();
        planner = container.planner();
        requirements = container.requirements();
        executors = container.executors();

        if (repository.getProfile(profileId) == null) {
            finish();
            return;
        }

        binding = ActivityDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        binding.toolbar.inflateMenu(R.menu.menu_dashboard);
        binding.toolbar.setOnMenuItemClickListener(this::onMenuItemClick);

        binding.swipeRefresh.setColorSchemeColors(
                ContextCompat.getColor(this, R.color.gold_bright),
                ContextCompat.getColor(this, R.color.teal));
        binding.swipeRefresh.setProgressBackgroundColorSchemeColor(
                ContextCompat.getColor(this, R.color.surface_elevated));
        binding.swipeRefresh.setOnRefreshListener(this::refreshHighscores);

        adapter = new DashboardAdapter(new DashboardAdapter.Listener() {
            @Override
            public void onGoalToggled(Skill skill, boolean expanded) {
                if (expanded) {
                    expandedSkills.add(skill);
                } else {
                    expandedSkills.remove(skill);
                }
                rebuildPlanItems();
            }

            @Override
            public void onMilestoneToggled(Skill skill, int level, boolean checked) {
                Profile updated = repository.setChecklistItem(profileId,
                        ChecklistState.milestoneKey(skill, level), checked);
                if (updated != null) {
                    profile = updated;
                    rebuildPlanItems();
                }
            }

            @Override
            public void onExtraToggled(String checklistKey, boolean checked) {
                Profile updated = repository.setChecklistItem(profileId, checklistKey, checked);
                if (updated != null) {
                    profile = updated;
                    rebuildPlanItems();
                }
            }

            @Override
            public void onNextStepAction(NextStepItem item) {
                if (item.isRefreshPrompt()) {
                    refreshHighscores();
                    return;
                }
                Skill skill = item.skill();
                if (skill == null) {
                    return;
                }
                expandedSkills.add(skill);
                rebuildPlanItems();
                scrollToGoal(skill);
            }
        });

        layoutManager = new LinearLayoutManager(this);
        binding.planList.setLayoutManager(layoutManager);
        binding.planList.setAdapter(adapter);
        RecyclerView.ItemAnimator animator = binding.planList.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        }

        binding.emptyStatsButton.setOnClickListener(v -> refreshHighscores());

        if (savedInstanceState != null) {
            ArrayList<String> saved = savedInstanceState.getStringArrayList(STATE_EXPANDED);
            if (saved != null) {
                for (String name : saved) {
                    try {
                        expandedSkills.add(Skill.valueOf(name));
                    } catch (IllegalArgumentException ignored) {
                        // Skill removed in a future version; ignore stale state.
                    }
                }
            }
            expansionInitialized = true;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding == null) {
            return;
        }
        render();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<String> names = new ArrayList<>();
        for (Skill skill : expandedSkills) {
            names.add(skill.name());
        }
        outState.putStringArrayList(STATE_EXPANDED, names);
    }

    private boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_refresh) {
            refreshHighscores();
            return true;
        }
        if (id == R.id.action_edit) {
            startActivity(ProfileFormActivity.newEditIntent(this, profileId));
            return true;
        }
        if (id == R.id.action_delete) {
            confirmDelete();
            return true;
        }
        return false;
    }

    private void render() {
        Profile latest = repository.getProfile(profileId);
        if (latest == null) {
            finish();
            return;
        }
        profile = latest;
        binding.toolbar.setTitle(profile.name());
        binding.toolbar.setSubtitle(profile.username());

        if (!profile.hasStats()) {
            binding.swipeRefresh.setVisibility(View.GONE);
            binding.emptyStatsGroup.setVisibility(View.VISIBLE);
            binding.emptyStatsBody.setText(getString(R.string.dashboard_no_stats_body, profile.username()));
            applyRefreshingState();
            return;
        }

        binding.emptyStatsGroup.setVisibility(View.GONE);
        binding.swipeRefresh.setVisibility(View.VISIBLE);
        rebuildPlanItems();
        applyRefreshingState();
    }

    private void rebuildPlanItems() {
        if (profile == null || !profile.hasStats()) {
            return;
        }
        QuestPlan plan = planner.buildPlan(profile.stats(), requirements, profile.checklist());
        if (!expansionInitialized) {
            Skill initialGoal = pickInitialGoal(plan);
            if (initialGoal != null) {
                expandedSkills.add(initialGoal);
            }
            expansionInitialized = true;
        }
        List<DashboardItem> items = listBuilder.build(profile, plan, expandedSkills);
        adapter.submitList(items);
    }

    /** Auto-expand the next goal (or the first remaining goal) so the checklist is visible. */
    private static Skill pickInitialGoal(QuestPlan plan) {
        if (plan.nextGoal() != null) {
            return plan.nextGoal().skill();
        }
        if (plan.firstGoal() != null) {
            return plan.firstGoal().skill();
        }
        return null;
    }

    private void scrollToGoal(Skill skill) {
        binding.planList.post(() -> {
            int index = adapter.indexOfGoal(skill);
            if (index >= 0) {
                int offset = Math.round(8 * getResources().getDisplayMetrics().density);
                layoutManager.scrollToPositionWithOffset(index, offset);
            }
        });
    }

    private void refreshHighscores() {
        if (refreshInFlight) {
            return;
        }
        Profile current = repository.getProfile(profileId);
        if (current == null) {
            finish();
            return;
        }
        final String lookupUsername = current.username();
        final boolean hadStats = current.hasStats();
        final int previousMet = hadStats
                ? planner.buildPlan(current.stats(), requirements, current.checklist()).metSkillCount()
                : -1;

        refreshInFlight = true;
        applyRefreshingState();

        executors.io(() -> {
            try {
                PlayerStats stats = hiscoresClient.fetch(lookupUsername);
                executors.main(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    refreshInFlight = false;
                    Profile latest = repository.getProfile(profileId);
                    if (latest == null) {
                        finish();
                        return;
                    }
                    if (!latest.username().equalsIgnoreCase(lookupUsername)) {
                        // The profile was pointed at another character while this request ran.
                        render();
                        return;
                    }
                    Profile updated = repository.recordLookup(profileId, stats, System.currentTimeMillis());
                    if (updated == null) {
                        finish();
                        return;
                    }
                    profile = updated;
                    render();
                    showSyncResult(hadStats, previousMet, updated);
                });
            } catch (HiscoresLookupException e) {
                executors.main(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    refreshInFlight = false;
                    applyRefreshingState();
                    Snackbar.make(binding.getRoot(), e.getMessage(), Snackbar.LENGTH_LONG)
                            .setAction(R.string.action_retry, v -> refreshHighscores())
                            .show();
                });
            }
        });
    }

    private void showSyncResult(boolean hadStats, int previousMet, Profile updated) {
        QuestPlan after = planner.buildPlan(updated.stats(), requirements, updated.checklist());
        if (!hadStats) {
            if (after.allSkillTargetsMet()) {
                showSnackbar(getString(R.string.dashboard_snackbar_all_met));
            } else {
                int remaining = after.remainingSkillCount();
                String summary = getResources().getQuantityString(
                        R.plurals.plural_plan_ready, remaining, remaining);
                showSnackbar(getString(R.string.dashboard_snackbar_plan_ready, summary));
            }
            return;
        }
        int newlyMet = after.metSkillCount() - previousMet;
        if (newlyMet > 0) {
            String completed = getResources().getQuantityString(
                    R.plurals.plural_new_targets_complete, newlyMet, newlyMet);
            showSnackbar(getString(R.string.dashboard_snackbar_synced) + " " + completed);
        } else {
            showSnackbar(getString(R.string.dashboard_snackbar_synced));
        }
    }

    private void showSnackbar(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    private void applyRefreshingState() {
        boolean hasStats = profile != null && profile.hasStats();
        if (hasStats) {
            binding.swipeRefresh.setRefreshing(refreshInFlight);
        } else {
            binding.swipeRefresh.setRefreshing(false);
            binding.emptyStatsProgress.setVisibility(refreshInFlight ? View.VISIBLE : View.GONE);
            binding.emptyStatsButton.setEnabled(!refreshInFlight);
            binding.emptyStatsButton.setAlpha(refreshInFlight ? 0.55f : 1.0f);
        }
        MenuItem refreshItem = binding.toolbar.getMenu().findItem(R.id.action_refresh);
        if (refreshItem != null) {
            refreshItem.setEnabled(!refreshInFlight);
        }
    }

    private void confirmDelete() {
        Profile current = profile;
        if (current == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.dashboard_delete_dialog_title, current.name()))
                .setMessage(R.string.dashboard_delete_dialog_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    repository.deleteProfile(profileId);
                    finish();
                })
                .show();
    }
}
