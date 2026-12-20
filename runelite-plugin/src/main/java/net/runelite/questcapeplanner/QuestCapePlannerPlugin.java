package net.runelite.questcapeplanner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.questcape.core.model.PlayerStats;
import com.questcape.core.model.Skill;
import com.questcape.core.model.SkillStat;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.PlayerSpawned;
import net.runelite.api.events.StatChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.questcapeplanner.data.CharacterSnapshot;
import net.runelite.questcapeplanner.data.CharacterStore;
import net.runelite.questcapeplanner.data.CharacterTracker;
import net.runelite.questcapeplanner.data.GsonCharacterStore;
import net.runelite.questcapeplanner.ui.Icons;
import net.runelite.questcapeplanner.ui.QuestCapePanel;
import net.runelite.questcapeplanner.ui.QuestFonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.swing.SwingUtilities;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Consumer;

/**
 * Quest Cape Planner sidebar plugin. Reads the logged-in character's real skill
 * levels, XP and quest points directly from RuneLite (no profiles, no highscores
 * lookup), records a baseline the first time each character is seen and counts
 * every level gained afterwards toward progress.
 *
 * <p>Hot-load safe: events are registered manually with plain {@link Consumer}
 * instances (no {@code @Subscribe} methods), so the mobile app's
 * DevPluginReloader can load and reload the jar while the game is running.</p>
 */
@PluginDescriptor(
        name = "Quest Cape Planner",
        description = "Live Quest Cape skill plan from your logged-in character, with training paths",
        tags = {"quest", "cape", "skills", "planner", "checklist", "training", "live"},
        enabledByDefault = true
)
public class QuestCapePlannerPlugin extends Plugin {
    private static final Logger log = LoggerFactory.getLogger(QuestCapePlannerPlugin.class);
    private static final long STAT_XP_THROTTLE_MS = 1500L;
    private static final int QP_REFRESH_TICKS = 100;
    /** Quest points varp (matches net.runelite.api.VarPlayer.QUEST_POINTS = 101). */
    private static final int QUEST_POINTS_VARP = 101;
    /** Lowest possible total level for a real account (all skills 1 except Hitpoints 10). */
    private static final int MIN_SNAPSHOT_TOTAL_LEVEL = 33;

    /** Core skill enum -> RuneLite API skill enum, indexed by core skill ordinal. */
    private static final net.runelite.api.Skill[] API_SKILLS = new net.runelite.api.Skill[Skill.COUNT];

    static {
        for (Skill skill : Skill.values()) {
            API_SKILLS[skill.ordinal()] = net.runelite.api.Skill.valueOf(skill.name());
        }
    }

    @Inject
    private Client client;

    @Inject
    private ClientThread clientThread;

    @Inject
    private ClientToolbar clientToolbar;

    @Inject
    private EventBus eventBus;

    private CharacterTracker tracker;
    private QuestCapePanel panel;
    private NavigationButton navButton;
    private final List<EventBus.Subscriber> subscriptions = new ArrayList<>();

    private CharacterSnapshot lastPosted;
    private long lastPostedAt;
    private int ticks;

    @Override
    protected void startUp() {
        QuestFonts.register();

        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        QuestCapePlanner planner = new QuestCapePlanner();
        File dataDir = new File(System.getProperty("user.home"), ".runelite/questcape-planner");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        CharacterStore store = new GsonCharacterStore(new File(dataDir, "characters.json"), gson);
        tracker = new CharacterTracker(store);

        panel = new QuestCapePanel(tracker, planner, requirements);
        navButton = NavigationButton.builder()
                .tooltip("Quest Cape Planner")
                .icon(Icons.navIcon())
                .priority(5)
                .panel(panel)
                .build();
        clientToolbar.addNavigation(navButton);

        registerEvents();

        // Hot-loading while already logged in: sync the current character once on the client thread.
        clientThread.invokeLater(new Runnable() {
            @Override
            public void run() {
                if (client.getGameState() == GameState.LOGGED_IN) {
                    postSnapshot(captureSnapshot());
                }
            }
        });

        log.info("Quest Cape Planner started (tracked characters: {}, JetBrainsMono NF loaded: {})",
                tracker.trackedCount(), QuestFonts.isUsingBundledFont());
    }

    @Override
    protected void shutDown() {
        for (EventBus.Subscriber subscription : subscriptions) {
            eventBus.unregister(subscription);
        }
        subscriptions.clear();
        if (navButton != null) {
            clientToolbar.removeNavigation(navButton);
            navButton = null;
        }
        if (panel != null) {
            panel.dispose();
            panel = null;
        }
        lastPosted = null;
        tracker = null;
    }

    private void registerEvents() {
        // Plain Consumer instances defined in this plugin's classloader (hot-load safe).
        subscriptions.add(eventBus.register(GameStateChanged.class, new Consumer<GameStateChanged>() {
            @Override
            public void accept(GameStateChanged event) {
                onGameStateChanged();
            }
        }, 0));
        subscriptions.add(eventBus.register(StatChanged.class, new Consumer<StatChanged>() {
            @Override
            public void accept(StatChanged event) {
                onStatChanged(event);
            }
        }, 0));
        subscriptions.add(eventBus.register(PlayerSpawned.class, new Consumer<PlayerSpawned>() {
            @Override
            public void accept(PlayerSpawned event) {
                if (client.getGameState() == GameState.LOGGED_IN) {
                    postSnapshot(captureSnapshot());
                }
            }
        }, 0));
        subscriptions.add(eventBus.register(GameTick.class, new Consumer<GameTick>() {
            @Override
            public void accept(GameTick event) {
                onGameTick();
            }
        }, 0));
    }

    // ------------------------------------------------------------------
    // Client-thread event handling
    // ------------------------------------------------------------------

    private void onGameStateChanged() {
        GameState state = client.getGameState();
        if (state == GameState.LOGGED_IN) {
            postSnapshot(captureSnapshot());
        } else if (state == GameState.LOGIN_SCREEN
                || state == GameState.LOGIN_SCREEN_AUTHENTICATOR
                || state == GameState.STARTING
                || state == GameState.LOGGING_IN
                || state == GameState.UNKNOWN) {
            lastPosted = null;
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    QuestCapePanel current = panel;
                    if (current != null) {
                        current.onLoggedOut();
                    }
                }
            });
        }
        // LOADING / HOPPING / CONNECTION_LOST: keep showing the last character view.
    }

    private void onStatChanged(StatChanged event) {
        if (client.getGameState() != GameState.LOGGED_IN) {
            return;
        }
        long now = System.currentTimeMillis();
        CharacterSnapshot previous = lastPosted;
        boolean levelChanged = previous == null;
        if (previous != null) {
            Skill coreSkill = coreSkillFor(event.getSkill());
            if (coreSkill != null) {
                levelChanged = previous.stats().level(coreSkill)
                        != client.getRealSkillLevel(event.getSkill());
            }
        }
        // Capture immediately on a level-up (or first snapshot); throttle plain XP updates.
        if (levelChanged || now - lastPostedAt >= STAT_XP_THROTTLE_MS) {
            postSnapshot(captureSnapshot());
        }
    }

    private void onGameTick() {
        if (client.getGameState() != GameState.LOGGED_IN) {
            return;
        }
        ticks++;
        // Retry until the first valid snapshot arrives, then refresh quest points / XP once a minute.
        if (lastPosted == null || ticks % QP_REFRESH_TICKS == 0) {
            postSnapshot(captureSnapshot());
        }
    }

    // ------------------------------------------------------------------
    // Snapshot capture
    // ------------------------------------------------------------------

    /**
     * Reads the logged-in character's real levels, XP and quest points from RuneLite.
     * Returns {@code null} while not logged in or while the client is still populating
     * skills (so an incomplete snapshot can never become a character's baseline).
     */
    private CharacterSnapshot captureSnapshot() {
        if (client.getGameState() != GameState.LOGGED_IN) {
            return null;
        }
        Player local = client.getLocalPlayer();
        String name = local == null ? null : local.getName();
        if (name == null || name.trim().isEmpty()) {
            return null;
        }

        EnumMap<Skill, SkillStat> skills = new EnumMap<>(Skill.class);
        int totalLevel = 0;
        long totalXp = 0L;
        for (Skill skill : Skill.values()) {
            net.runelite.api.Skill apiSkill = API_SKILLS[skill.ordinal()];
            int level = client.getRealSkillLevel(apiSkill);
            int xp = client.getSkillExperience(apiSkill);
            if (level <= 0 || level > SkillStat.MAX_LEVEL || xp < 0) {
                return null;
            }
            long xpLong = xp;
            skills.put(skill, new SkillStat(SkillStat.UNRANKED, level, xpLong));
            totalLevel += level;
            totalXp += xpLong;
        }
        if (totalLevel < MIN_SNAPSHOT_TOTAL_LEVEL || totalXp <= 0L) {
            return null;
        }

        int questPoints = client.getVarpValue(QUEST_POINTS_VARP);
        if (questPoints < 0) {
            questPoints = 0;
        }
        PlayerStats stats = new PlayerStats(SkillStat.UNRANKED, totalLevel, totalXp, skills);
        return new CharacterSnapshot(name.trim(), stats, questPoints);
    }

    private void postSnapshot(CharacterSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        lastPosted = snapshot;
        lastPostedAt = System.currentTimeMillis();
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                QuestCapePanel current = panel;
                if (current != null) {
                    current.onCharacterSnapshot(snapshot);
                }
            }
        });
    }

    private static Skill coreSkillFor(net.runelite.api.Skill apiSkill) {
        if (apiSkill == null) {
            return null;
        }
        for (Skill skill : Skill.values()) {
            if (API_SKILLS[skill.ordinal()] == apiSkill) {
                return skill;
            }
        }
        return null;
    }
}
