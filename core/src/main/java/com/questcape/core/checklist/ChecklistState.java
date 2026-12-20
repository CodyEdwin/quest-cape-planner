package com.questcape.core.checklist;

import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.core.requirements.SkillRequirement;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable set of manually checked checklist keys for one profile.
 *
 * <p>Milestone keys have the form {@code SKILL:LEVEL} (for example {@code AGILITY:63})
 * and mean "I have reached this level". Keys confirmed by a highscores refresh are
 * pruned automatically, so only progress beyond the last synced stats is stored.
 * Manual extras use the {@code extra:<id>} namespace.</p>
 */
public final class ChecklistState {
    public static final String EXTRA_PREFIX = "extra:";

    private static final ChecklistState EMPTY = new ChecklistState(Collections.emptySet());

    private final Set<String> checkedKeys;

    private ChecklistState(Set<String> keys) {
        this.checkedKeys = Collections.unmodifiableSet(new LinkedHashSet<>(keys));
    }

    public static ChecklistState empty() {
        return EMPTY;
    }

    public static ChecklistState of(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return EMPTY;
        }
        Set<String> copy = new LinkedHashSet<>();
        for (String key : keys) {
            if (key != null && !key.isEmpty()) {
                copy.add(key);
            }
        }
        return copy.isEmpty() ? EMPTY : new ChecklistState(copy);
    }

    public static String milestoneKey(Skill skill, int targetLevel) {
        return skill.name() + ":" + targetLevel;
    }

    public static String extraKey(String extraId) {
        return EXTRA_PREFIX + extraId;
    }

    public boolean isChecked(String key) {
        return checkedKeys.contains(key);
    }

    public Set<String> keys() {
        return checkedKeys;
    }

    public boolean isEmpty() {
        return checkedKeys.isEmpty();
    }

    /** Returns a new state with {@code key} added or removed. */
    public ChecklistState withChecked(String key, boolean checked) {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("key must not be empty");
        }
        if (checkedKeys.contains(key) == checked) {
            return this;
        }
        Set<String> copy = new LinkedHashSet<>(checkedKeys);
        if (checked) {
            copy.add(key);
        } else {
            copy.remove(key);
        }
        return new ChecklistState(copy);
    }

    /**
     * Drops manual milestone ticks that the highscores now confirm (level already reached)
     * or that no longer correspond to a tracked target. Unknown/manual extra keys are kept.
     */
    public ChecklistState pruneConfirmed(PlayerStats stats, QuestCapeRequirements requirements) {
        if (stats == null || requirements == null || checkedKeys.isEmpty()) {
            return this;
        }
        Set<String> kept = new LinkedHashSet<>();
        boolean changed = false;
        for (String key : checkedKeys) {
            if (key.startsWith(EXTRA_PREFIX)) {
                kept.add(key);
                continue;
            }
            int split = key.indexOf(':');
            if (split <= 0 || split == key.length() - 1) {
                kept.add(key);
                continue;
            }
            Skill skill;
            int level;
            try {
                skill = Skill.valueOf(key.substring(0, split));
                level = Integer.parseInt(key.substring(split + 1));
            } catch (IllegalArgumentException e) {
                kept.add(key);
                continue;
            }
            SkillRequirement requirement = requirements.requirement(skill);
            int target = requirement.targetLevel();
            if (level <= stats.level(skill) || level > target) {
                changed = true;
            } else {
                kept.add(key);
            }
        }
        return changed ? ChecklistState.of(kept) : this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ChecklistState)) {
            return false;
        }
        return checkedKeys.equals(((ChecklistState) o).checkedKeys);
    }

    @Override
    public int hashCode() {
        return Objects.hash(checkedKeys);
    }

    @Override
    public String toString() {
        return "ChecklistState" + checkedKeys;
    }
}
