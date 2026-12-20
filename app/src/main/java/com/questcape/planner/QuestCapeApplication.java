package com.questcape.planner;

import android.app.Application;

/** Application entry point holding the manual dependency container. */
public class QuestCapeApplication extends Application {
    private AppContainer appContainer;

    @Override
    public void onCreate() {
        super.onCreate();
        appContainer = AppContainer.create(this);
    }

    public AppContainer getAppContainer() {
        return appContainer;
    }

    public static AppContainer container(android.content.Context context) {
        return ((QuestCapeApplication) context.getApplicationContext()).getAppContainer();
    }
}
