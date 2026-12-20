package com.questcape.planner.ui.profiles;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.questcape.core.plan.PlanProgress;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.plan.QuestPlan;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.planner.R;
import com.questcape.planner.data.Profile;
import com.questcape.planner.databinding.ItemProfileBinding;
import com.questcape.planner.ui.common.Format;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** RecyclerView adapter for the character profile list (diffed by profile id). */
public final class ProfileListAdapter extends RecyclerView.Adapter<ProfileListAdapter.ProfileViewHolder> {
    public interface Listener {
        void onProfileClicked(Profile profile);

        void onEditProfile(Profile profile);

        void onDeleteProfile(Profile profile);
    }

    private final Listener listener;
    private final QuestCapePlanner planner;
    private final QuestCapeRequirements requirements;
    private final List<Profile> profiles = new ArrayList<>();

    public ProfileListAdapter(Listener listener, QuestCapePlanner planner,
                              QuestCapeRequirements requirements) {
        this.listener = listener;
        this.planner = planner;
        this.requirements = requirements;
    }

    public void submit(List<Profile> newProfiles) {
        final List<Profile> oldProfiles = new ArrayList<>(profiles);
        final List<Profile> nextProfiles = new ArrayList<>(newProfiles);
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldProfiles.size();
            }

            @Override
            public int getNewListSize() {
                return nextProfiles.size();
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldProfiles.get(oldItemPosition).id()
                        .equals(nextProfiles.get(newItemPosition).id());
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return oldProfiles.get(oldItemPosition).equals(nextProfiles.get(newItemPosition));
            }
        });
        profiles.clear();
        profiles.addAll(nextProfiles);
        diff.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public ProfileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemProfileBinding binding = ItemProfileBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ProfileViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ProfileViewHolder holder, int position) {
        holder.bind(profiles.get(position));
    }

    @Override
    public int getItemCount() {
        return profiles.size();
    }

    final class ProfileViewHolder extends RecyclerView.ViewHolder {
        private final ItemProfileBinding binding;

        ProfileViewHolder(ItemProfileBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Profile profile) {
            Context context = binding.getRoot().getContext();
            binding.profileBadge.setText(initialOf(profile));
            binding.profileBadge.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.gold)));
            binding.profileBadge.setTextColor(ContextCompat.getColor(context, R.color.text_on_gold));
            binding.profileName.setText(profile.name());
            binding.profileUsername.setText(profile.username());

            int secondaryColor = ContextCompat.getColor(context, R.color.text_secondary);
            if (!profile.hasStats()) {
                binding.profileStats.setText(R.string.profile_not_synced);
                binding.profilePlanSummary.setText(R.string.profile_no_plan);
                binding.profilePlanSummary.setTextColor(secondaryColor);
                binding.profileProgress.setProgress(0);
                binding.profileSync.setText(R.string.profile_never_synced);
            } else {
                binding.profileStats.setText(context.getString(
                        R.string.profile_combat_total,
                        profile.stats().combatLevel(),
                        profile.stats().totalLevel()));
                QuestPlan plan = planner.buildPlan(profile.stats(), requirements, profile.checklist());
                if (plan.allSkillTargetsMet()) {
                    binding.profilePlanSummary.setText(R.string.profile_all_targets_met);
                    binding.profilePlanSummary.setTextColor(
                            ContextCompat.getColor(context, R.color.success));
                } else {
                    int remainingSkills = plan.remainingSkillCount();
                    int remainingLevels = plan.levelsRemaining();
                    String skillsText = context.getResources().getQuantityString(
                            R.plurals.plural_skills_left, remainingSkills, remainingSkills);
                    String levelsText = context.getResources().getQuantityString(
                            R.plurals.plural_levels_left, remainingLevels, remainingLevels);
                    binding.profilePlanSummary.setText(context.getString(
                            R.string.profile_plan_breakdown, skillsText, levelsText));
                    binding.profilePlanSummary.setTextColor(secondaryColor);
                }
                binding.profileProgress.setProgress(
                        PlanProgress.xpPercent(profile.baselineXpRemaining(), plan.xpRemaining()));
                binding.profileSync.setText(context.getString(R.string.profile_synced,
                        Format.relativeTime(profile.lastSyncedAtMillis(), System.currentTimeMillis())));
            }

            binding.getRoot().setOnClickListener(v -> listener.onProfileClicked(profile));
            binding.profileMenuButton.setOnClickListener(v -> showMenu(v, profile));
        }

        private void showMenu(View anchor, Profile profile) {
            PopupMenu popup = new PopupMenu(anchor.getContext(), anchor);
            popup.inflate(R.menu.menu_profile_item);
            popup.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_edit) {
                    listener.onEditProfile(profile);
                    return true;
                }
                if (id == R.id.action_delete) {
                    listener.onDeleteProfile(profile);
                    return true;
                }
                return false;
            });
            popup.show();
        }

        private String initialOf(Profile profile) {
            String source = profile.name().trim();
            if (source.isEmpty()) {
                source = profile.username();
            }
            return source.substring(0, 1).toUpperCase(Locale.US);
        }
    }
}
