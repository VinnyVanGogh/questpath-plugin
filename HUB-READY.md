# Quest Route: Plugin Hub readiness

Prepared 2026-11-29 (RUNELITE-569). **Not submitted.** Nothing was opened,
commented on or sent to `runelite/plugin-hub`. The Board submits after testing
in game. Hub freeze applies: this PR changes docs plus a test-only
`build.gradle` change (test JVM temp dir under `build/`). No plugin code, no
features.

Status key: **done** (already true, evidence given), **fixed** (fixed in this
PR), **BOARD** (only the Board can do it).

## Checklist

| Item | Status | Evidence |
| --- | --- | --- |
| `runelite-plugin.properties` | done | `displayName=Quest Route`, `author=VinnyVanGogh`, description, tags `quest,combat,pure,ironman,planner,build`, `version=1.0.0`, `plugins=com.vinnyvangogh.questroute.QuestRoutePlugin`, `build=standard`. Class exists, `@PluginDescriptor(name = "Quest Route")` |
| Config group fits settings panel | done | group `questroute`, specific and not generic; old `questpath` group copied once by `ConfigGroupMigration`. Group and every `keyName` freeze on first publish |
| Licence | done | `LICENSE` is BSD 2-Clause, root of repo |
| OSRS Wiki data attribution (CC BY-NC-SA) | **fixed** | README had none. Added "Data attribution" section under Licence naming the wiki, CC BY-NC-SA 3.0, and that the data keeps that licence. Note: NC-SA on bundled data is the Board's call to accept; the Hub itself does not police it |
| README / docs match what ships | done | README sections checked against `PanelSections` tabs (Combat, Skills, Quests, Items, Group, View) and the Quest Helper removal; it says Quest Helper integration is not in this version. No dead feature is described as shipping |
| `docs/hub-submission.md` test count | **fixed** | said 739 `@Test`; suite is now 931 tests |
| No reflection / process / sound / HTTP | done | grep over `src/main` for `getResource(`, `Class.forName`, `java.io.File`, `RUNELITE_DIR`, `Thread.sleep`, `new Gson`, `HttpURLConnection`, `okhttp`, `Desktop.`, `ProcessBuilder`, `log.info`, `javax.sound` finds only two comments. `NoReflectionTest`, `HubRulesTest`, `StartUpThreadingTest` pass. Audio goes through `AudioPlayer` |
| Network calls | done | none from `src/main`; no `warning=` needed in manifest. Party sharing is off by default and uses `PartyService` only |
| Dependencies | done | `build.gradle`: `compileOnly` client and Lombok; test-only junit and jshell. No other plugin is a dependency. Shortest Path is reached by `PluginMessage` and optional; Quest Helper is not used at all in this version (quest-helper#2756 / #2846 pending) |
| `icon.png` | done | 48x48 RGBA PNG, 286 bytes |
| Size under 200k tokens | done, **thin margin** | `python3 tools/tokcount.py`: TOTAL **198,195** tokens on main+PR (Board review 2026-11-29), about **1.8k** below the limit. Any new feature will likely cross it. Hub freeze should hold until this is trimmed |
| Build and tests | done | `./gradlew test` on main+PR, unsandboxed: **931 tests, 0 failures** |
| Repo is public | **BOARD** | could not confirm from this run. On 2026-11-14 it was 404 unauthenticated. The Hub needs a public repo |
| Slug `quest-route` free | **BOARD** | recheck `plugins/quest-route` on `runelite/plugin-hub` master immediately before submitting |
| Agent scaffolding tracked in repo | **BOARD** | `AGENTS.md`, `CLAUDE.md`, `docs/prompts/build-guard-standalone.md`, `.staypoint/test.toml`, `.github/FUNDING.yml` are tracked. Removing them changes how agent runs on this repo are briefed, so not done here. They do not break the build or any Hub rule |
| Screenshots | **BOARD** | `bank-tab`, `ge-buy-list`, `ge-collected`, `passing-a-shop` still show the old name "Quest Path". Player names visible in `ge-collected` (`VinnyWanGogh`) and `passing-a-shop` (`Ship Wrek`): confirm they are your own accounts or retake with placeholders. Other images not reviewed for names. Needs a logged-in client |

## Build and test totals

`./gradlew test` on main+PR (RuneLite client `latest.release`), run outside
the StayPoint sandbox on 2026-11-29: **931 tests, 0 failures**, BUILD
SUCCESSFUL. The Ship Review suite on `5de10d3` also finished BUILD SUCCESSFUL.

An earlier sandboxed run had 3 `OverlayDisplayModeTest` failures at
`FontManager.<clinit>` (`Problem reading font data`): the sandbox blocked the
JVM's font temp files. The test-only `build.gradle` change in this PR keeps
those temp files under `build/`; no plugin code changed.

## Manifest

File `plugins/quest-route` in your fork of `runelite/plugin-hub`, no extension:

```
repository=https://github.com/VinnyVanGogh/questpath-plugin.git
commit=<full 40-char SHA of main after this PR merges>
```

The commit is not known yet: it is the merge commit of this PR on `main`. After
the Board merges, get it with `git rev-parse origin/main` (40 characters, not
abbreviated) and check that `git show <sha>:runelite-plugin.properties` is the
file above. No `warning=` line: the plugin contacts no third-party server.

The PR body draft is in `docs/hub-submission.md` section 3. Write the final one
from the submitted commit.

## In-game test steps (Board, before submitting)

Run `./gradlew run`, log in per
[Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).
I cannot verify any of this.

1. **Start-up:** enable Quest Route, sidebar button appears, no errors in the
   log. Disable and re-enable once.
2. **Setup:** first run asks account type and quest types, then shows a route.
   Close and reopen the client: setup and route are kept.
3. **Tabs:** open Combat, Skills, Quests, Items, Group, View. Numbers look right
   for your account. Combat tab: next combat level cost per stat.
4. **Build rules (the point of the plugin):** on a capped account, a quest that
   would give XP in a capped skill is marked blocked with its blocker chain.
5. **Quest warning:** start a quest you cannot finish; popup and chat line list
   what is missing. Dismiss it; "don't warn again" holds.
6. **Shop run:** Items tab, send route to Shortest Path (install Shortest Path;
   without it the button should do nothing harmful). Walk within 16 tiles of a
   shop that sells a needed item: it calls out.
7. **Items:** shop outline and tooltip, bank tab switch (items still
   withdrawable), ground item outline and pickup priority.
8. **Grand Exchange (main account):** buy-list button in item search, list
   opens in place, nothing typed into the search box. Hidden on an ironman.
9. **Lamp advisor:** open an experience lamp; blocked skills grey out.
10. **Party (off by default):** with it off, nothing is sent. Turn it on with a
    second client or friend; Group tab fills in. Turn off.
11. **Config:** every setting in RuneLite's config panel and in the View tab
    matches. Change one, restart, it persists.
12. **Overlays:** Next quest, Needed items, Build rules overlays draw, resize
    and hide.
13. **Shutdown:** disable the plugin mid-trip; no stuck overlays or threads.

## Blockers

- **None from a companion plugin.** Quest Helper is no longer used here, and
  Shortest Path is optional over `PluginMessage`, so nothing must ship first.
  Quest Helper start-quest support is deferred to a later update until
  quest-helper#2756 merges.
- **Repo must be public** (BOARD).
- **Token margin:** 198,195 of 200,000, about 1.8k to spare. Any feature
  before the Hub merge risks the automatic review being skipped.
