# Quest Cape Planner — RuneLite sidebar plugin

The same Quest Cape planning idea as the Android app, living in RuneLite's sidebar. Built for
RuneLite 1.13.x (pinned 1.13.9 in RuneLite Mobile; compiled against both the official 1.13.9
client/API jars and the merged runtime jar bundled with `runelite-mobile`) and shipped through
`runelite-mobile`'s **custom-plugins** release (`questcapeplanner.jar`).

## What it does

- Adds a **Quest Cape Planner** button (gold shield icon) to the RuneLite sidebar. The panel
  switches views in place: onboarding, create/edit profile form, and the plan dashboard.
- **Profiles** — create a profile with a label and RuneScape username; highscores are looked up
  automatically and the plan opens. Switch profiles with the combo box; Sync, Edit and Delete
  actions are inline (delete uses an in-panel confirmation, no modal dialogs). If a lookup fails
  you can retry or save the profile without highscores and look it up later.
- **Plan** — hero summary with XP progress, goals/levels/XP left and targets met; an **Up next**
  card with the next milestone and a *View steps* button that expands and scrolls to that skill;
  **Other requirements** (combat level, Attack+Strength and a saved 200 QP checkbox); and the
  three stages (Quick wins / Core skilling / Long grinds) from the shared core planner.
- **Multiple ways to train** — every skill goal expands to show 3–4 tagged training paths
  (e.g. Construction: Mahogany tables · fast/very expensive; Oak larders · balanced/cheaper;
  Mahogany Homes contracts · budget/relaxed) plus the level-by-level checklist.
- **Persistence** — profiles, stats snapshot, XP baseline and checklist are saved after every
  change to `~/.runelite/questcape-planner/profiles.json` using the same versioned JSON schema
  as the Android app (`schemaVersion: 1`). Writes are atomic; corrupt files are quarantined.
  On mobile `user.home` points at the app's RuneLite data dir, so profiles live alongside the
  rest of your RuneLite data.
- **Official highscores only** — `https://secure.runescape.com/m=hiscore_oldschool/index_lite.ws`,
  parsed by the shared `core` parser (24 skills including Sailing), fetched on a background
  daemon thread. Stale responses are dropped if you switch/edit/delete the profile while a lookup
  is in flight.

## JetBrainsMono Nerd Font

The panel uses **JetBrainsMono Nerd Font** for all text (Regular + Bold), bundled in the jar:

```
net/runelite/questcapeplanner/fonts/JetBrainsMonoNerdFont-Regular.ttf   (~2.5 MB)
net/runelite/questcapeplanner/fonts/JetBrainsMonoNerdFont-Bold.ttf      (~2.5 MB)
net/runelite/questcapeplanner/fonts/OFL.txt                             (SIL OFL 1.1)
```

`QuestFonts` loads both TTFs with `Font.createFont` from the plugin jar, registers them and
derives every font through `regular(size)` / `bold(size)`. The font's Nerd Font glyphs are used
for UI icons (shield, refresh, edit, trash, chevrons, check circles, clock, etc.). If a JVM has
no native font backend, the loader falls back to a logical monospaced font instead of failing.

## Architecture

```
runelite-plugin/
├── build.sh                  compiles core + plugin, bundles fonts -> build/questcapeplanner.jar
├── test.sh                   builds and runs PluginSelfTest (pass --live for a real lookup)
└── src/main/java/
    ├── net/runelite/questcapeplanner/
    │   ├── QuestCapePlannerPlugin.java     @PluginDescriptor, nav button, lifecycle, executor
    │   ├── data/                           Profile, StoreData, ProfileStore, GsonProfileStore,
    │   │                                   ProfileRepository, HiscoresClient, HttpHiscoresClient,
    │   │                                   HiscoresLookupException
    │   └── ui/                             QuestCapePanel (PluginPanel + controller/state),
    │                                       PlanView, ProfileFormView, Palette, QuestFonts,
    │                                       Icons, Ui, FlatButton, RoundedPanel, ProgressBar,
    │                                       SkillBadge, Pill, CheckIcon, ThinScrollBarUI,
    │                                       VStackLayout, ScrollableContent, SkillPalette, Format
    └── resources/net/runelite/questcapeplanner/fonts/  (JetBrainsMono Nerd Font + OFL.txt)
```

- Pure planning logic, XP table, highscores parser, quest catalog and checklist pruning come
  from `../core/src/main/java` (the same code the Android app uses) and are compiled into the
  plugin jar under `com.questcape.core.*`.
- `QuestCapePanel` extends `PluginPanel(false)` (own dark scroll pane with a thin scrollbar)
  and swaps between `PlanView` and `ProfileFormView`; expanded goals, delete confirmation,
  refresh/flash/error state and background lookup tokens live in the panel.
- Hot-load safe: **no `@Subscribe` methods and no RuneLite event bus registrations** are needed,
  so `runelite-mobile`'s `DevPluginReloader` can load/reload the jar while the game is running.
- Styling mirrors the Android app: dark gold/teal palette, rounded cards, gradient hero card,
  custom progress bars, skill colour badges, custom checkboxes and Nerd Font icon buttons.

## Build

Requirements: JDK 17 and a runtime jar that includes RuneLite's client classes and bundled
dependencies (Gson, Guice, slf4j). By default the build uses the merged jar bundled with
`runelite-mobile/runelite/src/main/assets/components/runelite/runelite.jar`; set `RUNELITE_JAR`
to use another one. The sources also compile cleanly against the official 1.13.9
`client-1.13.9.jar` + `runelite-api-1.13.9.jar` and their dependency jars.

```sh
cd runelite-plugin
./build.sh           # -> build/questcapeplanner.jar (~2.8 MB incl. fonts)
./test.sh --live     # build + standalone self-test (fonts, descriptor, planner, store, repo, live lookup)
```

`./test.sh` without `--live` skips the network lookup. The self-test runs 9 groups: font
resources/TTF headers, `@PluginDescriptor`, shared planner for the `bakerisbeter` fixture
(10 goals / 65 levels / 3,468,918 XP + Construction's three paths), formatting, Gson store
round-trip + corrupt quarantine + invalid stats, repository lifecycle, checklist pruning,
baseline monotonicity, and live highscores lookup/HTTP error mapping.

> UI rendering can't be exercised on the headless build host (its JVM has no fontconfig
> backend), so verification here is compilation against the real RuneLite 1.13.9 runtime jar,
> the JVM self-test, and jar/resource inspection. Try it in RuneLite / RuneLite Mobile for the
> visual check.

## Install / publish

- **RuneLite Mobile:** the jar is in `runelite-mobile/release-plugins/questcapeplanner.jar` and
  uploaded to the `custom-plugins` GitHub release. Copy it to
  `/sdcard/RuneLite/plugins/questcapeplanner.jar` (the running client hot-reloads it within a
  couple of seconds), or use *Update* / `Ctrl+Shift+U` in game, which fetches all jars listed in
  the release's `plugins.txt`.
- **RuneLite desktop:** copy the jar into `~/.runelite/sideloaded-plugins/` with developer mode
  enabled (the plugin has no `@Subscribe` requirements). Enable **Quest Cape Planner** in the
  plugin list if needed, then open its shield button in the sidebar.
- **Republish from `runelite-mobile`:**

  ```sh
  cp ../quest-cape-planner/runelite-plugin/build/questcapeplanner.jar release-plugins/
  env -u GITHUB_TOKEN scripts/publish_custom_plugins.sh
  ```

## Notes and limits

- Same data caveats as the app: targets are the December 2026 Quest Cape minimums (Mining 70 /
  Fishing 60 unboosted with notes), 200 QP is manual, temporary boosts/quest prerequisite chains
  are not modelled, and training paths are short guide summaries rather than full guides.
- The live highscores feed occasionally returns transient 502/403 responses; the panel shows the
  error under the profile bar and the Sync button retries.
- Profiles are local to this machine / device. The JSON schema matches the Android app, so a
  profile file can be copied between `.runelite/questcape-planner/profiles.json` and the app's
  data if desired.
- Not affiliated with or endorsed by Jagex or the RuneLite project. JetBrainsMono Nerd Font is
  licensed under the SIL Open Font License 1.1 (`OFL.txt` in the jar).
