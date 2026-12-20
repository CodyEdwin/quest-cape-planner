# Quest Cape Planner — RuneLite sidebar plugin

The same Quest Cape planning idea as the Android app, living in RuneLite's sidebar and powered
by **your logged-in character's live levels** — no profiles, no highscores lookups, no forms.
Built for RuneLite 1.13.x (pinned 1.13.9 in RuneLite Mobile; compiled against both the official
1.13.9 client/API jars and the merged runtime jar bundled with `runelite-mobile`) and shipped
through `runelite-mobile`'s **custom-plugins** release (`questcapeplanner.jar`).

## How it works

- Adds a **Quest Cape Planner** button (gold shield icon) to the RuneLite sidebar.
- **No profiles.** When you're logged out, the panel shows a short "Log in to your character"
  card. As soon as RuneLite reports a logged-in character, the plugin reads that character's
  real skill levels, XP and quest points directly from the client (`Client.getRealSkillLevel`,
  `getSkillExperience`, `getVarpValue(QUEST_POINTS)`) and shows the plan automatically.
- **Go by characters.** Tracking is keyed automatically by character name (case-insensitive).
  Each character gets its own baseline; switching characters or logging back in on another
  character just shows that character's own progress. There is no profile editor, switcher or
  delete UI.
- **Progress starts the first time the plugin sees a character.** The first valid snapshot for
  a character is saved as its baseline in `~/.runelite/questcape-planner/characters.json`.
  Progress is **levels gained since that baseline** toward the Quest Cape targets, divided by
  the levels that were needed when tracking started. If `bakerisbeter` starts 65 levels short,
  every level gained in an unmet skill afterwards bumps progress by 1/65 (e.g. Agility
  62 → 63 shows 1/65 and 2%, with the checklist step "Reach level 63" ticked automatically).
  Levels gained in skills already at/above target don't count; progress caps at each target.
  The card shows "Started <date> · +N levels" and the summary shows "N of M levels gained".
- **Live updates.** Subscribes to `GameStateChanged`, `StatChanged`, `PlayerSpawned` and
  `GameTick`:
  - level-ups are detected immediately and re-render the plan, progress bar, cards and flash a
    "Level up! <Skill> <level> · <gained> of <needed> levels gained" banner;
  - XP-only changes refresh the remaining-XP labels at a calm interval;
  - logout/login switches the view automatically;
  - quest points are read live from the game varp, so the 200 QP requirement is automatic
    (no manual checkbox) and refreshes at least once a minute.
- **Auto-ticked checklist.** Every active goal lists levels from the character's baseline
  level (or current level, whichever is lower) up to the target. Steps are ticked purely from
  the live level — there is no manual milestone state to save. Remaining steps show the XP
  needed from the current XP for the next level and level deltas after that.
- **Plan content** — character card (total level, combat, start date, levels gained), hero
  summary (progress since start, skills/levels/XP left, targets met), **Up next** card with
  *View steps* (expands and scrolls to that goal), **Other requirements** (combat level,
  Attack+Strength, live quest points) and the three stages (Quick wins / Core skilling / Long
  grinds) from the shared core planner.
- **Multiple ways to train** — every skill goal expands to show 3–4 tagged training paths
  (e.g. Construction: Mahogany tables · fast/very expensive; Oak larders · balanced/cheaper;
  Mahogany Homes contracts · budget/relaxed) plus the auto-ticked checklist.
- **Persistence** — only the per-character baselines are stored, in
  `~/.runelite/questcape-planner/characters.json` (schemaVersion 2). Writes are atomic; corrupt
  files are quarantined. The previous plugin's `profiles.json` is no longer used and can be
  deleted.

## JetBrainsMono Nerd Font

The panel uses **JetBrainsMono Nerd Font** for all text (Regular + Bold), bundled in the jar:

```
net/runelite/questcapeplanner/fonts/JetBrainsMonoNerdFont-Regular.ttf   (~2.5 MB)
net/runelite/questcapeplanner/fonts/JetBrainsMonoNerdFont-Bold.ttf      (~2.5 MB)
net/runelite/questcapeplanner/fonts/OFL.txt                             (SIL OFL 1.1)
```

`QuestFonts` loads both TTFs with `Font.createFont` from the plugin jar, registers them and
derives every font through `regular(size)` / `bold(size)`. Nerd Font glyphs are used for UI
icons (shield, chevrons, check circles, etc.). If a JVM has no native font backend, the loader
falls back to a logical monospaced font instead of failing.

## Architecture

```
runelite-plugin/
├── build.sh                  compiles core + plugin, bundles fonts -> build/questcapeplanner.jar
├── test.sh                   builds and runs PluginSelfTest
└── src/main/java/
    ├── net/runelite/questcapeplanner/
    │   ├── QuestCapePlannerPlugin.java     @PluginDescriptor, nav button, lifecycle,
    │   │                                   manual EventBus consumers (hot-load safe),
    │   │                                   client snapshot capture (levels/XP/QP)
    │   ├── data/                           CharacterSnapshot, TrackedCharacter, CharacterStore,
    │   │                                   GsonCharacterStore, CharacterTracker
    │   ├── plan/                           LivePlan, LiveMilestone (baseline progress +
    │   │                                   auto-ticked checklists)
    │   └── ui/                             QuestCapePanel (PluginPanel + controller),
    │                                       PlanView, Palette, QuestFonts, Icons, Ui,
    │                                       FlatButton, RoundedPanel, ProgressBar,
    │                                       SkillBadge, Pill, CheckIcon, ThinScrollBarUI,
    │                                       VStackLayout, ScrollableContent, SkillPalette, Format
    └── resources/net/runelite/questcapeplanner/fonts/  (JetBrainsMono Nerd Font + OFL.txt)
```

- Pure planning logic, XP table, quest catalog and requirement checks come from
  `../core/src/main/java` (shared with the Android app) and are compiled into the plugin jar
  under `com.questcape.core.*`. The core planner has a live-quest-points overload
  (`buildPlan(stats, requirements, checklist, liveQuestPoints)`) used by the plugin; the
  Android app keeps its existing 3-argument manual-QP behaviour.
- `LivePlan` combines `TrackedCharacter` + `CharacterSnapshot` + the core `QuestPlan`, computes
  baseline-to-current progress and builds baseline-aware checklists.
- `QuestCapePanel` extends `PluginPanel(false)` (own dark scroll pane with a thin scrollbar),
  keeps expanded goals, the flash message timer and render throttling, and swaps between the
  logged-out card and the live plan. It has no network or profile code.
- Hot-load safe: events are registered manually with plain `Consumer` instances in
  `startUp()` and unregistered in `shutDown()` (no `@Subscribe` methods), so
  `runelite-mobile`'s `DevPluginReloader` can load/reload the jar while the game is running.

## Build

Requirements: JDK 17 and a runtime jar that includes RuneLite's client classes and bundled
dependencies (Gson, Guice, slf4j). By default the build uses the merged jar bundled with
`runelite-mobile/runelite/src/main/assets/components/runelite/runelite.jar`; set `RUNELITE_JAR`
to use another one. The sources also compile cleanly against the official 1.13.9
`client-1.13.9.jar` + `runelite-api-1.13.9.jar` and their dependency jars.

```sh
cd runelite-plugin
./build.sh           # -> build/questcapeplanner.jar (~2.8 MB incl. fonts)
./test.sh            # build + standalone JVM self-test (11 groups)
```

The self-test covers: bundled font resources/TTF headers + loader fallback, `@PluginDescriptor`,
core planner + live-QP overload for the `bakerisbeter` fixture (10 goals / 65 levels /
3,468,918 XP, Construction's three training paths), formatting, character store round-trip /
corrupt quarantine / missing-XP fallback / invalid entries, `CharacterTracker` auto-baseline
behaviour (case-insensitive lookup, baseline never reset by later stats), and `LivePlan`:
0/65 at baseline, level-ups counted (e.g. +3 levels = 3/65 = 5%, checklist auto-ticks, next
step XP uses live XP), levels above target ignored/capped, all-targets-met-at-start = 100%,
and live quest points.

> UI rendering can't be exercised on the headless build host (its JVM has no fontconfig
> backend), so verification here is compilation against the real RuneLite runtime jars, the
> JVM self-test, and jar/resource inspection. Try it in RuneLite / RuneLite Mobile for the
> visual check.

## Install / publish

- **RuneLite Mobile:** the jar is in `runelite-mobile/release-plugins/questcapeplanner.jar` and
  uploaded to the `custom-plugins` GitHub release. Copy it to
  `/sdcard/RuneLite/plugins/questcapeplanner.jar` (the running client hot-reloads it within a
  couple of seconds), or use *Update* / `Ctrl+Shift+U` in game, which fetches all jars listed in
  the release's `plugins.txt`.
- **RuneLite desktop:** copy the jar into `~/.runelite/sideloaded-plugins/` with developer mode
  enabled. Log in and open the shield button in the sidebar.
- **Republish from `runelite-mobile`:**

  ```sh
  cp ../quest-cape-planner/runelite-plugin/build/questcapeplanner.jar release-plugins/
  env -u GITHUB_TOKEN scripts/publish_custom_plugins.sh
  ```

## Notes and limits

- Data caveats match the app: targets are the December 2026 Quest Cape minimums (Mining 70 /
  Fishing 60 unboosted with notes), temporary boosts and quest prerequisite chains are not
  modelled, and training paths are short guide summaries rather than full guides.
- Baselines are local to this machine / device (`characters.json`). Deleting that file resets
  "progress since start" for all characters (plans themselves are always recomputed live).
- If a character is renamed, it is treated as a new character with a fresh baseline.
- The quest point varp id is `101` (matching `net.runelite.api.VarPlayer.QUEST_POINTS`); it is a
  constant so the plugin compiles against both 1.13.8-era and 1.13.9 runtime jars.
- Not affiliated with or endorsed by Jagex or the RuneLite project. JetBrainsMono Nerd Font is
  licensed under the SIL Open Font License 1.1 (`OFL.txt` in the jar).
