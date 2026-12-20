package com.questcape.planner.data;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.PlayerStats;

import java.util.Objects;

/**
 * One character profile: display name, RuneScape username, last highscores snapshot,
 * plan baseline and checklist. Immutable; repository methods return updated copies.
 */
public final class Profile {
    /** Baseline XP remaining before any sync, or when the profile has no stats yet. */
    public static final long UNSET_BASELINE = -1L;

    private final String id;
    private final String name;
    private final String username;
    private final PlayerStats stats;
    private final long createdAtMillis;
    private final long lastSyncedAtMillis;
    private final long baselineXpRemaining;
    private final ChecklistState checklist;

    public Profile(String id, String name, String username, PlayerStats stats,
                   long createdAtMillis, long lastSyncedAtMillis,
                   long baselineXpRemaining, ChecklistState checklist) {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("id must not be empty");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name must not be empty");
        }
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("username must not be empty");
        }
        this.id = id;
        this.name = name;
        this.username = username;
        this.stats = stats;
        this.createdAtMillis = createdAtMillis;
        this.lastSyncedAtMillis = lastSyncedAtMillis;
        this.baselineXpRemaining = baselineXpRemaining;
        this.checklist = checklist == null ? ChecklistState.empty() : checklist;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String username() {
        return username;
    }

    /** Last highscores snapshot, or {@code null} when the profile was saved without a lookup. */
    public PlayerStats stats() {
        return stats;
    }

    public boolean hasStats() {
        return stats != null;
    }

    public long createdAtMillis() {
        return createdAtMillis;
    }

    public long lastSyncedAtMillis() {
        return lastSyncedAtMillis;
    }

    public long baselineXpRemaining() {
        return baselineXpRemaining;
    }

    public ChecklistState checklist() {
        return checklist;
    }

    /** Updates only the label / username, keeping stats and checklist untouched. */
    public Profile withIdentity(String newName, String newUsername) {
        return new Profile(id, newName, newUsername, stats, createdAtMillis,
                lastSyncedAtMillis, baselineXpRemaining, checklist);
    }

    /** Applies a highscores lookup (or resets the plan when {@code newStats} is null). */
    public Profile withLookup(PlayerStats newStats, long syncedAtMillis,
                              long newBaselineXpRemaining, ChecklistState newChecklist) {
        long syncedAt = newStats == null ? 0L : syncedAtMillis;
        long baseline = newStats == null ? UNSET_BASELINE : newBaselineXpRemaining;
        return new Profile(id, name, username, newStats, createdAtMillis,
                syncedAt, baseline, newChecklist == null ? ChecklistState.empty() : newChecklist);
    }

    public Profile withChecklist(ChecklistState newChecklist) {
        return new Profile(id, name, username, stats, createdAtMillis,
                lastSyncedAtMillis, baselineXpRemaining, newChecklist);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Profile)) {
            return false;
        }
        Profile that = (Profile) o;
        return createdAtMillis == that.createdAtMillis
                && lastSyncedAtMillis == that.lastSyncedAtMillis
                && baselineXpRemaining == that.baselineXpRemaining
                && id.equals(that.id)
                && name.equals(that.name)
                && username.equals(that.username)
                && Objects.equals(stats, that.stats)
                && checklist.equals(that.checklist);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, username, stats, createdAtMillis, lastSyncedAtMillis,
                baselineXpRemaining, checklist);
    }
}
