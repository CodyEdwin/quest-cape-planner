package com.questcape.planner;

import android.content.Context;

import com.questcape.core.plan.QuestCapePlanner;
import com.questcape.core.requirements.QuestCapeCatalog;
import com.questcape.core.requirements.QuestCapeRequirements;
import com.questcape.planner.data.HttpHiscoresClient;
import com.questcape.planner.data.HiscoresClient;
import com.questcape.planner.data.JsonProfileStore;
import com.questcape.planner.data.ProfileRepository;
import com.questcape.planner.data.ProfileStore;
import com.questcape.planner.ui.common.AppExecutors;

import java.io.File;

/**
 * Manual dependency-injection container: one repository, one highscores client,
 * one planner and one shared executor for the whole process.
 */
public final class AppContainer {
    private final ProfileRepository profileRepository;
    private final HiscoresClient hiscoresClient;
    private final QuestCapePlanner planner;
    private final QuestCapeRequirements requirements;
    private final AppExecutors executors;

    private AppContainer(ProfileRepository profileRepository,
                         HiscoresClient hiscoresClient,
                         QuestCapePlanner planner,
                         QuestCapeRequirements requirements,
                         AppExecutors executors) {
        this.profileRepository = profileRepository;
        this.hiscoresClient = hiscoresClient;
        this.planner = planner;
        this.requirements = requirements;
        this.executors = executors;
    }

    public static AppContainer create(Context context) {
        QuestCapeRequirements requirements = QuestCapeCatalog.get();
        QuestCapePlanner planner = new QuestCapePlanner();
        ProfileStore store = new JsonProfileStore(new File(context.getFilesDir(), "profiles.json"));
        ProfileRepository repository = new ProfileRepository(store, planner, requirements);
        return new AppContainer(repository, new HttpHiscoresClient(), planner, requirements, new AppExecutors());
    }

    public ProfileRepository profileRepository() {
        return profileRepository;
    }

    public HiscoresClient hiscoresClient() {
        return hiscoresClient;
    }

    public QuestCapePlanner planner() {
        return planner;
    }

    public QuestCapeRequirements requirements() {
        return requirements;
    }

    public AppExecutors executors() {
        return executors;
    }
}
