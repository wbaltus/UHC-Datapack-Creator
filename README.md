# The Diorite Experts UHC

A [Paper](https://papermc.io/) plugin that runs **The Diorite Experts UltraHardCore (UHC)**: a survival competition for teams, in
which health does not regenerate naturally. It comes with tools that create balanced teams and calculate the ranks.

The plugin is made for **Minecraft 26.3**, the latest version with a stable Paper build.

| Document | Read it to |
|---|---|
| This page | Start the server and run a season |
| [How the code works](Documentation/CODE_GUIDE.md) | Understand or change the code |
| [Data files](Documentation/DATA_FILES.md) | Fill in players, seasons and settings |
| [AGENTS.md](AGENTS.md) | Instructions for AI coding assistants |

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

The head of a player who does not come back appears on a nether brick fence where they died or left, and looks in the same direction as they
did. Anybody can break it and take it. If there is no room, the head drops as an item. `/uhc setup` and `/uhc stop` remove the heads
that are left.

## Requirements

- JDK 21 or newer to start Gradle. Minecraft needs Java 25, which Gradle downloads itself if you do not have it.
- 8 GB of free memory for the server.

Everything works on Windows, macOS and Linux. On Windows, use `gradlew` instead of `./gradlew`. You can open the folder in IntelliJ
IDEA as a Gradle project.

### Installing Java

| System | Commands |
|---|---|
| macOS, with [Homebrew](https://brew.sh) | `brew install --cask temurin@21`, and add `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` to `~/.zshrc` |
| Ubuntu or Debian | `sudo apt install openjdk-21-jdk` |
| Windows | `winget install EclipseAdoptium.Temurin.21.JDK` |

Open a new terminal, and check the version with `java -version`.

## Getting started

| Command | Result |
|---|---|
| `./gradlew runServer` | Starts a Paper server in `run`, with the plugin and all other plugins. The first time, everything is downloaded |
| `./gradlew build` | Runs all tests, and makes the plugin in `uhc-plugin/build/libs` |
| `./gradlew -q :uhc-tools:run --args="teams"` | Creates teams. See [Creating teams](#creating-teams) |

`runServer` starts the server with the Minecraft EULA accepted. It uses the data in `Files/DIORITE`, and the settings in
`uhc-plugin/server`. Those settings are copied to `run` once, so you can change them there. Give yourself operator rights with
`op <name>` in the server console.

If a download fails the first time, for example from Mojang, use the command again.

### Joining

Players need Minecraft **Java Edition 26.3** with the mod [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat). The
server removes everybody without the mod. To allow them, set `force_voice_chat=false` in
`run/plugins/voicechat/voicechat-server.properties`, and restart the server.

On the computer of the server, join `localhost`. For players outside your network, these ports have to be open:

| Port | Used for |
|---|---|
| TCP 25565 | Minecraft |
| UDP 24454 | Voice chat |

### Hosting on a VPS

These steps are for Ubuntu or Debian. The server uses up to 8 GB of memory, so choose a VPS with at least 10 GB.

1. As `root`, install the programs, make a user for the server, and open the ports. If SSH uses another port than 22, allow that port
   too before `ufw enable`. Some providers have a second firewall on their website.

   ```bash
   apt update && apt install -y openjdk-21-jdk tmux rsync ufw
   adduser uhc
   ufw allow OpenSSH
   ufw allow 25565/tcp
   ufw allow 24454/udp
   ufw enable
   ```

2. On your own computer, copy the project. This leaves out the world and settings of your test server:

   ```bash
   rsync -av --exclude .git --exclude .idea --exclude .gradle --exclude build --exclude run ./ uhc@<address>:uhc/
   ```

3. Log in as `uhc`, not as `root`, and start the server in `tmux`, so that it keeps running when you log out:

   ```bash
   tmux new -s uhc
   cd ~/uhc && ./gradlew runServer
   ```

   Leave it with Ctrl+B and then D. Go back with `tmux attach -t uhc`.
4. Before the season, generate the world in the server console. This prevents lag when the players spread out. A radius of 750 is for
   7 to 20 players; use 500 for fewer players, and 1000 for more.

   ```
   chunky center 0 0
   chunky radius 750
   chunky start
   ```

To update, stop the server, copy the project again, and start the server. This also replaces `Files/DIORITE` on the VPS.

The world and settings are only in `run`, which is not in git. Stop the server and make a backup before a season:

```bash
tar -czf ~/uhc-backup-$(date +%F).tar.gz run
```

### On an existing Paper server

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
  After that, they retire. This is announced like a death, and their items and head are at the place where they left. If they still
  join, they are a spectator. After a restart of the server, they get 5 new minutes. If it crashed while they were online, the plugin
  does not know their items, so those and the head do not appear. When a team wins, players who are away have at most 30 seconds left to
  return, and everybody sees this. Players who leave after the victory do not retire.

### After the season

The plugin writes the teams, deaths, retirements, traitors, iron man and victory to the server log. The tools make the results from it:

1. Read the log. This makes a file such as `Files/DIORITE/Seasons/S63.txt`, and shows the results:

   ```
   ./gradlew -q :uhc-tools:run --args="read-log"
   ```

   This uses the logs in `run/logs`. If the server was on a VPS, copy its logs first, and add the folder:

   ```bash
   rsync -av uhc@<address>:uhc/run/logs/ run/season-logs
   ./gradlew -q :uhc-tools:run --args="read-log run/season-logs"
   ```

2. **Check the file, and correct it.** The kills, positions and winners are calculated from the teams and deaths in it. Lines with
   `Check this` need attention, for example if Minecraft gave a kill to the wrong player. The format is in
   [Data files](Documentation/DATA_FILES.md#seasons).
3. Add the season to all files. This shows the results again, with warnings, and asks before it saves:

   ```
   ./gradlew -q :uhc-tools:run --args="add-season Files/DIORITE/Seasons/S63.txt"
   ```

   It makes the new [statistics](#ranks-and-statistics), and updates `players.txt` with the ranks and traitors, `seasonData.txt`,
   `playerConnections.txt`, the posts in `Reddit`, and the [pages with statistics](Files/DIORITE/Statistics/Markdown/README.md).
4. Look at the changes in git before you commit them.
5. [Update the posts on Reddit](#updating-the-posts-on-reddit).

`read-log` skips matches on a server with `online-mode=false`, because those are tests with bots. If the logs have more than one real
match, it uses the last one with a victory. Add a folder and a season to choose another: `read-log run/logs 62`.

**Never add server logs to git.** They contain the IP addresses and chat messages of players. The folder `run` is not in git.

The traitors are only written to the log when the match is decided, so somebody who plays and also sees the console does not find out
who they are.

### Updating the posts on Reddit

`Files/DIORITE/Reddit` has the text of each post:

| File | Post |
|---|---|
| `stats-1.md` | Statistics: winners, most wins, most deadly and most kills |
| `stats-2.md` | Statistics: death tracker, first and last deaths, first blood, iron man and debutants |
| `rankings.md` | Rankings |

A post on Reddit can have 40,000 characters, and the statistics were longer after season 62. They are therefore divided over two posts.
A comment can only have 10,000 characters, so the second part does not fit in a comment.

1. Open the file as plain text, and copy everything. Do not copy from a preview, because that loses the formatting.
2. Edit the post on Reddit, and switch to the **Markdown editor**. Replace the text, and save.

`add-season` shows the length of each text, and warns if one is too long. To correct something in the statistics, edit the file of the
season in `Files/DIORITE/Seasons`, and use `--args="update-stats"`. This updates all statistics and texts. Only edit `stats-1.md` and
`stats-2.md` to change a note, and update the pages for GitHub with `--args="pages"`.

In these files, `\*` is a star that readers see, and `*` makes text italic or bold. Write a note as `\*\**Match won by a Time Victory*`.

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

[After a season](#after-the-season), `add-season` calculates the new ranks. Without a server log, write the results in a text file
yourself. The format is in [Data files](Documentation/DATA_FILES.md#results-of-a-season). Then use:

```
./gradlew -q :uhc-tools:run --args="add-rank S63.txt"
```

This only makes `Files/DIORITE/Statistics/DataS63.txt`, and shows the new ranks. The other files do not change.
The other commands use the latest season. All of them except `pages` and `update-stats` can use another file, if you add its name, such as `DataS61`:

| `--args` | Result |
|---|---|
| `update-stats` | Everything below `Files/DIORITE` that follows from the files in `Seasons`, calculated again |
| `rankings` | Text with the rankings for Reddit, in `Reddit/rankings.md`. For another season, it goes to `Statistics/Output` |
| `pages` | [Pages with the statistics](Files/DIORITE/Statistics/Markdown/README.md), to read on GitHub |
| `export` | Text files with the statistics |
| `chart ranks` | Graph of the ranks over time |
| `chart scores` | Box plot of the ranks of each active player |
| `chart players` | Graph of the number of players per season |
| `chart connections` | Diagram of the players that were in a team together |

Other text files are written to `Files/DIORITE/Statistics/Output`, which is not in git.

## Options

The options are in `plugins/UHC/config.yml` on the server. For the server of `runServer`, that is `run/plugins/UHC/config.yml`.
Restart the server after a change. The file contains all times, the way in which traitors are chosen, and the points for the
Control Points and perks.

## Testing with bots

Bots have no Minecraft account and no mods, so the server has to allow that. **With `online-mode=false`, anybody can join with the name
of an operator.** Only do this on your own computer, or on a VPS that only your own address can reach.

1. Start the server once, stop it with `stop`, and change these files:

   | File in `run` | For bots | For a season |
   |---|---|---|
   | `server.properties` | `online-mode=false` | `online-mode=true` |
   | `plugins/voicechat/voicechat-server.properties` | `force_voice_chat=false` | `force_voice_chat=true` |
   | `plugins/UHC/config.yml` | Shorter times and fewer points | The original values |

2. Start the server, and then the bots in a second terminal. A bot joins for each participant in `players.txt`, about 4 seconds apart:

   ```bash
   bots/connect_bots.sh                    # a server on this computer
   bots/connect_bots.sh <address>:25565    # another server
   ```

   On Windows, use `connect_bots.bat` in the folder `bots`. Ctrl+C stops the bots.
3. Join after the bots. If there is a bot with your name, you replace it.
4. Start a match with these commands in the server console, one at a time:

   ```
   uhc setup
   uhc random 7
   uhc calls
   uhc spread
   uhc survival
   uhc start
   ```

The bots do not play, and use an older Minecraft version. After a bot goes to another dimension, nothing can hurt it until it joins
again. Use the console to make something happen, with the names of your bots:

| Command | Result |
|---|---|
| `damage Vogelfan 100` | Vogelfan dies |
| `damage Kalazniq 100 minecraft:player_attack by Vogelfan` | Vogelfan kills Kalazniq |
| `tp Vogelfan @n[type=armor_stand,tag=uhc_control_point_1]` | Vogelfan goes to the first Control Point |

On a VPS, first allow only your own address, as `root`. Open the port to everybody again only after `online-mode=true` is active:

```bash
ufw delete allow 25565/tcp
ufw allow from <your address> to any port 25565 proto tcp
```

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
git worktree add ../uhc-datapack 59a7f29
```

The [code guide](Documentation/CODE_GUIDE.md#from-function-to-class) shows where each function of the datapack is in the plugin. Never
use the datapack and the plugin in the same world.
