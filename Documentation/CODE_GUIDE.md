# How the code works

This guide explains how the plugin works, and how to change it. To use it, start with the [README](../README.md).

- [The idea](#the-idea)
- [A tick](#a-tick)
- [What is saved](#what-is-saved)
- [Features](#features)
- [Common changes](#common-changes)
- [Tutorial: add a command](#tutorial-add-a-command)
- [Checking a change](#checking-a-change)
- [Closing Issues](#closing-issues)
- [Differences from the datapack](#differences-from-the-datapack)
- [From function to class](#from-function-to-class)

## The idea

The code has three modules:

| Module | Contents | Knows Minecraft |
|---|---|---|
| `uhc-core` | The rules: who scores, who respawns, who wins, who becomes a traitor. Also reads the data files | No |
| `uhc-plugin` | Listens to Minecraft, asks the rules what should happen, and shows it | Yes |
| `uhc-tools` | Teams, ranks and statistics. Runs on your own computer | No |

The rules are separate because they are the part where mistakes matter most, and because they can then be tested in a second,
without a server. For example, `ControlPoints.tick` gets the teams that stand on each Control Point, and returns what happened: a
team attacked, a perk was reached, the point was captured. `ControlPointFeature` finds out who stands there, and shows the messages,
colors and sounds.

If you change *what* happens, look in `uhc-core`. If you change *how it looks*, look in `uhc-plugin`.

## A tick

Minecraft calls `Game.tick` 20 times per second. It does nothing until the match has started, or if nobody is online.

| When | What |
|---|---|
| Every tick | Moves the clock (`Match`), brings back dead players, horses on water, teammate tracker |
| Every 5 ticks | Banned items |
| Every second | Iron man, Control Points, last team alive, traitors, sidebar |
| At a fixed time | `Match.tick` returns a `MatchEvent`, such as `CARE_PACKAGES`. `Game.handle` starts it |

Everything else happens when Minecraft tells us about it. `GameListener` receives those events, such as a death or a tamed wolf.

The phases are in `Match.Phase`: `LOBBY`, `PREDICTIONS`, `READY`, `RUNNING`, `VICTORY` and `DEATH_MATCH`.

## What is saved

- `GameState` contains everything that Minecraft does not know: the clock, points, traitors, perks and who comes back. It is saved in
  `plugins/UHC/match.json` every 10 seconds, and after each important change.
- Teams, kills, hearts and the other scores are normal Minecraft scoreboards (`Scores`), so they are saved with the world.
- After a crash, the world can be older than `match.json`. The teams and the living players are therefore also in `GameState`.

If you add something to a match, put it in `GameState`. A feature should not have its own fields for it, because those are lost when
the server restarts. The classes in `GameState` can only have simple fields, such as numbers, lists and records.

## Features

Each class in `uhc.plugin.feature` has one subject:

| Class | Subject |
|---|---|
| `Startup` | Everything from `/uhc setup` to `/uhc start`, and the messages about PvP and eternal day |
| `Deaths` | Dying, retiring and coming back |
| `PlayerHeads` | The head of a dead player on a fence |
| `ControlPointFeature` | Buildings, scores, boss bars, waypoints and perks |
| `CarePackages` | Chests with loot |
| `Traitors` | Choosing and showing the traitors |
| `Ending` | Iron man, victory and death match |
| `TeammateTracker` | The bundle that points to teammates |
| `Animals` | Wolves and horses |
| `BannedItems` | Replaces items that are not allowed |
| `Fun` | Commands that are not part of a season |

The other classes in `uhc.plugin`: `UhcPlugin` starts everything, `UhcCommand` is `/uhc`, `StartPotion` has the start potions,
`TeamStyle` the colors of the teams, `Messages` the texts in the same style, `MatchLog` writes the server log for the tools,
`Belongings` what a player had when they left, and
`UhcBootstrap` loads the bundled datapack.

### From the server log to the results

| Step | Class |
|---|---|
| Write a line for each event | `MatchLog` in the plugin, with the format of `LogEvent` in `uhc-core` |
| Make a report from the log: `read-log` | `MatchLogReader` |
| Calculate kills, positions and winners | `SeasonReport` |
| Seasons that count differently | `SeasonRules` |
| Players who changed their name | `PreviousNames` |
| Calculate everything again after a correction | `StatsUpdate` |
| Change the files: `add-season` | `SeasonUpdate`, with `RankDetermine` for the ranks, `StatsPost`, `RedditText` and `RedditFiles` for Reddit, and `StatsPages` for GitHub |

If you change an event in `MatchLog`, also change `MatchLogReader` and the
[list of events](DATA_FILES.md#lines-in-the-server-log). Do not write the traitors to the log before the match is decided, because the
person at the console can be a player.

## Common changes

| I want to change... | Where |
|---|---|
| When events start, points for perks, how traitors are chosen | `config.yml`. The normal values are in `GameConfig.standard` |
| Points per second on a Control Point | `GameConfig.standard` |
| The size of the world and the number of Care Packages | `WorldSize` |
| How traitors are chosen | `TraitorSelector` |
| Teams | `Team` for the names, `TeamStyle` for the colors |
| What a perk does | `ControlPointFeature.givePerk` |
| The structure for each biome | `Building` |
| Loot of Care Packages | `uhc-plugin/src/main/resources/datapack/data/uhc/loot_table/supply_drop.json` |
| Ores | `datapack/data/minecraft/worldgen` in the same folder. Only new worlds change |
| Banned items | `BannedItems` |
| Start potions | `StartPotion` |
| Scores in the sidebar | `Scores` |
| Limits of the team generator | `TeamFunctions.Settings` |
| World seed and server settings | `uhc-plugin/server/server.properties` |
| Other plugins on the test server | `uhc-plugin/build.gradle.kts` |
| Season, players and quotes | The [data files](DATA_FILES.md) |
| Names of causes of death on Reddit | `MatchLogReader` |

### Updating to a new Minecraft version

Only use a version with a stable build on [papermc.io](https://papermc.io/downloads/paper).

1. Change `minecraftVersion`, `paperBuild` and the versions of the plugins and MockBukkit in `uhc-plugin/build.gradle.kts`, and
   `api-version` in `paper-plugin.yml`. If Minecraft needs a newer Java, change it in `build.gradle.kts`.
2. Change the pack format in `resources/datapack/pack.mcmeta`. It is in `version.json` in the server `.jar`.
3. Compare the files in `resources/datapack/data` with those of the new version. **Minecraft gives no error for old folder and field
   names, but ignores them.** In 26.3, for example, `worldgen/configured_feature` became `worldgen/feature`, and `functions` in a loot
   table became `modifier`. Without that change, there would be about 20 times more diamonds, and Care Packages without enchantments.
4. Add new blocks that stop the light of a beacon to `block_beacon_light.json`.
5. Use `./gradlew build` and fix what no longer compiles.
6. Use `./gradlew runServer` with a new world, and look for errors in the console. Check the loot with
   `loot spawn ~ ~ ~ loot uhc:supply_drop`.

The Control Points belong to the seed. If the world changes, they need new coordinates.

## Tutorial: add a command

This adds `/uhc fun heal`, which heals everybody.

1. Add a function to `Fun`:

   ```java
   public void heal() {
       for (Player player : Bukkit.getOnlinePlayers()) {
           player.setHealth(20);
       }
   }
   ```

2. In `UhcCommand`, add `"heal"` to the list `FUN`, and a line to the function `fun`:

   ```java
   case "heal" -> fun.heal();
   ```

3. Use `./gradlew runServer`, and try `/uhc fun heal`.

## Checking a change

1. **Run the tests** with `./gradlew build`. `uhc-core` tests the rules. `GameTest` in `uhc-plugin` plays short matches on a simulated
   server, and `ToolsTest` calculates the ranks of S62 again. `SeasonTest` calculates S51 and
   S62 again, writes S62 in the Reddit posts, and checks that the posts are not too long for Reddit.
2. **Try it** with `./gradlew runServer`. You can shorten the times in `config.yml` and
   [use bots](../README.md#testing-with-bots). The simulated server cannot check structures, loot or Minecraft commands.

When you change a rule, change or add a test as well.

## Closing Issues

Write `Closes #142` in a commit message, or in the title or description of a PR, to close that Issue when the change reaches
`Acceptance`, `epic/rewrite` or `master`. `Fixes` and `Resolves` work as well. Repeat the keyword for each Issue: `Closes #142, closes #132`.

GitHub only does this for `master`. For the other two, it is done by the workflow in
[close-issues.yml](../.github/workflows/close-issues.yml). The results are in the
[Actions tab](https://github.com/wbaltus/UHC-Datapack-Creator/actions).

## Differences from the datapack

The rules are the same, except for these points:

| Subject | Datapack | Plugin |
|---|---|---|
| Several deaths in the same second | One check, which partly handled only the nearest player | Each player separately |
| Last team alive | Only checked after the traitors were chosen | Counts during the whole match |
| Nobody is alive | All teams won | Nobody wins |
| Lost connection | Counted as dead for the victory | Counts as alive for 5 minutes |
| Nobody is online | The clock continued | The clock waits |
| Head of a player | Dropped where the player was after the death, and only useful if they did not come back | Stands on a nether brick fence at the place of death, if the player does not come back. It looks in the same direction as the player did |
| Perks of somebody who joins late | The whole team got them again, with messages | Only that player gets them |
| Care Packages | Fell from the sky | Are placed on the ground. Never on water, lava or fire |
| Game rules | Mostly only in the overworld | In all worlds |
| Banned items | Only the nearest player was checked | Everybody is checked |

## From function to class

The functions of the [old datapack](../README.md#the-old-datapack-generator), and where they are now:

| Function | Class |
|---|---|
| `announce_iron_man`, `check_iron_man` | `Ending.checkIronMan`, `IronManRules` |
| `battle_royale`, `equip_gear`, `god_mode` | `Fun` |
| `clear_enderchest`, `survival_mode` | `Startup.enableSurvival` |
| `clear_schedule` | `Game.reset` |
| `control_point_captured` | `ControlPointFeature.handle`, `VictoryRules.captured` |
| `control_point_i`, `control_point_score_i`, `control_point_team_score`, `control_point_update_records_i`, `control_point_perks_check` | `ControlPoints` |
| `control_point_messages_i`, `control_point_visuals_i`, `protect_beacon_i`, `second_control_point`, `timer_control_point_20` | `ControlPointFeature` |
| `initialize_control_point` | `ControlPointFeature.open` |
| `spawn_control_points` | `ControlPointFeature.build` |
| `perk_i` | `ControlPointFeature.givePerk` |
| `death_match`, `initiate_deathmatch`, `timer_minute_i` | `Ending`, `Match` |
| `debug_give`, `debug_remove` | Removed, because nothing used the tag. Use `/uhc status` |
| `developer_mode` | `Startup.setup` |
| `developer_potion_control`, `start_potions`, `timer_developer_20` | `StartPotion`, `GameListener.onThrow` |
| `disable_respawn`, `handle_player_death`, `respawn_player`, `update_min_health` | `Deaths`, `RespawnRules` |
| `drop_player_heads` | `PlayerHeads` |
| `display_quotes` | `Game.showQuote` |
| `display_rank`, `update_sidebar` | `Scores` |
| `update_mine_count` | `GameListener.onBreak` |
| `drop_carepackages` | `CarePackages` |
| `game_starter`, `start_game` | `Startup.startMatch` |
| `initialize`, `load` | `Startup.prepareWorld`, `UhcPlugin` |
| `into_calls` | `Startup.gather` |
| `horse_frost_walker`, `wolf_updates` | `Animals` |
| `locate_teammate` | `TeammateTracker` |
| `messages_eternal_day`, `messages_pvp`, `messages_schedule_single` | `Startup`, `Match` |
| `predictions`, `predictions_loop` | `Startup.startPredictions`, `Startup.predictLoser` |
| `random_teams_i`, `teams` | `Startup.assignRandomTeams`, `Startup.assignTeams` |
| `remove_banned_items` | `BannedItems` |
| `spread_players` | `Startup.spread` |
| `teams_alive_check`, `teams_highscore_alive_check`, `traitor_check` | `VictoryRules` |
| `timer_main_1`, `timer_main_5`, `timer_main_20` | `Game.tick` |
| `timer_traitor_5`, `timer_traitor_20`, `traitor_actionbar`, `traitor_handout` | `Traitors`, `TraitorSelector` |
| `victory`, `victory_message_i`, `victory_message_traitor` | `Ending.win` |
| `join_team`, `update_player_distance`, `victory_message_solo` | Not ported: forming teams during the game |
