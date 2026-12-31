# UHC Datapack Creator

Java program that generates the Minecraft datapack and server setup for **The Diorite Experts UltraHardCore (UHC)**: a
survival competition for teams, in which health does not regenerate naturally. It also creates balanced teams and keeps
track of who played together.

The datapack targets **Minecraft 1.21.11** on a [Paper](https://papermc.io/) server.

## What happens during a season

| Time after the start | Event |
|---|---|
| 0 min | Players start with resistance, which lasts 20 minutes |
| 5 min | Chat message that PvP is not allowed until day 2 |
| 20 min | Care Packages with loot drop from the sky, and eternal day begins |
| 30 min | The first Control Point opens. The second one follows once a team has enough points |
| 40 min | Two traitors are assigned: the Traitor Faction |

A team wins by being the last one alive, or by capturing the Control Point. The Traitor Faction wins if only traitors
are left. The final deathmatch starts three minutes after a victory.

Most events can be switched off, see [Configuration](#configuration).

## Requirements

- Windows. The program uses Windows paths and batch files.
- JDK 21, to run both the program and the Paper server.
- IntelliJ IDEA. There is no build script; the project is an IntelliJ module (`UHC-Datapack-Creator.iml`).
- 8 GB of free memory for the server, see `src/start_server.bat`.

## Getting started

1. Clone the repository and open the folder in IntelliJ.
2. Create the folder `Server\plugins`. The program stops with an error if it does not exist.
3. Run `Main` with the project folder as working directory. This creates:
   - `Server\server.properties`
   - `Server\world\datapacks\uhc-datapack-<season>v<version>`, the datapack
   - the plugins in `Server\plugins`
4. Start the server with `src\start_server.bat`. Run it from the `src` folder.
5. Give yourself operator rights with `op <name>` in the server console.

> **Note:** each run of the program empties `Server\plugins` and overwrites `server.properties`. Change plugin settings in
> `plugins` and server settings in `Main.makeServerProperties` instead.

### Menu

Without program arguments, the datapack is generated right away, followed by a menu:

| Input | Action |
|---|---|
| `r` | Read the data files again and regenerate the datapack |
| `t` | Generate teams, see [Creating teams](#creating-teams) |
| `c0`, `c1`, `c2` | Switch to the community DIORITE, URE or KINJIN |
| `exit` | Stop the program |

With program arguments, the datapack and teams are generated without questions. If the first argument is `-y`, the new
teams are also saved in `playerConnections.txt`.

## Running a season

### Before the season

1. Set `uhcNumber` in `Files\DIORITE\uhc_data.txt` to the new season.
2. In `Files\DIORITE\players.txt`, add new players and set the last column to `true` for everyone who participates.
3. Optionally, add fixed teams to `Files\DIORITE\preAssignedTeams.txt`.
4. Run `Main`, and use `t` to create the teams.
5. Start the server and run these commands in the game:
   1. `/function uhc:initialize` once per world, for the scoreboards, teams and starting area.
   2. `/function uhc:developer_mode`, which places the Control Points and gives you the start potions.
   3. `/function uhc:teams` to assign the generated teams. Repeat this after each use of Developer Mode, which empties the
      teams.

### Starting the game

Throw the splash potions on yourself, while in creative mode, to go through the start of the game:

| Potion | Function | Effect |
|---|---|---|
| Developer Mode | `developer_mode` | Resets everything to the state before the game |
| Assign Teams | `random_teams` | Does not work yet; use `/function uhc:teams`, or `random_teams1` to `random_teams8` for random teams of that size |
| Predictions | `predictions` | Drops all players into the void; the last team alive is the predicted winner |
| Into Calls | `into_calls` | Gathers all players at the starting point |
| Spread players | `spread_players` | Spreads the teams across the map |
| Survival Mode | `survival_mode` | Sets the gamerules for the game |
| Start Game | `start_game` | Starts the game and all timers |

### After the season

1. Add the season to `Files\DIORITE\seasonData.txt`.
2. Update the ranks and the last traitor season in `players.txt`.
3. Add the teams to `playerConnections.txt`, if that was not done when creating them.

The formats are described in [Documentation/DATA_FILES.md](Documentation/DATA_FILES.md).

## Creating teams

`TeamGenerator` combines the participants in `players.txt` into teams with a similar total rank, while avoiding players who
often played together. The team size follows from the number of participants:

| Condition, the first match counts | Team size |
|---|---|
| There are pre-assigned teams | 2 |
| At least 16 players and divisible by 4 | 4 |
| Divisible by 3 | 3 |
| Divisible by 2 | 2 |
| Remainder of 1 after dividing by 3 | 3 |
| Otherwise | 2 |

Players that are left over are added to the teams with the lowest rank. In the menu you can choose from six compositions.
The number behind each name is the most times that player has been in a team with one of the teammates. The chosen teams
are written to `teams.mcfunction` in the datapack.

You are then asked whether to update the official player connections. With `y` they are saved in `playerConnections.txt`,
otherwise in `playerConnections_copy.txt`.

## Configuration

Settings that change per season are in the [data files](Documentation/DATA_FILES.md). The others are in the code:

| File | Contents |
|---|---|
| `src/OperationMode.java` | Turns plugins and game events on or off |
| `src/Constant.java` | World limits and shape, and tick rates |
| `src/Main.java` | Timing of the Control Points, traitor settings, loot tables, perks and server properties |
| `src/Update.java` | Moments at which the events start |

| `OperationMode` | Effect |
|---|---|
| `otherVersions` | Install ViaVersion and ViaBackwards, so players can join with other Minecraft versions |
| `debug` | Install spark (profiler) and Chunky (world generation) |
| `bots` | Turn off `online-mode`, so that bots can join. Never use this on a public server |
| `proximity` | Install Simple Voice Chat |
| `carePackages`, `controlPoints`, `traitorFaction`, `eternalDay` | Include the event |
| `teamCreationInGame` | Players form teams during the game. Not finished for the Control Points |
| `respawnBeforeKills` | Players respawn until the first kill after 20 minutes. If off, respawning always stops after 20 minutes. Traitors never respawn |

### Testing with bots

Set `OperationMode.bots` to `true`, regenerate and start the server. Then run `src\connect_bots.bat` from the `src` folder:
a bot joins for each participant in `players.txt`.

## Project structure

| Folder | Contents |
|---|---|
| `src` | Source code. `Main` creates most of the functions |
| `src/commands`, `src/arguments`, `src/nbt`, `src/shared` | Builders for Minecraft commands, their arguments and NBT data |
| `src/FileGeneration` | Writes the datapack, and copies the plugins |
| `src/TeamGeneration` | Creates teams |
| `Files` | Data per community |
| `generated` | Structures, such as the Control Points and the command center |
| `worldgen` | Changed ore generation |
| `tags` | Block tags |
| `plugins` | Server plugins, with their settings |
| `Server` | Paper server. Only the `.jar` and `eula.txt` are tracked by git |
| `MATLAB` | Rank calculation, statistics and an alternative team selector |
| `Documentation` | See below |

`generated`, `worldgen` and `tags` are only copied when a new datapack is created. If you change them, delete the datapack
folder before running the program.

## Known problems

- Saving teams can overwrite the connections of other players. Check the changes in `playerConnections.txt` before you commit
  them. [#131](https://github.com/wbaltus/UHC-Datapack-Creator/issues/131)
- The Assign Teams potion does nothing. [#132](https://github.com/wbaltus/UHC-Datapack-Creator/issues/132)
- Only DIORITE works; switching to URE or KINJIN stops the program. [#133](https://github.com/wbaltus/UHC-Datapack-Creator/issues/133)
- The first run fails without `Server\plugins`, and each run deletes the data in that folder. [#134](https://github.com/wbaltus/UHC-Datapack-Creator/issues/134)
- Using `r` in the menu duplicates the perks. Restart the program instead. [#135](https://github.com/wbaltus/UHC-Datapack-Creator/issues/135)
- Changed structures, ore generation and tags are not copied to an existing datapack. [#136](https://github.com/wbaltus/UHC-Datapack-Creator/issues/136)

See the [issues](https://github.com/wbaltus/UHC-Datapack-Creator/issues) for the complete list.

## Documentation

- [Function list](Documentation/MINECRAFT_FUNCTION_GUIDE.md): what each generated function does, and which functions call it
- [Data files](Documentation/DATA_FILES.md): format of the files in `Files`
- [UHC documentation](MATLAB/Documents/190608UHC_Documentation.pdf) from June 2019
