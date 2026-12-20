# Quest Cape Planner

An Android app and a **RuneLite sidebar plugin** that look up an Old School RuneScape character
on the official highscores, compare their levels with the requirements for the Quest Cape, and
turn the gap into a staged, checkable training plan with multiple ways to train each skill.

The project is built with the **runelite-mobile build stack** (Gradle 8.13 wrapper, AGP 8.7.2,
compileSdk 34, build-tools 35.0.1, JDK 17, arm64 `aapt2` override from the device SDK), but is
a separate, self-contained project. All source code is **Java only** (no Kotlin source anywhere);
the Gradle build scripts use the Groovy DSL.

Source and releases: <https://github.com/CodyEdwin/quest-cape-planner>

- **Download APK:** [latest release](https://github.com/CodyEdwin/quest-cape-planner/releases/latest)
  (`QuestCapePlanner-1.1.0-debug.apk`, debug-signed, ~6 MB)
- Local build output: `app/build/outputs/apk/debug/app-debug.apk`
- Package: `com.questcape.planner` (debug builds use `com.questcape.planner.debug`)
- Min Android: 8.0 (API 26) · Target/compile SDK: 34

> **Install note:** the APK is debug-signed, which is fine for sideloading. Android will ask you
> to allow installs from your file manager/browser the first time. Do not uninstall an older
> debug-signed build before updating if you want to keep your saved profiles — install over it.

> **RuneLite sidebar plugin:** the same plan lives in RuneLite 1.13.9's sidebar with the bundled
> **JetBrainsMono Nerd Font** and **no profiles** — it reads the logged-in character's live
> levels and quest points automatically, records a baseline the first time it sees each
> character, and counts every level gained after that toward progress (with auto-ticked
> checklists). The jar (`questcapeplanner.jar`) is published through
> `runelite-mobile`'s [custom-plugins release](https://github.com/CodyEdwin/runelite-mobile/releases/tag/custom-plugins)
> and loaded from `/sdcard/RuneLite/plugins/` on RuneLite Mobile. Source, build and test
> instructions are in [`runelite-plugin/README.md`](runelite-plugin/README.md).

---

## The plan for `bakerisbeter`

Looked up on 2026-12-19 from the official OSRS highscores. Total level **1771**, combat level
**114**, 54,828,082 total XP. **14 of 24 skills already meet the Quest Cape targets.**

**10 skills left · 65 levels · 3,468,918 XP**

| Stage | # | Skill | Levels | XP left | Key quest(s) driving the target |
| --- | --- | --- | --- | ---: | --- |
| 1 · Quick wins (< 250K XP) | 1 | Runecraft | 55 → 60 (+5) | 92,787 | Desert Treasure II - The Fallen Empire |
| | 2 | Magic | 74 → 75 (+1) | 99,853 | Desert Treasure II, Dragon Slayer II |
| | 3 | Thieving | 70 → 72 (+2) | 141,054 | While Guthix Sleeps |
| | 4 | Sailing | 57 → 65 (+8) | 242,960 | The Graveyard |
| 2 · Core skilling (250K–<500K XP) | 5 | Woodcutting | 70 → 74 (+4) | 337,360 | The Blood Moon Rises |
| | 6 | Agility | 62 → 70 (+8) | 397,188 | Song of the Elves |
| | 7 | Hunter | 62 → 70 (+8) | 403,165 | Song of the Elves |
| | 8 | Construction | 60 → 70 (+10) | 461,877 | Song of the Elves |
| | 9 | Firemaking | 70 → 75 (+5) | 470,346 | Desert Treasure II - The Fallen Empire |
| 3 · Long grinds (500K+ XP) | 10 | Slayer | 60 → 74 (+14) | 822,328 | The Blood Moon Rises |

Already at target: Attack 94 (50), Defence 80 (65), Strength 99 (60), Hitpoints 94 (50),
Ranged 76 (62), Prayer 70 (50), Cooking 87 (72), Fletching 70 (70), Fishing 84 (60),
Crafting 70 (70), Smithing 78 (72), Mining 88 (70), Herblore 70 (70), Farming 71 (70).

Other Quest Cape requirements:

- **Combat level 85** (Dream Mentor) — current 114 ✅
- **Attack + Strength 130**, or 99 in either (Warriors' Guild for While Guthix Sleeps) — current 193 (94 + 99) ✅
- **200 quest points** (Dragon Slayer II) — not exposed by the highscores, so it is a manual
  checkbox saved per profile.

The app produces this table automatically from the lookup and lets you tick off every level-up
step (all 65 of them) as you train.

### Data sources

- **Highscores:** `https://secure.runescape.com/m=hiscore_oldschool/index_lite.ws?player=<rsn>`
  — parsed in the fixed 24-skill order: Attack, Defence, Strength, Hitpoints, Ranged, Prayer,
  Magic, Cooking, Woodcutting, Fletching, Fishing, Firemaking, Crafting, Smithing, Mining,
  Herblore, Agility, Thieving, Slayer, Farming, Runecraft, Hunter, Construction, Sailing.
- **Quest Cape minimum skill levels:** OSRS Wiki *Quest point cape* and
  *Quests/Requirements by skill* pages, checked **December 2026** (still accurate for all 24
  skills, including Sailing):
  Attack 50, Hitpoints 50, Mining 70, Strength 60, Agility 70, Smithing 72, Defence 65,
  Herblore 70, Fishing 60, Ranged 62, Thieving 72, Cooking 72, Prayer 50, Crafting 70,
  Firemaking 75, Magic 75, Fletching 70, Woodcutting 74, Runecraft 60, Slayer 74, Farming 70,
  Construction 70, Hunter 70, Sailing 65.
  - Mining 70 is the unboosted Song of the Elves level; 72 is the highest raw requirement
    (Making Friends with My Arm, boostable).
  - Fishing 60 is the unboosted The Fremennik Exiles level; 62 is the highest raw requirement
    (Swan Song, boostable).
  - The 24 skill targets sum to 1596. The extra combat-level and Warriors' Guild gates are
    tracked separately, which is why the Wiki's absolute-minimum "1631 total" can differ.
- **XP table and combat formula:** canonical OSRS formulas, unit-tested against known values.
- Requirements change when Jagex ships new quests. Update `QuestCapeCatalog` in the `core`
  module when that happens.

---

## Features

- **Profile-first flow.** On first launch there are no plans: you create a profile (label +
  RuneScape username), the app looks up the highscores, and the plan opens. Profiles keep
  separate snapshots, plans and checklists, so you can track multiple characters. Profiles can
  be edited (rename without touching progress, or change the RSN to reset for a new character)
  and deleted. If a lookup fails you can retry or save the profile without highscores and look
  it up later from the plan screen.
- **Live highscores lookup.** HTTPS request on a background thread with timeouts, size limit,
  HTTP status handling (404 = not found, rate-limit/forbidden, server errors, offline), and a
  strict CSV parser. No HTML scraping.
- **Staged roadmap.** Unmet skills are grouped by XP remaining: Quick wins (< 250K XP), Core
  skilling (250K–<500K XP), Long grinds (500K+ XP), sorted shortest-first inside each stage.
- **Multiple ways to train every skill.** Expanding a skill goal shows 3–4 tagged training
  paths instead of a single tip, so you can pick what fits your budget and attention span.
  For example Construction offers *Mahogany tables* (fastest, very expensive), *Oak larders*
  (balanced, much cheaper) and *Mahogany Homes contracts* (budget, relaxed); other skills
  cover fast/pricey, cheap, AFK/minigame and profit routes. Every option has a cost/effort
  tag, a method title with level hints and a short practical description.
- **Level-by-level checklists.** Every skill goal expands into milestones ("Reach level 56
  Runecraft · +3,085 XP") that you tick as you train. Milestones are saved per profile, and
  checking them updates card progress, the "Up next" card and the summary counts. When every
  step is ticked, the app prompts you to refresh the highscores.
- **Highscores-aware pruning.** Refreshing the highscores updates levels and XP, completes
  finished goals, and automatically removes checklist ticks that the new snapshot confirms.
  Manual ticks beyond the synced level are preserved.
- **Non-skill requirements.** Combat level and Attack+Strength are computed from the snapshot
  and marked met/not met; the 200 quest point requirement is a saved manual checkbox.
- **XP-based overall progress.** The profile remembers its starting XP gap; the summary and
  profile cards show how much of that gap you have closed, alongside counts for skills, levels,
  XP left and steps ticked. If requirements grow, the baseline adjusts so progress never goes
  negative.
- **Local persistence.** One versioned `profiles.json` in the app's private files directory,
  written atomically (temp file + fsync + rename). Corrupt files are quarantined rather than
  crashing the app; malformed profile entries are skipped individually.
- **Polished dark UI.** Material 3 components, custom gold/teal palette, per-skill badges,
  `RecyclerView` diffing so ticking a checkbox does not flicker the list, pull-to-refresh plus
  toolbar refresh, rotation-safe expanded state, empty states, dialogs and snackbars.

---

## Architecture

Two Gradle modules plus the standalone RuneLite plugin:

```
quest-cape-planner/
├── build.gradle, settings.gradle, gradle.properties, local.properties
├── gradlew, gradle/wrapper/            (copied from runelite-mobile)
├── build.sh                            convenience build script
├── runelite-plugin/                    RuneLite 1.13.9 sidebar plugin (javac build, no Gradle
│   ├── build.sh, test.sh               module needed; reuses core sources at compile time)
│   ├── README.md                       plugin architecture, install + JetBrainsMono NF details
│   └── src/main/java/net/runelite/questcapeplanner/
│       ├── QuestCapePlannerPlugin      @PluginDescriptor, nav button, manual event consumers,
│       │                               live levels/XP/QP capture from the logged-in character
│       ├── data/                       CharacterSnapshot, TrackedCharacter, CharacterStore,
│       │                               GsonCharacterStore, CharacterTracker (auto baselines)
│       ├── plan/                       LivePlan, LiveMilestone (baseline progress + auto checks)
│       ├── ui/                         QuestCapePanel, PlanView, QuestFonts, Icons, Palette,
│       │                               FlatButton, RoundedPanel, ...
│       └── resources/.../fonts/        JetBrainsMonoNerdFont-{Regular,Bold}.ttf + OFL.txt
├── core/                               pure Java library — zero Android dependencies
│   └── src/main/java/com/questcape/core/
│       ├── model/         Skill, SkillStat, PlayerStats, CombatLevel
│       ├── xp/            XpTable (levels 1..126)
│       ├── hiscores/      HiscoresParser, RuneScapeName, HiscoresFormatException
│       ├── requirements/  SkillRequirement, TrainingOption, QuestCapeRequirements,
│       │                  QuestCapeCatalog (targets, key quests, notes, training paths)
│       ├── checklist/     ChecklistState (immutable, milestone + extra keys, pruning)
│       └── plan/          QuestCapePlanner, QuestPlan, PlanStage, PlanStageTier,
│                          SkillGoal, Milestone, ExtraRequirement, PlanProgress
└── app/                                Android application (Java, ViewBinding)
    └── src/main/java/com/questcape/planner/
        ├── QuestCapeApplication, AppContainer      manual DI, app-scoped singletons
        ├── data/            Profile, StoreData, ProfileStore, JsonProfileStore,
        │                    ProfileRepository, HiscoresClient, HttpHiscoresClient,
        │                    HiscoresLookupException
        └── ui/
            ├── common/      AppExecutors, Format, SkillPalette
            ├── profiles/    ProfileListActivity + adapter, ProfileFormActivity
            └── dashboard/   DashboardActivity + adapter, DashboardListBuilder,
                             SummaryItem, NextStepItem, ExtrasItem, StageHeaderItem, GoalItem
```

Key design points:

- **Pure planning engine.** `core` knows nothing about Android, so the planning, XP math,
  parser, checklist pruning and progress rules are tested quickly on the JVM.
- **Immutable data.** `PlayerStats`, `ChecklistState`, `Profile`, plan models, training
  options and dashboard rows are immutable; updates produce new instances.
- **Repository pattern.** UI talks to `ProfileRepository`, which owns the in-memory profiles,
  validates mutations, normalizes usernames and delegates persistence to `ProfileStore`.
  `JsonProfileStore` handles the versioned JSON format, atomic writes and corruption recovery.
- **Manual DI.** `AppContainer` wires one repository, one highscores client, one planner, the
  catalog and a shared single-thread IO executor + main-thread handler. No reflection, no
  annotation processors, no Kotlin.
- **Thin UI.** `DashboardListBuilder` maps profile + plan + expanded skills to row items
  without Android types; `DashboardAdapter` only binds rows. Tests cover the builder too.
- **Stale-response protection.** A highscores request remembers which RSN it was for and is
  dropped if the profile was edited, deleted or the activity was destroyed before it returned.

### Checklist storage format

Manual checklist ticks are stored as short keys per profile: `SKILL:LEVEL` for milestones
(e.g. `AGILITY:63`, meaning "I have reached level 63") and `extra:<id>` for manual extras
(`extra:quest_points`). On a highscores refresh, milestone keys at or below the new level (or
above the target) are pruned because the snapshot now proves them; tabs on levels still ahead
of the synced snapshot remain ticked. Everything is saved immediately.

### JSON schema (`profiles.json`)

```json
{
  "schemaVersion": 1,
  "activeProfileId": "uuid-or-null",
  "profiles": [
    {
      "id": "uuid",
      "name": "Main",
      "username": "bakerisbeter",
      "createdAt": 1797720000000,
      "lastSyncedAt": 1797720000000,
      "baselineXpRemaining": 3468918,
      "checklist": ["AGILITY:63", "extra:quest_points"],
      "stats": {
        "overallRank": 1058639, "overallLevel": 1771, "overallXp": 54828082,
        "skills": { "ATTACK": [695478, 94, 8089892], "SAILING": [568823, 57, 206468] }
      }
    }
  ]
}
```

`stats` is omitted for profiles saved without a lookup. Unknown skill keys make `stats` load
as absent (the profile, identity and checklist are kept).

---

## Building

The build uses the same toolchain setup as `runelite-mobile`: JDK 17, Android SDK platform 34
and build-tools 35.0.1. Create `local.properties` with your SDK path (it is gitignored):

```sh
cd quest-cape-planner
echo "sdk.dir=$HOME/android-sdk" > local.properties   # or your ANDROID_HOME
./build.sh                 # = :app:assembleDebug with --no-daemon --max-workers=1
# APK -> app/build/outputs/apk/debug/app-debug.apk
```

`build.sh` picks a JDK 17 from `JAVA_HOME`, `java` on `PATH`, or the local
`$HOME/tools/jdk-17.0.21+9` toolchain. On aarch64/arm64 hosts (including building on the
Android device itself) it reads the SDK path from `local.properties` (or `ANDROID_HOME` /
`ANDROID_SDK_ROOT`) and passes `-Pandroid.aapt2FromMavenOverride=<sdk>/build-tools/35.0.1/aapt2`
because AGP's bundled `aapt2` is x86_64-only; x86_64 hosts need no override. To invoke Gradle
directly, pass the same flags yourself:

```sh
JAVA_HOME=/path/to/jdk-17 ./gradlew :app:assembleDebug --no-daemon --max-workers=1
```

Notes:

- `gradle.properties` uses `-Xmx1024m -XX:MaxMetaspaceSize=384m`, `--no-daemon` and one worker
  because the original build device is RAM-constrained (a 1.5 GB daemon got OOM-killed during
  dexing). On a normal desktop/laptop you can use the Gradle daemon and more workers.
- The project pins the template's versions (AGP 8.7.2, AndroidX versions cached on the device,
  Material 1.12.0). Lint's "newer version available" notices are intentional.
- All project source is Java; AndroidX/Material libraries bring their own transitive runtime
  artifacts (including Kotlin stdlib metadata from `androidx.annotation`/`lifecycle`) — there
  is no Kotlin source or Kotlin code written for this app.

## Testing

```sh
./build.sh :core:test :app:testDebugUnitTest
```

There are 72 JVM tests (45 in `core`, 27 in `app`); all pass, and Android Lint reports 0
errors.

- `:core:test` — XP table values, highscores parser (real `bakerisbeter` snapshot, CRLF/BOM,
  HTML/truncated/malformed rejection), RuneScape name validation, catalog targets and notes,
  checklist pruning, planner staging/totals/milestones/extras, combat thresholds, progress
  clamping, the live-quest-points planner overload (used by the RuneLite plugin), plus catalog
  checks that every skill has at least 3 distinct training paths (including Construction's
  expensive/balanced/budget trio and Sailing/Hunter alternatives).
- `:app:testDebugUnitTest` — number/XP/time formatting, dashboard row building for gaps,
  expanded goals, completed checklists, maxed accounts; `JsonProfileStore` round-trip,
  overwrite, corrupt-file quarantine and invalid-entry handling; `ProfileRepository` baseline
  math, lookup pruning, active-profile switching/deletion, identity edits vs. character
  replacement, input validation and legacy baseline repair. App tests use `org.json:json` as a
  real JSON implementation on the JVM and `unitTests.returnDefaultValues` so `android.util.Log`
  is a no-op.

### RuneLite plugin

```sh
cd runelite-plugin
./build.sh          # -> build/questcapeplanner.jar (compiles ../core + plugin, bundles fonts)
./test.sh           # 11 self-test groups (store, tracker, live progress, planner, fonts, ...)
```

See [`runelite-plugin/README.md`](runelite-plugin/README.md) for how the live character
tracking, baseline progress, auto-ticked checklists, JetBrainsMono Nerd Font loader,
hot-reload safety and the `custom-plugins` release work.

## Known limits

- Data is local to the device (Android backup may include it); there is no account or cloud
  sync.
- Quest points cannot be verified from the highscores; the 200 QP item is a manual checkbox.
- Targets are the unboosted Quest Cape minimums (with boostable Mining/Fishing handled as
  described above). The app does not model temporary boosts, quest prerequisite chains,
  ironman-only requirements or recommended combat stats beyond level 85 and the Warriors'
  Guild gate.
- Training options are short suggestions (3–4 per skill), not full guides; XP rates, prices
  and the meta change over time, so check current GE prices and guides before committing to
  an expensive method.
- No device/emulator was attached to the build environment, so Android runtime verification was
  the build, Android Lint and the JVM test suites rather than an on-device install. The RuneLite
  plugin was compiled against the official 1.13.9 runtime jar and self-tested on the JVM; the
  headless build host has no fontconfig backend, so the plugin's Swing views could not be rendered
  here for a visual check.

## Credits / provenance

- Build files, Gradle wrapper and toolchain conventions adapted from the local
  `runelite-mobile` project (which was not modified for this app).
- Quest requirement data and quest names from the Old School RuneScape Wiki
  (<https://oldschool.runescape.wiki>), checked December 2026.
- Old School RuneScape is a trademark of Jagex Ltd. This app is unofficial and not affiliated
  with or endorsed by Jagex or the RuneLite project.
