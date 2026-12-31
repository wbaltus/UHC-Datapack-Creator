# How the code works

This guide explains how the program turns the data files into a datapack, and how to change it. To use the program, start
with the [README](../README.md).

- [The idea](#the-idea)
- [What happens when you run the program](#what-happens-when-you-run-the-program)
- [Packages](#packages)
- [How a function is made](#how-a-function-is-made)
- [Writing commands](#writing-commands)
- [Tutorial: add a function](#tutorial-add-a-function)
- [How the game runs](#how-the-game-runs)
- [Creating teams](#creating-teams)
- [Common changes](#common-changes)
- [Checking a change](#checking-a-change)
- [Closing Issues](#closing-issues)
- [Common errors](#common-errors)

## The idea

A Minecraft datapack is a folder with text files. The most important ones are functions: `.mcfunction` files with one
command per line. This program writes those files.

Java code only runs **while the datapack is generated**. During the game, Minecraft runs the commands. This matters when you
write code:

| | Java | Datapack |
|---|---|---|
| Runs | Once, on your computer | During the game, on the server |
| Knows | The data files, options, teams and locations | Players, scores, tags and the world |
| `if` | Decides whether a command is written | Is a command: `execute if ...` |
| Repeat | A `for` loop writes more commands | A function that schedules itself again |
| Remember | Variables | Scores and tags on entities |

For example, `if (GameOptions.CONTROL_POINTS)` leaves commands out of the datapack. Whether a team has enough points can only
be checked with an `execute` command, because Java does not know the scores.

## What happens when you run the program

```mermaid
flowchart TD
    Main --> Application
    Application --> Load["1. Load data<br>GameSession, registries"]
    Load --> Server["2. Prepare server<br>ServerFiles, PluginInstaller"]
    Server --> Build["3. Build datapack in memory<br>DatapackFactory, FunctionModules"]
    Build --> Write["4. Write files<br>Generator"]
    Write --> Menu["5. Menu or automatic teams"]
```

`Main` sets the format of the console messages and starts `Application`. `Application.generate` does the first four steps:

1. **Load the data.** `CommunityFiles` reads the text files of the community and checks the number of values. The results go to:
   - `PlayerRegistry`: the players
   - `WorldData`: the size of the world, based on the number of participants
   - `ControlPointRegistry`: the Control Points, in a random order. The first two are used in the game
   - `GameSession`: everything else, such as the season number, quotes and traitor settings
2. **Prepare the server.** `ServerFiles` writes `server.properties` and copies the structures from `generated` to the world.
   `PluginInstaller` copies the active plugins, and removes plugins that are turned off and old versions. It keeps the data that
   plugins saved, and plugins that are not in `server.Plugin`.
3. **Build the datapack.** `DatapackFactory` asks `FunctionModules` for all active functions, and adds the recipe, the loot
   table, the `tags` folder and the `worldgen` folder. Nothing is written yet.
4. **Write the files.** `Generator` writes only the files that changed, and deletes files that no longer belong in the datapack.
   The generated teams (`startup/teams/teams.mcfunction`) are kept, because they are made in a separate step.
   It also copies the icon, `pack.png`, from `src/main/resources`.
5. **Menu or teams.** Without arguments the menu opens. With arguments teams are generated without questions.

The data has to be loaded before the functions are built. `GameSession.current()` and the registries give an error if that
has not happened.

## Packages

All code is in `src/main/java/uhc`.

**The program**

| Package | Contents |
|---|---|
| `core` | The steps of the program, the datapack in memory and the `Generator` |
| `menu` | The menu in the console |
| `data.files` | Reads and writes the files in `Files` |
| `server` | Server settings, structures and plugins |
| `team` | Connects the team selector to the menu and the datapack |
| `statistics` | The team selector, ranks and statistics. Most classes are separate programs, see the [README](../README.md#ranks-and-statistics) |
| `logging`, `util` | Console messages and JSON |

**The UHC**

| Package | Contents |
|---|---|
| `functions` | All Minecraft functions, with a package per subject |
| `functions.support` | Short methods for things that many functions need |
| `game` | Options, rules, teams, players, Control Points and other data of the UHC |
| `score` | Scoreboard objectives |

**Minecraft**

| Package | Contents |
|---|---|
| `command.commands` | One class per Minecraft command |
| `arguments` | Values in commands, such as positions, selectors, blocks and items |
| `data.nbt` | NBT data and item components |
| `resource` | Names that exist in Minecraft, such as `ItemId`, `EffectId` and `SoundId` |
| `text` | Text with colors and styles |
| `components` | Types of files in a datapack: functions, tags, loot tables and recipes |

The Minecraft packages contain nothing about how the UHC is played. If you change the game, you mostly work in `functions` and
`game`.

## How a function is made

Every function has its own class. This is what `VictoryMessageFunction` looks like:

```java
public class VictoryMessageFunction extends GeneratedFunction {

    private final TeamData team;

    public VictoryMessageFunction(TeamData team) {
        super(FunctionPath.indexed(FunctionPath.VICTORY_MESSAGE, team.getId()), "...");
        this.team = team;
    }

    @Override
    protected void build(Function function) {
        // ...
        function.addLine(title(team.upper() + " team victory"));
        function.addLine(call(FunctionPath.VICTORY));
    }
}
```

Three parts work together:

- **`FunctionPath`** contains the name and folder of each function. `START_GAME("startup")` becomes `uhc:startup/start_game`.
- **The class** adds the commands in `build`. `GeneratedFunction` adds the comment at the top of the file, which tells you
  the class that made it.
- **`FunctionModules`** lists all functions. A class that is not in this list is not in the datapack. The functions of
  optional parts are only added if the option is on.

Functions that exist more than once, like the messages for each team, use `FunctionPath.indexed(path, number)`. The number is
added to the name: `victory_message_0`, `victory_message_1`, and so on. `FunctionModules` creates one object for each.

## Writing commands

Commands are Java objects instead of text. A wrong item name or a missing argument then gives an error in Java, instead of a
function that does not load in Minecraft.

| In Minecraft | In Java |
|---|---|
| `function uhc:display/victory/victory` | `call(FunctionPath.VICTORY)` |
| `schedule function uhc:game_end/death_match 180s` | `callAfterSeconds(FunctionPath.DEATH_MATCH, 180)` |
| `@a[gamemode=!spectator]` | `everyone(args().gamemode(GameModeId.SPECTATOR, true))` |
| `@a[team=Team0]`, `@a[team=!Team0]` | `everyone(args().team(team))`, `everyone(args().team(team, true))` |
| `@a[team=]`, `@a[team=!]` | `everyone(args().withoutTeam())`, `everyone(args().withTeam())` |
| `tag @a remove Traitor` | `TagCommand.remove(everyone(), EntityTag.TRAITOR)` |
| `execute if entity ... run ...` | `ExecuteCommand.create().ifEntity(...).run(...)` |

In a selector, `true` as the second value means **not**.

Use `ScoreHolder` for a name on the scoreboard that is not a player, such as `CurrentTime`. `Entity.ofName` is for player names, and
gives an error for a selector like `@a`.

The classes in `functions.support` keep functions short. Import their methods with `import static`:

| Class | Use it for |
|---|---|
| `Entities` | Selecting players and entities: `everyone`, `player`, `randomPlayer`, `entity`, `self`, `team` |
| `Messages` | Chat messages and titles: `announce`, `broadcast`, `title`, `subtitle` |
| `Items` | Items that players get more than once, such as the team bundle and horn |
| `ControlPoints` | Commands that several Control Point functions share |

If a command does not exist yet, make a class in `command.commands` that implements `MinecraftCommand`. Its `generate` method
returns the command as text.

## Tutorial: add a function

This example adds `uhc:fun/heal_players`, which heals all living players and announces it.

**1. Add the name to `FunctionPath`.** It needs two lines: a constant next to the others, and the folder in `Internal`.

```java
FunctionPath HEAL_PLAYERS = Internal.HEAL_PLAYERS;
```

```java
BATTLE_ROYALE("fun"), EQUIP_GEAR("fun"), GOD_MODE("fun"), HEAL_PLAYERS("fun"),
```

**2. Make the class** in `uhc.functions.fun`.

```java
package uhc.functions.fun;

import uhc.command.commands.EffectCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.effect.EffectId;
import uhc.resource.gameplay.GameModeId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Messages.announce;

/**
 * Heals all living players.
 */
public class HealPlayersFunction extends GeneratedFunction {

    public HealPlayersFunction() {
        super(FunctionPath.HEAL_PLAYERS, "Fun: Heal Players");
    }

    @Override
    protected void build(Function function) {
        function.addLine(EffectCommand.give(everyone(args().gamemode(GameModeId.SPECTATOR, true)), EffectId.REGENERATION, 1, 255));
        function.addLine(announce("All players have been healed!"));
    }
}
```

**3. Add it to `FunctionModules`**, below the other functions of the same subject.

```java
modules.add(new HealPlayersFunction());
```

**4. Run `Main`** and use `/minecraft:reload` in the game. The result is in `data\uhc\function\fun\heal_players.mcfunction`:

```mcfunction
# ================================================
# FUN: HEAL PLAYERS
# This file is AUTO-GENERATED. Do not edit.
# Change it in uhc.functions.fun.HealPlayersFunction
# ================================================
effect give @a[gamemode=!spectator] minecraft:regeneration 1 255
tellraw @a {"text":" | ", ...}
```

**5. Run it** with `/function uhc:fun/heal_players`. To run it automatically, call it from another function with
`call(FunctionPath.HEAL_PLAYERS)`.

Also add it to the [function list](MINECRAFT_FUNCTION_GUIDE.md).

## How the game runs

### Timers

Minecraft has no loops, so a timer is a function that schedules itself again. `GameStarterFunction` starts the main timers.
The others start when their part of the game begins.

| Timer | Repeats | Used for |
|---|---|---|
| `timer_main_1` | Every tick | Time of the game, starting events, health, horses, teammate tracker |
| `timer_main_5` | Every 5 ticks | Banned items |
| `timer_main_20` | Every second | Deaths, Iron Man, mining, sidebar, wolves |
| `timer_control_point_20` | Every second | Control Points |
| `timer_traitor_5` | Every 5 ticks | Checking who is left |
| `timer_traitor_20` | Every second | Showing the traitors to each other |
| `timer_developer_20` | Every second | Potions during the preparation |

A second has 20 ticks. Use the slowest timer that works, because everything in `timer_main_1` runs 20 times per second.

### Scores and tags

The datapack remembers things on an invisible marker entity at the bottom of the world: the **admin** (`Constants.admin`).

- **Scores** are numbers. `GameTime` counts the ticks since the start. All objectives are in `ScoreboardObjectives`.
- **Tags** are marks. The names are in `EntityTag`.

`TickTimerFunction` starts each event with both: once `GameTime` is high enough, and as long as the admin does not have the
tag of the event.

```mcfunction
execute if entity @e[scores={GameTime=36000..}] unless entity @e[tag=ControlPointEnabled1] run function uhc:control_point/initialize_control_point
```

The event adds the tag itself, so it only starts once. `DeveloperModeFunction` resets the tags and scores. When you add an
event with a tag or score, **reset it there too**. Otherwise it will not work in the next game.

### Preparation

`uhc:init/initialize` makes the things that a world needs once: game rules, objectives, teams, bossbars and the spawn.

`developer_mode` gives the admin splash potions. `DeveloperPotionControlFunction` checks every second whether a player in
creative mode has the effect of such a potion, and runs the function that belongs to it. `ControlPotion` lists the potions.

### Death and respawning

`timer_main_20` calls `handle_player_death` when somebody has died. That function drops the head of the player and decides
whether they may respawn. Players respawn until the first kill after 20 minutes. After that, `disable_respawn` marks the
admin with `RespawnDisabled`. Traitors never respawn.

### Control Points

- `control_point_i` counts the players of each team within the area. If there is more than one team, nobody scores.
- The first point gives 2 points per second and the second gives 3. A team needs 2400 points to win.
- The second Control Point opens when a team has 720 points.
- `control_point_perks_check` gives a team its next perk when it has enough points.

The numbers are in `ControlPointConfig`, and the perks in `Perk`.

### Victory

The score `Victory` of the admin is `1` during the game and `2` after a victory, so that there can only be one winner.

```mermaid
flowchart LR
    A["Last team alive<br>teams_alive_check"] --> M[victory_message_i]
    B["Control Point captured<br>teams_highscore_alive_check"] --> M
    B --> T[victory_message_traitor]
    C["Only traitors left<br>traitor_check"] --> T
    M --> V[victory]
    T --> V
    V -->|"3 minutes, if 2 or more players live"| D[death_match]
```

## Creating teams

`TeamGenerator` connects the menu, the team selector and the datapack:

1. It reads the participants, the pre-assigned teams and the statistics, and asks for the team size.
2. `TeamSelectorV2` divides the players.
3. `TeamsFunction` writes the teams to the datapack, and `CommunityFiles` saves who played together.

`TeamSelectorV2.select` works like this:

1. **Scores.** Each player gets the rank from the statistics, plus a random deviation that is smaller for experienced players. For
   players who are not in the statistics, the rank in `players.txt` is used.
2. **First composition** (no constraints). Each team gets the best and the worst player who are left, and then the players who
   bring its average closest to the average of everyone.
3. **Second composition** (team up constraint). `GeneticAlgorithm` starts with the first composition and keeps changing and
   combining the best ones. The limits are in `TeamFunctions.Settings`: the difference in score, and how often teammates may have
   played together. If the scores do not fit, the limits become wider and the algorithm runs again.
4. **Pre-assigned teams** are not changed. They get the last colors.

The selector reports each better composition to a `TeamProgress`. `LiveTeamView` uses this to draw the window. Automatic runs use
`TeamProgress.NONE`, which does nothing.

## Common changes

| I want to change... | Where |
|---|---|
| Which parts of the UHC are used | `game.GameOptions` |
| When events start | `game.GameRules` |
| How traitors are chosen | `GameOptions.TRAITOR_MODE` and `functions.traitor.TraitorHandoutFunction` |
| Teams and colors | `game.team.TeamRegistry` |
| Points and size of Control Points | `game.control_points.ControlPointConfig` |
| Perks | `game.control_points.Perk` |
| The structure for each biome | `game.control_points.ControlPointStructure` |
| Loot of Care Packages | `functions.care_packages.SupplyDrop` |
| The number of Care Packages | `game.care_packages.CarePackageConfig` |
| The size of the world | `game.world.WorldData` |
| Banned items | `functions.util.RemoveBannedItemsFunction` |
| Start potions | `functions.startup.ControlPotion` |
| Objectives in the sidebar | `score.ScoreboardObjectives` |
| Limits of the team selector | `statistics.TeamFunctions.Settings` |
| Icon of the datapack | `src/main/resources/pack.png`, a square image |
| World seed and server settings | `server.ServerFiles` |
| Plugins | `server.Plugin` |
| Season, players and quotes | The [data files](DATA_FILES.md) |

### Updating to a new Minecraft version

1. Change `MINECRAFT_VERSION` and the pack format in `core.DatapackConfig`.
2. Put the new Paper `.jar` in `Server`, and change its name in `src\start_server.bat`.
3. Replace the plugins in `plugins`, and change their names in `server.Plugin`.
4. Generate the datapack, start the server and look for functions that do not load. Minecraft sometimes changes commands or
   units: in 1.21.11, the time of `worldborder` changed from seconds to ticks.

## Checking a change

There are no automatic tests, so check a change like this:

1. **Compare the files.** Copy the datapack folder before your change, generate it again, and compare the two folders. Run the
   program with the VM option `-Duhc.seed=1` both times. Without it, the Control Points are different in each run.
2. **Load it.** Use `/minecraft:reload` and look at the server console. A function with an error is mentioned there, and does not exist
   in the game.
3. **Try it.** Run the function with `/function`. For parts that need players, you can
   [use bots](../README.md#testing-with-bots).

## Closing Issues

Write `Closes #142` in a commit message, or in the title or description of a PR, to close that Issue when the change reaches
`Acceptance` or `master`. `Fixes` and `Resolves` work as well. Repeat the keyword for each Issue: `Closes #142, closes #132`.

GitHub only does this for `master`. For `Acceptance`, it is done by the workflow in
[close-issues.yml](../.github/workflows/close-issues.yml). The results are in the
[Actions tab](https://github.com/wbaltus/UHC-Datapack-Creator/actions).

## Common errors

| Message | Cause |
|---|---|
| `Data Error: ... has 3 values, but 5 are needed.` | A line in a data file is not complete. The message shows the line and the file |
| `Data Error: The file ... does not exist.` | The community misses a data file, or the program was not started in the project folder |
| `Session Error: No data has been loaded yet.` | `GameSession.current()` was used before the data was loaded |
| `Team Error: ...` | The players cannot be divided, or `preAssignedTeams.txt` or `uhcNumber` is not correct. The message explains which |
| `Generator Error: Two parts of the datapack use the file ...` | A function was added to `FunctionModules` twice, or two classes use the same path |
| `Function Error: Failed to build ...` | A command in `build` got a wrong value. The rest of the message explains which one |
| `This plugin is listed in Plugin.java, but the file does not exist.` | The name in `server.Plugin` is different from the file in `plugins` |
| `Plugin ... is in use and has not been replaced.` (or `removed`) | The server is running. Stop it first if you changed the plugins |
