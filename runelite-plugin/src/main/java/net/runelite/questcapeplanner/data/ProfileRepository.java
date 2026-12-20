package net.runelite.questcapeplanner.data;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.hiscores.RuneScapeName;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.requirements.QuestCapeRequirements;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * In-memory source of truth for profiles, backed by a {@link ProfileStore}.
 * All public methods are synchronized and persist after each mutation.
 */
public final class ProfileRepository {
    private static final Logger log = LoggerFactory.getLogger(ProfileRepository.class);

    private final ProfileStore store;
    private final QuestCapePlanner planner;
    private final QuestCapeRequirements requirements;

    private final List<Profile> profiles = new ArrayList<>();
    private String activeProfileId;

    public ProfileRepository(ProfileStore store, QuestCapePlanner planner,
                             QuestCapeRequirements requirements) {
        this.store = store;
        this.planner = planner;
        this.requirements = requirements;

        StoreData loaded = store.load();
        for (Profile profile : loaded.profiles()) {
            if (profile.hasStats() && profile.baselineXpRemaining() < 0L) {
                long baseline = planner.xpRemaining(profile.stats(), requirements);
                profiles.add(profile.withLookup(profile.stats(), profile.lastSyncedAtMillis(),
                        baseline, profile.checklist()));
            } else {
                profiles.add(profile);
            }
        }
        String wantedActive = loaded.activeProfileId();
        activeProfileId = find(wantedActive) != null
                ? wantedActive
                : (profiles.isEmpty() ? null : profiles.get(0).id());
    }

    public synchronized List<Profile> getProfiles() {
        return Collections.unmodifiableList(new ArrayList<>(profiles));
    }

    public synchronized Profile getProfile(String id) {
        return find(id);
    }

    public synchronized String getActiveProfileId() {
        return activeProfileId;
    }

    public synchronized Profile getActiveProfile() {
        return find(activeProfileId);
    }

    public synchronized Profile createProfile(String name, String username,
                                              PlayerStats stats, long nowMillis) {
        String cleanName = cleanName(name);
        String cleanUsername = cleanUsername(username);
        long baseline = stats == null
                ? Profile.UNSET_BASELINE
                : planner.xpRemaining(stats, requirements);
        Profile profile = new Profile(
                UUID.randomUUID().toString(),
                cleanName,
                cleanUsername,
                stats,
                nowMillis,
                stats == null ? 0L : nowMillis,
                baseline,
                ChecklistState.empty());
        profiles.add(profile);
        if (activeProfileId == null) {
            activeProfileId = profile.id();
        }
        persist();
        return profile;
    }

    /** Updates only the label / username spelling, keeping stats, baseline and checklist. */
    public synchronized Profile updateIdentity(String id, String newName, String newUsername) {
        int index = indexOf(id);
        if (index < 0) {
            return null;
        }
        Profile updated = profiles.get(index).withIdentity(cleanName(newName), cleanUsername(newUsername));
        profiles.set(index, updated);
        persist();
        return updated;
    }

    /**
     * Points the profile at a different character: replaces stats, resets the checklist
     * and recomputes the plan baseline. {@code stats} may be null for an offline save.
     */
    public synchronized Profile replaceCharacter(String id, String newName, String newUsername,
                                                 PlayerStats stats, long nowMillis) {
        int index = indexOf(id);
        if (index < 0) {
            return null;
        }
        long baseline = stats == null
                ? Profile.UNSET_BASELINE
                : planner.xpRemaining(stats, requirements);
        Profile updated = profiles.get(index)
                .withIdentity(cleanName(newName), cleanUsername(newUsername))
                .withLookup(stats, nowMillis, baseline, ChecklistState.empty());
        profiles.set(index, updated);
        persist();
        return updated;
    }

    /**
     * Records a successful highscores lookup: updates stats and sync time, prunes
     * checklist ticks that are now confirmed, and keeps the XP-progress baseline.
     */
    public synchronized Profile recordLookup(String id, PlayerStats stats, long nowMillis) {
        if (stats == null) {
            throw new IllegalArgumentException("stats must not be null");
        }
        int index = indexOf(id);
        if (index < 0) {
            return null;
        }
        Profile current = profiles.get(index);
        long currentRemaining = planner.xpRemaining(stats, requirements);
        long baseline = current.baselineXpRemaining();
        if (baseline < 0L) {
            baseline = currentRemaining;
        } else if (currentRemaining > baseline) {
            baseline = currentRemaining;
        }
        ChecklistState pruned = current.checklist().pruneConfirmed(stats, requirements);
        Profile updated = current.withLookup(stats, nowMillis, baseline, pruned);
        profiles.set(index, updated);
        persist();
        return updated;
    }

    public synchronized Profile setChecklistItem(String id, String key, boolean checked) {
        int index = indexOf(id);
        if (index < 0) {
            return null;
        }
        Profile current = profiles.get(index);
        ChecklistState updatedChecklist = current.checklist().withChecked(key, checked);
        if (updatedChecklist == current.checklist()) {
            return current;
        }
        Profile updated = current.withChecklist(updatedChecklist);
        profiles.set(index, updated);
        persist();
        return updated;
    }

    public synchronized void setActiveProfile(String id) {
        if (id == null || id.equals(activeProfileId) || find(id) == null) {
            return;
        }
        activeProfileId = id;
        persist();
    }

    public synchronized boolean deleteProfile(String id) {
        int index = indexOf(id);
        if (index < 0) {
            return false;
        }
        profiles.remove(index);
        if (id.equals(activeProfileId)) {
            activeProfileId = profiles.isEmpty() ? null : profiles.get(0).id();
        }
        persist();
        return true;
    }

    private Profile find(String id) {
        if (id == null) {
            return null;
        }
        for (Profile profile : profiles) {
            if (profile.id().equals(id)) {
                return profile;
            }
        }
        return null;
    }

    private int indexOf(String id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < profiles.size(); i++) {
            if (profiles.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private static String cleanName(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Profile name must not be empty");
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Profile name must not be empty");
        }
        return trimmed;
    }

    private static String cleanUsername(String username) {
        String normalized = RuneScapeName.normalize(username);
        if (!RuneScapeName.isValid(normalized)) {
            throw new IllegalArgumentException("Invalid RuneScape username");
        }
        return normalized;
    }

    private void persist() {
        if (!store.save(new StoreData(profiles, activeProfileId))) {
            log.warn("Failed to persist profile store");
        }
    }
}
