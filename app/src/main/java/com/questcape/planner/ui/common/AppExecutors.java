package com.questcape.planner.ui.common;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** App-scoped background executor (network) and main-thread handler. */
public final class AppExecutors {
    private final ExecutorService ioExecutor;
    private final Handler mainHandler;

    public AppExecutors() {
        this.ioExecutor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "questcape-io");
            thread.setDaemon(true);
            return thread;
        });
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void io(Runnable task) {
        ioExecutor.execute(task);
    }

    public void main(Runnable task) {
        mainHandler.post(task);
    }
}
