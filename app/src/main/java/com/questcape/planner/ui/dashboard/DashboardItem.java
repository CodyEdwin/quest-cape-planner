package com.questcape.planner.ui.dashboard;

/** Row model rendered by {@link DashboardAdapter}; each row exposes a stable key for diffing. */
public interface DashboardItem {
    String key();
}
