package net.runelite.questcapeplanner;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.questcapeplanner.data.GsonProfileStore;
import net.runelite.questcapeplanner.data.HttpHiscoresClient;
import net.runelite.questcapeplanner.data.ProfileRepository;
import net.runelite.questcapeplanner.data.ProfileStore;
import net.runelite.questcapeplanner.ui.Icons;
import net.runelite.questcapeplanner.ui.QuestCapePanel;
import net.runelite.questcapeplanner.ui.QuestFonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Quest Cape Planner sidebar plugin. Hot-loadable build: it registers no
 * {@code @Subscribe} methods and has no RuneLite event dependencies, so it works
 * both in RuneLite desktop and when loaded/reloaded by the mobile app's
 * DevPluginReloader.
 */
@PluginDescriptor(
        name = "Quest Cape Planner",
        description = "Quest Cape skill plan, training paths and saved checklists in the sidebar",
        tags = {"quest", "cape", "skills", "planner", "checklist", "hiscores", "training"},
        enabledByDefault = true
)
public class QuestCapePlannerPlugin extends Plugin {
    private static final Logger log = LoggerFactory.getLogger(QuestCapePlannerPlugin.class);

    @Inject
    private ClientToolbar clientToolbar;

    private ExecutorService executor;
    private QuestCapePanel panel;
    private NavigationButton navButton;

    @Override
    protected void startUp() {
        QuestFonts.register();

        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        QuestCapePlanner planner = new QuestCapePlanner();
        File dataDir = new File(System.getProperty("user.home"), ".runelite/questcape-planner");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        ProfileStore store = new GsonProfileStore(new File(dataDir, "profiles.json"), gson);
        ProfileRepository repository = new ProfileRepository(store, planner, requirements);

        executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "QuestCapePlanner-io");
            thread.setDaemon(true);
            return thread;
        });

        panel = new QuestCapePanel(repository, new HttpHiscoresClient(), planner, requirements, executor);
        navButton = NavigationButton.builder()
                .tooltip("Quest Cape Planner")
                .icon(Icons.navIcon())
                .priority(5)
                .panel(panel)
                .build();
        clientToolbar.addNavigation(navButton);

        log.info("Quest Cape Planner started (profiles: {}, JetBrainsMono NF loaded: {})",
                repository.getProfiles().size(), QuestFonts.isUsingBundledFont());
    }

    @Override
    protected void shutDown() {
        if (navButton != null) {
            clientToolbar.removeNavigation(navButton);
            navButton = null;
        }
        if (panel != null) {
            panel.dispose();
            panel = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }
}
