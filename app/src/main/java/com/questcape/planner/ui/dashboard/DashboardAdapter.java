package com.questcape.planner.ui.dashboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.questcape.core.model.Skill;
import com.questcape.core.plan.ExtraRequirement;
import com.questcape.core.plan.Milestone;
import com.questcape.core.plan.SkillGoal;
import com.questcape.core.requirements.TrainingOption;
import com.questcape.planner.R;
import com.questcape.planner.databinding.ItemDashboardExtrasBinding;
import com.questcape.planner.databinding.ItemDashboardGoalBinding;
import com.questcape.planner.databinding.ItemDashboardNextStepBinding;
import com.questcape.planner.databinding.ItemDashboardSectionHeaderBinding;
import com.questcape.planner.databinding.ItemDashboardSummaryBinding;
import com.questcape.planner.databinding.ViewExtraRowBinding;
import com.questcape.planner.databinding.ViewMilestoneBinding;
import com.questcape.planner.databinding.ViewTrainingOptionBinding;
import com.questcape.planner.ui.common.Format;
import com.questcape.planner.ui.common.SkillPalette;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter for the plan dashboard. Rows are diffed by stable keys so
 * checking a milestone or expanding a goal updates only the affected card.
 */
public final class DashboardAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public interface Listener {
        void onGoalToggled(Skill skill, boolean expanded);

        void onMilestoneToggled(Skill skill, int level, boolean checked);

        void onExtraToggled(String checklistKey, boolean checked);

        void onNextStepAction(NextStepItem item);
    }

    private static final int TYPE_SUMMARY = 0;
    private static final int TYPE_NEXT_STEP = 1;
    private static final int TYPE_EXTRAS = 2;
    private static final int TYPE_STAGE_HEADER = 3;
    private static final int TYPE_GOAL = 4;

    private static final String MILESTONE_SEPARATOR = "  ·  ";

    private final Listener listener;
    private final List<DashboardItem> items = new ArrayList<>();

    public DashboardAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<DashboardItem> newItems) {
        final List<DashboardItem> oldItems = new ArrayList<>(items);
        final List<DashboardItem> nextItems = new ArrayList<>(newItems);
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldItems.size();
            }

            @Override
            public int getNewListSize() {
                return nextItems.size();
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldItems.get(oldItemPosition).key().equals(nextItems.get(newItemPosition).key());
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return oldItems.get(oldItemPosition).equals(nextItems.get(newItemPosition));
            }
        });
        items.clear();
        items.addAll(nextItems);
        diff.dispatchUpdatesTo(this);
    }

    /** Position of the goal card for {@code skill}, or -1 when it is not in the list. */
    public int indexOfGoal(Skill skill) {
        String key = "goal:" + skill.name();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).key().equals(key)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int getItemViewType(int position) {
        DashboardItem item = items.get(position);
        if (item instanceof SummaryItem) {
            return TYPE_SUMMARY;
        }
        if (item instanceof NextStepItem) {
            return TYPE_NEXT_STEP;
        }
        if (item instanceof ExtrasItem) {
            return TYPE_EXTRAS;
        }
        if (item instanceof StageHeaderItem) {
            return TYPE_STAGE_HEADER;
        }
        return TYPE_GOAL;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        switch (viewType) {
            case TYPE_SUMMARY:
                return new SummaryHolder(ItemDashboardSummaryBinding.inflate(inflater, parent, false));
            case TYPE_NEXT_STEP:
                return new NextStepHolder(ItemDashboardNextStepBinding.inflate(inflater, parent, false));
            case TYPE_EXTRAS:
                return new ExtrasHolder(ItemDashboardExtrasBinding.inflate(inflater, parent, false));
            case TYPE_STAGE_HEADER:
                return new StageHeaderHolder(ItemDashboardSectionHeaderBinding.inflate(inflater, parent, false));
            case TYPE_GOAL:
            default:
                return new GoalHolder(ItemDashboardGoalBinding.inflate(inflater, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        DashboardItem item = items.get(position);
        if (holder instanceof SummaryHolder) {
            ((SummaryHolder) holder).bind((SummaryItem) item);
        } else if (holder instanceof NextStepHolder) {
            ((NextStepHolder) holder).bind((NextStepItem) item);
        } else if (holder instanceof ExtrasHolder) {
            ((ExtrasHolder) holder).bind((ExtrasItem) item);
        } else if (holder instanceof StageHeaderHolder) {
            ((StageHeaderHolder) holder).bind((StageHeaderItem) item);
        } else if (holder instanceof GoalHolder) {
            ((GoalHolder) holder).bind((GoalItem) item);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private static final class SummaryHolder extends RecyclerView.ViewHolder {
        private final ItemDashboardSummaryBinding binding;

        SummaryHolder(ItemDashboardSummaryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(SummaryItem item) {
            Context context = binding.getRoot().getContext();
            binding.summaryPercent.setText(Format.percent(item.percent() / 100.0));
            binding.summaryProgress.setProgress(item.percent());
            if (item.allSkillTargetsMet()) {
                binding.summaryTitle.setText(R.string.summary_all_met_title);
                binding.summarySubtitle.setText(R.string.summary_all_met_body);
                binding.summarySteps.setText(R.string.summary_steps_all_met);
            } else {
                binding.summaryTitle.setText(R.string.summary_title);
                binding.summarySubtitle.setText(context.getString(R.string.summary_subtitle,
                        item.metSkillCount(), item.totalSkillCount()));
                binding.summarySteps.setText(context.getString(R.string.summary_steps_checked,
                        item.checkedMilestones(), item.totalMilestones()));
            }
            binding.summarySkillsLeft.setText(String.valueOf(item.remainingSkillCount()));
            binding.summaryLevelsLeft.setText(String.valueOf(item.levelsRemaining()));
            binding.summaryXpLeft.setText(Format.compactXp(item.xpRemaining()));
            binding.summaryTargetsMet.setText(context.getString(R.string.summary_targets_fraction,
                    item.metSkillCount(), item.totalSkillCount()));
        }
    }

    private final class NextStepHolder extends RecyclerView.ViewHolder {
        private final ItemDashboardNextStepBinding binding;

        NextStepHolder(ItemDashboardNextStepBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(NextStepItem item) {
            Context context = binding.getRoot().getContext();
            if (item.isRefreshPrompt()) {
                binding.nextBadge.setText("\u2713");
                binding.nextBadge.setBackgroundTintList(
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.gold)));
                binding.nextBadge.setTextColor(ContextCompat.getColor(context, R.color.text_on_gold));
                binding.nextTitle.setText(R.string.next_step_complete_title);
                binding.nextSubtitle.setText(R.string.next_step_complete_body);
                binding.nextActionButton.setText(R.string.next_step_complete_action);
            } else {
                int color = SkillPalette.colorFor(item.skill());
                binding.nextBadge.setText(item.skill().badge());
                binding.nextBadge.setBackgroundTintList(ColorStateList.valueOf(color));
                binding.nextBadge.setTextColor(SkillPalette.badgeTextColor());
                binding.nextTitle.setText(context.getString(R.string.next_step_title,
                        item.milestoneLevel(), item.skill().displayName()));
                binding.nextSubtitle.setText(context.getString(R.string.next_step_subtitle,
                        Format.number(item.xpToMilestone()), item.checkedSteps(), item.totalSteps()));
                binding.nextActionButton.setText(R.string.next_step_action);
            }
            binding.nextActionButton.setOnClickListener(v -> listener.onNextStepAction(item));
        }
    }

    private final class ExtrasHolder extends RecyclerView.ViewHolder {
        private final ItemDashboardExtrasBinding binding;

        ExtrasHolder(ItemDashboardExtrasBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ExtrasItem item) {
            Context context = binding.getRoot().getContext();
            int completed = 0;
            for (ExtraRequirement extra : item.extras()) {
                if (extra.isSatisfied()) {
                    completed++;
                }
            }
            binding.extrasSummary.setText(context.getString(R.string.extras_summary,
                    completed, item.extras().size()));
            binding.extraContainer.removeAllViews();
            LayoutInflater inflater = LayoutInflater.from(context);
            for (int i = 0; i < item.extras().size(); i++) {
                if (i > 0) {
                    View divider = new View(context);
                    divider.setBackgroundColor(ContextCompat.getColor(context, R.color.surface_stroke));
                    int height = Math.max(1, Math.round(context.getResources().getDisplayMetrics().density));
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, height);
                    binding.extraContainer.addView(divider, params);
                }
                ViewExtraRowBinding row = ViewExtraRowBinding.inflate(inflater, binding.extraContainer, false);
                bindExtraRow(row, item.extras().get(i));
                binding.extraContainer.addView(row.getRoot());
            }
        }

        private void bindExtraRow(ViewExtraRowBinding row, ExtraRequirement extra) {
            Context context = row.getRoot().getContext();
            row.extraTitle.setText(extra.title());
            row.extraDetail.setText(extra.detail());
            if (extra.isManual()) {
                row.extraStatusIcon.setVisibility(View.GONE);
                row.extraStatus.setVisibility(View.GONE);
                row.extraCheckBox.setVisibility(View.VISIBLE);
                row.extraValue.setText(context.getString(R.string.extra_value_manual, extra.targetValue()));
                row.extraCheckBox.setOnCheckedChangeListener(null);
                row.extraCheckBox.setChecked(extra.manuallyChecked());
                row.extraCheckBox.setContentDescription(
                        context.getString(R.string.extra_manual_check, extra.targetValue()));
                row.extraCheckBox.setOnCheckedChangeListener((buttonView, isChecked) ->
                        listener.onExtraToggled(extra.checklistKey(), isChecked));
                row.getRoot().setClickable(true);
                row.getRoot().setFocusable(true);
                row.getRoot().setOnClickListener(v -> row.extraCheckBox.toggle());
            } else {
                row.extraCheckBox.setOnCheckedChangeListener(null);
                row.extraCheckBox.setVisibility(View.GONE);
                boolean met = extra.status() == ExtraRequirement.Status.MET;
                int statusColor = ContextCompat.getColor(context, met ? R.color.success : R.color.error);
                row.extraStatusIcon.setVisibility(View.VISIBLE);
                row.extraStatusIcon.setImageResource(met
                        ? R.drawable.ic_check_circle : R.drawable.ic_radio_button_unchecked);
                row.extraStatusIcon.setImageTintList(ColorStateList.valueOf(statusColor));
                row.extraStatus.setVisibility(View.VISIBLE);
                row.extraStatus.setText(met ? R.string.extra_status_met : R.string.extra_status_not_met);
                row.extraStatus.setTextColor(statusColor);
                row.extraValue.setText(context.getString(R.string.extra_value_auto,
                        extra.currentValue(), extra.targetValue()));
                row.getRoot().setOnClickListener(null);
                row.getRoot().setClickable(false);
                row.getRoot().setFocusable(false);
            }
        }
    }

    private static final class StageHeaderHolder extends RecyclerView.ViewHolder {
        private final ItemDashboardSectionHeaderBinding binding;

        StageHeaderHolder(ItemDashboardSectionHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(StageHeaderItem item) {
            Context context = binding.getRoot().getContext();
            int titleRes;
            int subtitleRes;
            switch (item.tier()) {
                case QUICK_WINS:
                    titleRes = R.string.stage_quick_title;
                    subtitleRes = R.string.stage_quick_subtitle;
                    break;
                case CORE_SKILLING:
                    titleRes = R.string.stage_core_title;
                    subtitleRes = R.string.stage_core_subtitle;
                    break;
                case LONG_GRINDS:
                default:
                    titleRes = R.string.stage_long_title;
                    subtitleRes = R.string.stage_long_subtitle;
                    break;
            }
            binding.stageTitle.setText(titleRes);
            binding.stageSubtitle.setText(subtitleRes);
            String goals = context.getResources().getQuantityString(
                    R.plurals.plural_goals, item.goalCount(), item.goalCount());
            String xp = context.getString(R.string.stage_meta_xp, Format.compactXp(item.xpRemaining()));
            String meta = goals + "  ·  " + xp;
            binding.stageMeta.setText(meta.toUpperCase(Locale.US));
        }
    }

    private final class GoalHolder extends RecyclerView.ViewHolder {
        private final ItemDashboardGoalBinding binding;

        GoalHolder(ItemDashboardGoalBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(GoalItem item) {
            Context context = binding.getRoot().getContext();
            SkillGoal goal = item.goal();
            Skill skill = goal.skill();
            int color = SkillPalette.colorFor(skill);

            binding.goalBadge.setText(skill.badge());
            binding.goalBadge.setBackgroundTintList(ColorStateList.valueOf(color));
            binding.goalBadge.setTextColor(SkillPalette.badgeTextColor());
            binding.goalName.setText(skill.displayName());
            int plusLevels = goal.levelsRemaining();
            binding.goalLevelsChip.setText(context.getResources().getQuantityString(
                    R.plurals.plural_levels_plus, plusLevels, plusLevels));
            binding.goalLevelRange.setText(context.getString(R.string.goal_level_range,
                    goal.currentLevel(), goal.targetLevel()));
            binding.goalNeededFor.setText(context.getString(R.string.goal_needed_for,
                    joinQuests(goal.requirement().keyQuests())));
            binding.goalXpLeft.setText(context.getString(R.string.goal_xp_left,
                    Format.number(goal.xpRemaining())));

            int percent = (int) Math.round(goal.checklistFraction() * 100.0);
            binding.goalProgress.setIndicatorColor(color);
            binding.goalProgress.setProgress(percent);
            if (goal.isChecklistComplete()) {
                binding.goalStepsProgress.setText(R.string.goal_steps_complete);
                binding.goalStepsProgress.setTextColor(ContextCompat.getColor(context, R.color.success));
            } else {
                binding.goalStepsProgress.setText(context.getString(R.string.goal_steps_progress,
                        goal.checkedMilestones(), goal.milestoneCount()));
                binding.goalStepsProgress.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            }

            boolean expanded = item.expanded();
            binding.goalDetails.setVisibility(expanded ? View.VISIBLE : View.GONE);
            binding.goalChevron.setRotation(expanded ? 180f : 0f);
            binding.goalChevron.setContentDescription(context.getString(
                    expanded ? R.string.cd_goal_collapse : R.string.cd_goal_expand));
            binding.goalHeader.setOnClickListener(v -> listener.onGoalToggled(skill, !expanded));

            if (goal.requirement().hasNote()) {
                binding.goalNote.setVisibility(View.VISIBLE);
                binding.goalNote.setText(context.getString(R.string.goal_note, goal.requirement().note()));
            } else {
                binding.goalNote.setVisibility(View.GONE);
            }
            binding.trainingOptionContainer.removeAllViews();
            binding.milestoneContainer.removeAllViews();
            if (expanded) {
                LayoutInflater inflater = LayoutInflater.from(context);
                for (TrainingOption option : goal.requirement().trainingOptions()) {
                    ViewTrainingOptionBinding optionBinding = ViewTrainingOptionBinding.inflate(
                            inflater, binding.trainingOptionContainer, false);
                    optionBinding.optionTag.setText(option.tag());
                    optionBinding.optionTitle.setText(option.title());
                    optionBinding.optionDetail.setText(option.detail());
                    binding.trainingOptionContainer.addView(optionBinding.getRoot());
                }
                for (Milestone milestone : goal.milestones()) {
                    ViewMilestoneBinding milestoneBinding =
                            ViewMilestoneBinding.inflate(inflater, binding.milestoneContainer, false);
                    MaterialCheckBox checkBox = milestoneBinding.getRoot();
                    checkBox.setOnCheckedChangeListener(null);
                    checkBox.setChecked(milestone.checked());
                    checkBox.setText(buildMilestoneText(context, milestone));
                    checkBox.setOnCheckedChangeListener((buttonView, isChecked) ->
                            listener.onMilestoneToggled(skill, milestone.targetLevel(), isChecked));
                    binding.milestoneContainer.addView(checkBox);
                }
            }
        }

        private CharSequence buildMilestoneText(Context context, Milestone milestone) {
            String title = context.getString(R.string.goal_milestone_title, milestone.targetLevel());
            String xp = context.getString(R.string.goal_milestone_xp, Format.number(milestone.xpRequired()));
            String combined = title + MILESTONE_SEPARATOR + xp;
            SpannableStringBuilder builder = new SpannableStringBuilder(combined);
            int xpStart = title.length() + MILESTONE_SEPARATOR.length();
            builder.setSpan(
                    new ForegroundColorSpan(ContextCompat.getColor(context, R.color.text_secondary)),
                    xpStart, combined.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            builder.setSpan(new RelativeSizeSpan(0.86f),
                    xpStart, combined.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return builder;
        }

        private String joinQuests(List<String> quests) {
            Context context = binding.getRoot().getContext();
            String separator = context.getString(R.string.quest_list_separator);
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < quests.size(); i++) {
                if (i > 0) {
                    builder.append(separator);
                }
                builder.append(quests.get(i));
            }
            return builder.toString();
        }
    }
}
