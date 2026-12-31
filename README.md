# UHC Datapack Creator

Java program that generates the Minecraft datapack and server setup for **The Diorite Experts UltraHardCore (UHC)**: a
survival competition for teams, in which health does not regenerate naturally. It also creates balanced teams and keeps
track of who played together.

The datapack is made for **Minecraft 1.21.11** on a [Paper](https://papermc.io/) server.

| Document | Read it to |
|---|---|
| This page | Install the program and run a season |
| [How the code works](Documentation/CODE_GUIDE.md) | Understand or change the code |
| [Function list](Documentation/MINECRAFT_FUNCTION_GUIDE.md) | Look up what a Minecraft function does and what calls it |
| [Data files](Documentation/DATA_FILES.md) | Fill in players, seasons and settings |

## What happens during a season

| Time after the start | Event |
|---|---|
| 0 min | Players start with resistance, which lasts 20 minutes |
| 5 min | Chat message that PvP is not allowed until day 2 |
| 20 min | Care Packages with loot drop from the sky, and eternal day begins |
| 30 min | The first Control Point opens. The second one follows once a team has enough points |
| 40 min | The traitors are chosen: the Traitor Faction |

A team wins by being the last one alive, or by capturing the Control Point. The Traitor Faction wins if only traitors
are left. The final death match starts three minutes after a victory.

Most events can be switched off, see [Options](#options).

## Requirements

- Windows. The scripts that start the server and the bots are batch files.
- JDK 21, for the program and the Paper server.
- IntelliJ IDEA. There is no build script; the project is an IntelliJ module (`UHC-Datapack-Creator.iml`).
- 8 GB of free memory for the server, see `src\start_server.bat`.

## Getting started

1. Clone the repository and open the folder in IntelliJ.
2. In **Project Structure**, choose JDK 21. If IntelliJ cannot find Jackson, add the `.jar` files in `libs` as a library; the
   library settings are not in git.
3. Run `uhc.Main` with the project folder as working directory. This creates:
   - `Server\server.properties`
   - `Server\world\datapacks\uhc-datapack-<season>v<version>`, the datapack
   - `Server\world\generated`, the structures
   - `Server\plugins`, the plugins
4. Start the server with `src\start_server.bat`. Run it from the `src` folder.
5. Give yourself operator rights with `op <name>` in the server console.

> **Warning:** each run of the program empties `Server\plugins`, including the settings and data that plugins saved there. It
> also overwrites `server.properties`. Change plugin settings in `plugins`, and server settings in `uhc.server.ServerFiles`.

If the server is already running, use `/minecraft:reload` in the game after generating the datapack.

### Menu

The datapack is generated right away, followed by a menu:

| Input | Action |
|---|---|
| `r` | Read the data files again and regenerate the datapack |
| `t` | Generate teams, see [Creating teams](#creating-teams) |
| `c0`, `c1`, `c2` | Switch to the community DIORITE, URE or KINJIN |
| `exit` | Stop the program |

With program arguments, the datapack and teams are generated without questions. If the first argument is `-y`, the teams are
also saved in `playerConnections.txt`.

`autorun.bat` does this with the `.jar` that IntelliJ builds as an artifact. The main class of the artifact has to be
`uhc.Main`.

## Running a season

### Before the season

1. Set `uhcNumber` in `Files\DIORITE\uhc_data.txt` to the new season.
2. In `Files\DIORITE\players.txt`, add new players and set the last column to `true` for everyone who participates.
3. Optionally, add fixed teams to `Files\DIORITE\preAssignedTeams.txt`.
4. Remove the datapacks of older seasons from `Server\world\datapacks`. Minecraft would load them too.
5. Run `uhc.Main`, and use `t` to create the teams.
6. Start the server and run these commands in the game:

   ```
   /function uhc:init/initialize
   /function uhc:startup/developer/developer_mode
   ```

   - `initialize` is only needed once per world. It makes the scoreboards, teams and starting area.
   - `developer_mode` places the Control Points and gives you the start potions.
   - Developer Mode also empties the teams, so assign them again each time you use it.

### Starting the game

Throw the splash potions on yourself, while in creative mode, to go through the start of the game:

| Potion | Function in `uhc:startup` | Effect |
|---|---|---|
| Developer Mode | `developer/developer_mode` | Resets everything to the state before the game |
| Assign Teams | `teams/teams` | Assigns the generated teams. Does nothing if you have not generated teams |
| Predictions | `predictions` | Drops all players into the void; the last team alive is the predicted winner |
| Into Calls | `into_calls` | Gathers all players at the starting point |
| Spread players | `spread_players` | Spreads the teams across the map |
| Survival Mode | `survival_mode` | Sets the game rules for the game |
| Start Game | `start_game` | Starts the game and all timers |

For random teams of 1 to 8 players, use `/function uhc:startup/teams/random_teams_1` to `random_teams_8` instead of the Assign
Teams potion.

### After the season

1. Add the season to `Files\DIORITE\seasonData.txt`.
2. Calculate the new ranks, see [Ranks and statistics](#ranks-and-statistics).
3. Update the ranks and the last traitor season in `players.txt`.
4. Add the teams to `playerConnections.txt`, if that was not done when creating them.

The formats are described in [Data files](Documentation/DATA_FILES.md).

## Creating teams

Use `t` in the menu to divide the participants in `players.txt` into balanced teams of players who have not played together
often. The program uses `TeamSelectorV2`, with the ranks and results in the latest [statistics](#ranks-and-statistics).

1. **Choose the team size.** Press Enter to use the suggestion. Only sizes that are possible are shown: each team has that many
   players or one more, and there are 2 to 13 teams.
2. **Follow the live view.** A window shows the players, with lines between teammates. It changes each time better teams are
   found. The window stays in front until you have answered all questions, and you can keep typing in the menu.
3. **Choose the teams:**
   - `1`, no constraints: only based on the scores of the players.
   - `2`, team up constraint: also avoids players who were in a team together more than twice, if possible.
4. **Choose whether to update the official player connections.** With `y` they are saved in `playerConnections.txt`, otherwise in
   `playerConnections_copy.txt`.

The teams are written to the datapack. If the server is running, use `/minecraft:reload` before you assign them.

```
Team  Yellow: Snodog627 {5}, Bredark {1}, Mr9Madness {5} Team score: 75 (+2)
```

This team has an average score of 75, which is 2 above the average of all players. The number behind a name is the most times
that player has been in a team with one of the teammates.

The score of a player is their rank with a random deviation. This deviation is larger for players who played less in the last four
years, because their rank is less certain. The teams are therefore different each time.

With program arguments, the suggested size and the second option are used, without a window. The suggested size is:

| Condition, the first match counts | Team size |
|---|---|
| There are pre-assigned teams | 2 |
| At least 16 players and divisible by 4 | 4 |
| Divisible by 3 | 3 |
| Divisible by 2 | 2 |
| Remainder of 1 after dividing by 3 | 3 |
| Otherwise | 2 |

If that size is not possible, the smallest possible size is used. Players in a pre-assigned team are not counted.

The live view downloads the heads of the players from [mc-heads.net](https://mc-heads.net/), which receives their usernames.
Without internet, only the names are shown.

## Ranks and statistics

The package `uhc.statistics` contains the Java versions of the MATLAB scripts. Each class in this table is a separate program.
Run it in IntelliJ with the project folder as working directory.

| Class | Result |
|---|---|
| `AddRank` | Adds the results of a season and calculates the new ranks |
| `Rankings` | Text with the rankings for Reddit |
| `RankDisplay` | Graph of the ranks over time |
| `ScoreStatistics` | Box plot of the ranks of each active player |
| `PlayersPerSeason` | Graph of the number of players per season |
| `PlayerConnections` | Diagram of the players that were in a team together |
| `ExportPlayerData`, `ExportSeasonData`, `ExportPlayerConnectivityData` | Text files with the statistics |
| `TeamSelectorV2` | Creates teams of 7 players without the menu. Normally, use [`t` in the menu](#creating-teams) |
| `TeamSelector` | The first version, for teams of 2 or 3 players |

After a season, fill in the results in `AddRank.main`, together with the file of the previous season, and run it. Choose `2`
to save the data as `Data<season>.txt` (`1` saves it as `Data.txt`), and then change `StatData.LATEST` to the new file. The other programs use that file, unless you give another name as program argument, such as
`DataS61`. The menu always uses the file in `StatData.LATEST` to create teams.

Text files are written to `Files\DIORITE\Statistics\Output`, which is not in git. The team selectors write
`random_teams.mcfunction` there. To use those teams, copy the contents to `startup\teams\teams.mcfunction` in the datapack.

## Options

Settings that change per season are in the [data files](Documentation/DATA_FILES.md). The options below are in
`uhc.game.GameOptions`. Run the program again after changing one.

| Option | Effect |
|---|---|
| `OTHER_VERSIONS` | Install ViaVersion and ViaBackwards, so players can join with other Minecraft versions |
| `DEBUG` | Install spark (performance) and Chunky (world generation) |
| `BOTS` | Turn off `online-mode`, so that bots can join. Never use this on a public server |
| `PROXIMITY_CHAT` | Install Simple Voice Chat |
| `CARE_PACKAGES`, `CONTROL_POINTS`, `TRAITOR_FACTION`, `ETERNAL_DAY` | Include the event |
| `TRAITOR_MODE` | How the traitors are chosen: `TWO_TRAITORS`, `THREE_TRAITORS`, or `FIRST_TWO_TEAMS`, which adds a traitor in the first two teams |
| `TEAM_CREATION_IN_GAME` | Players start alone and form teams during the game |
| `RESPAWN_BEFORE_KILLS` | Players respawn until the first kill after 20 minutes. If off, respawning always stops after 20 minutes. Traitors never respawn |

For other changes, such as times, teams or loot, see [Common changes](Documentation/CODE_GUIDE.md#common-changes).

### Testing with bots

1. Set `GameOptions.BOTS` to `true`, run the program and start the server.
2. Run `src\connect_bots.bat` from the `src` folder. A bot joins for each participant in `players.txt`.
3. Set the option back to `false` afterwards, and run the program again.

## Folders

| Folder | Contents |
|---|---|
| `src\main\java\uhc` | Source code, see [How the code works](Documentation/CODE_GUIDE.md) |
| `src\main\resources` | The icon of the datapack (`pack.png`) |
| `src` | Scripts to start the server and the bots |
| `Files` | Data per community |
| `generated` | Structures, such as the Control Points |
| `worldgen` | Changed ore generation |
| `tags` | Block tags |
| `plugins` | Server plugins, with their settings |
| `libs` | Jackson, the library that is used for JSON |
| `Server` | Paper server. Only the `.jar` files and `eula.txt` are in git |
| `MATLAB` | The original scripts of the statistics, which are now in Java |
| `Documentation` | The guides |

Changes in `generated`, `worldgen` and `tags` are copied each time you run the program.

## Known problems

- Only DIORITE works. URE and KINJIN show an error, because their data files are not complete.
  [#133](https://github.com/wbaltus/UHC-Datapack-Creator/issues/133)
- Each run deletes the data that plugins saved in `Server\plugins`.
  [#134](https://github.com/wbaltus/UHC-Datapack-Creator/issues/134)

See the [issues](https://github.com/wbaltus/UHC-Datapack-Creator/issues) for the complete list.

Older documentation: [UHC documentation](MATLAB/Documents/190608UHC_Documentation.pdf) from June 2019.
