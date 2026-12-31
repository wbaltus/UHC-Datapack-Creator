# The Diorite Experts UHC

A [Paper](https://papermc.io/) plugin that runs **The Diorite Experts UltraHardCore (UHC)**: a survival competition for teams, in
which health does not regenerate naturally. It comes with tools that create balanced teams and calculate the ranks.

The plugin is made for **Minecraft 1.21.11**.

| Document | Read it to |
|---|---|
| This page | Start the server and run a season |
| [How the code works](Documentation/CODE_GUIDE.md) | Understand or change the code |
| [Data files](Documentation/DATA_FILES.md) | Fill in players, seasons and settings |

## What happens during a season

| Time after the start | Event |
|---|---|
| 0 min | Players start with resistance, which lasts 20 minutes |
| 5 min | Chat message that PvP is not allowed until day 2 |
| 20 min | Care Packages with loot appear, and eternal day begins |
| 30 min | The first Control Point opens. The second one follows once a team has enough points |
| 40 min | The traitors are chosen: the Traitor Faction |

A team wins by being the last one alive, or by capturing the Control Point. The Traitor Faction wins if only traitors are left. The
final death match starts three minutes after a victory.

Players who die come back, until the first kill after 20 minutes. Traitors never come back.

## Requirements

- JDK 21 or newer. Gradle downloads JDK 21 itself if you have another version.
- 8 GB of free memory for the server.

Everything works on Windows, macOS and Linux. On Windows, use `gradlew` instead of `./gradlew`. You can open the folder in IntelliJ
IDEA as a Gradle project.

## Getting started

| Command | Result |
|---|---|
| `./gradlew runServer` | Starts a Paper server in `run`, with the plugin and all other plugins. The first time, everything is downloaded |
| `./gradlew build` | Runs all tests, and makes the plugin in `uhc-plugin/build/libs` |
| `./gradlew -q :uhc-tools:run --args="teams"` | Creates teams. See [Creating teams](#creating-teams) |

`runServer` starts the server with the Minecraft EULA accepted. It uses the data in `Files/DIORITE`, and the settings in
`uhc-plugin/server`. Those settings are copied to `run` once, so you can change them there. Give yourself operator rights with
`op <name>` in the server console.

### On another server

1. Put the `.jar` from `uhc-plugin/build/libs` in `plugins`, and start the server once.
2. Copy the files in `Files/DIORITE` to `plugins/UHC/community`, or change `community-folder` in `plugins/UHC/config.yml`.
3. Use `level-seed=-526304471`. The Control Points in `controlPoints.txt` belong to that world.
4. Start the server with a new world. Ores only change in parts of the world that are generated with the plugin.

## Running a season

### Before the season

1. Set `uhcNumber` in `Files/DIORITE/uhc_data.txt` to the new season.
2. In `Files/DIORITE/players.txt`, add new players and set the last column to `true` for everyone who participates.
3. Optionally, add fixed teams to `Files/DIORITE/preAssignedTeams.txt`.
4. [Create the teams](#creating-teams).
5. Start the server, and use `/uhc setup`. It resets everything, builds the Control Points and gives you the start potions.

### Starting the game

Go through these steps with a command, or by throwing the start potions while you are an operator in creative mode:

| Potion | Command | Effect |
|---|---|---|
| Developer Mode | `/uhc setup` | Resets everything to the state before the game, also the teams |
| Assign Teams | `/uhc teams` | Assigns the generated teams |
| Predictions | `/uhc predictions` | Drops all players into the void; the last team alive is the predicted winner |
| Into Calls | `/uhc calls` | Gathers all players at the starting point |
| Spread players | `/uhc spread` | Spreads the teams across the map |
| Survival Mode | `/uhc survival` | Sets the game rules for the game |
| Start Game | `/uhc start` | Starts the game |

Everybody who does not play has to be a spectator (`/gamemode spectator`) when the game has started. Otherwise they count as alive.

### Other commands

| Command | Effect |
|---|---|
| `/uhc status` | Shows the time, the teams, their points and how many players are alive |
| `/uhc random <size>` | Makes random teams of 1 to 8 players |
| `/uhc reload` | Reads the data files again |
| `/uhc stop` | Stops the match. This cannot be undone |
| `/uhc fun battle_royale`, `god_mode` or `equip_gear` | Not used during a season |

All commands need the permission `uhc.admin`, which operators have.

### If something goes wrong

- **The server stops.** Start it again. The match continues as soon as somebody joins. After a crash, the clock and the points are at
  most 10 seconds older, and the inventories and positions of players at most a minute. Buildings and mined blocks can be some
  minutes older, because Minecraft saves those less often.
- **Somebody loses the connection.** They count as alive for 5 minutes, and can continue when they join again.

### After the season

1. [Calculate the new ranks](#ranks-and-statistics), and copy them to `players.txt`.
2. Update the last traitor season in `players.txt`.
3. Add the season to `Files/DIORITE/seasonData.txt`.
4. Add the teams to `playerConnections.txt`, if that was not done when creating them.

## Creating teams

```
./gradlew -q :uhc-tools:run --args="teams"
```

This divides the participants in `players.txt` into balanced teams of players who have not played together often. It uses the ranks
and results in the latest [statistics](#ranks-and-statistics).

1. **Choose the team size.** Press Enter to use the suggestion. Each team has that many players or one more, and there are 2 to 13
   teams.
2. **Follow the live view.** A window shows the players, with lines between teammates. It changes each time better teams are found.
3. **Choose the teams:**
   - `1`, no constraints: only based on the scores of the players.
   - `2`, team up constraint: also avoids players who were in a team together more than twice, if possible.
4. **Choose whether to update the official player connections.** With `y` they are saved in `playerConnections.txt`, otherwise in
   `playerConnections_copy.txt`.

The teams are saved in `teams.txt`, which `/uhc teams` reads. You can change that file by hand: it has one team per line, with the
names of the players.

```
Team  Yellow: Snodog627 {5}, Bredark {1}, Mr9Madness {5} Team score: 75 (+2)
```

This team has an average score of 75, which is 2 above the average of all players. The number behind a name is the most times that
player has been in a team with one of the teammates. The score of a player is their rank with a random deviation, which is larger for
players who played less in the last four years. The teams are therefore different each time.

`--args="teams auto"` uses the suggested size and the second option without questions. Add `save` to update the official connections.

The live view downloads the heads of the players from [mc-heads.net](https://mc-heads.net/), which receives their usernames.

## Ranks and statistics

After a season, write the results in a text file, such as `S63.txt`. The format is in
[Data files](Documentation/DATA_FILES.md#results-of-a-season). Then use:

```
./gradlew -q :uhc-tools:run --args="add-rank S63.txt"
```

This makes `Files/DIORITE/Statistics/DataS63.txt`, and shows the new ranks. The other commands use the latest season, unless you add
the name of another file, such as `DataS61`:

| `--args` | Result |
|---|---|
| `rankings` | Text with the rankings for Reddit |
| `export` | Text files with the statistics |
| `chart ranks` | Graph of the ranks over time |
| `chart scores` | Box plot of the ranks of each active player |
| `chart players` | Graph of the number of players per season |
| `chart connections` | Diagram of the players that were in a team together |

Text files are written to `Files/DIORITE/Statistics/Output`, which is not in git.

## Options

The options are in `plugins/UHC/config.yml` on the server. For the server of `runServer`, that is `run/plugins/UHC/config.yml`.
Restart the server after a change. The file contains all times, the way in which traitors are chosen, and the points for the
Control Points and perks.

### Testing with bots

1. Set `online-mode=false` in `run/server.properties`. Never do this on a public server.
2. Start the server, and run `bots/connect_bots.sh`. On Windows, run `connect_bots.bat` in the folder `bots`. A bot joins for each participant in `players.txt`.
3. Shorten the times in `config.yml`, so that you do not have to wait 40 minutes.

## Folders

| Folder | Contents |
|---|---|
| `uhc-core` | The rules of the game, without Minecraft |
| `uhc-plugin` | The plugin, with its datapack for ores, loot and structures |
| `uhc-tools` | Teams, ranks and statistics |
| `Files/DIORITE` | The data of the community |
| `Documentation` | The guides |
| `bots` | A program that joins the server with test players |

## The old datapack generator

Until season 62, a Java program generated a datapack for the game, and older statistics were made with MATLAB. Both are in the history
of this repository. This makes a folder next to this one with the last version:

```
git worktree add ../uhc-datapack d533abb
```

The [code guide](Documentation/CODE_GUIDE.md#from-function-to-class) shows where each function of the datapack is in the plugin. Never
use the datapack and the plugin in the same world.
