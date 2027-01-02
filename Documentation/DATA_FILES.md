# Data files

The files of the community are in `Files/DIORITE`. They are plain text without a header, with
one entry per line and values separated by commas. Do not add spaces around the values.

Players are identified by a number that never changes. Seasons are numbers too; seasons that were played in parts have a
decimal, such as `45.1` and `45.2`.

The plugin reads the files when the server starts, and again after `/uhc reload`. If a line is wrong, it shows the line and the file.

| File | Used for | Read by |
|---|---|---|
| [`uhc_data.txt`](#uhc_datatxt) | Settings of the season | Plugin |
| [`players.txt`](#playerstxt) | Players, ranks and participation | Plugin, teams |
| [`controlPoints.txt`](#controlpointstxt) | Possible Control Point locations | Plugin |
| [`quotes.txt`](#quotestxt) | Quotes that are shown during the game | Plugin |
| [`seasonData.txt`](#seasondatatxt) | All seasons | Plugin |
| [`preAssignedTeams.txt`](#preassignedteamstxt) | Fixed teams | Teams |
| [`playerConnections.txt`](#playerconnectionstxt) | Who was in a team together | Updated by teams |
| [`teams.txt`](#teamstxt) | The generated teams | Plugin |
| [`previousNames.txt`](#previousnamestxt) | Names that players had before | Statistics |
| [`playerData.txt`](#playerdatatxt) | Results per player | Nothing |
| [`Statistics/`](#statistics) | Results and ranks of all seasons | Teams, statistics |
| [`Seasons/`](#seasons) | What happened in each season | Statistics |
| [`Reddit/`](#reddit) | Texts of the Reddit posts | Updated by `add-season` |
| [`perspectives.md`](../Files/DIORITE/perspectives.md) | Videos on YouTube, per season and player | Nothing |

`teams.txt`, `nicknames.txt`, `playerConnections_copy.txt` and `Statistics/Output/` are generated, and ignored by git.
`Statistics/Markdown/` and `Reddit/rankings.md` are also generated, but they are in git so that people can read them.

The code that reads these files is in `uhc.core.data.CommunityFiles`. The statistics have their own code in `uhc.tools.StatData`.

## uhc_data.txt

One setting per line, as `name:value`. Other lines, such as `teamMode`, are ignored.

| Setting | Example | Description |
|---|---|---|
| `uhcNumber` | `62` | Season, used in messages. Has to be a number to generate teams |
| `communityName` | `THE DIORITE EXPERTS` | Shown in chat messages |
| `startCoordinate` | `0,66,0` | Location to which players are teleported by Into Calls |
| `minTraitorRank` | `40` | Minimum rank of the first two traitors. Extra traitors, see `traitor-mode` in `config.yml`, can have any rank |
| `traitorWaitTime` | `2` | Players who were a traitor in the last seasons of `seasonData.txt` have to wait. This is the number of seasons. `0` turns this off |

## players.txt

`identifier,name,rank,last traitor season,participating`

```
1,Snodog627,78,62,true
```

- **Name:** the exact Minecraft username.
- **Rank:** a whole number, calculated with the [statistics](../README.md#ranks-and-statistics). For a new player this is an estimate.
  The team generator only uses this rank for players who are not in the statistics yet.
- **Last traitor season:** `0` if the player has never been a traitor.
- **Participating:** `true` if the player takes part in the coming season.

The number of participants also determines the size of the world and the number of Care Packages:

| Participants | World, from the center to the border | Care Packages |
|---|---|---|
| 1 to 6 | 500 blocks | 200 |
| 7 to 20 | 750 blocks | 200 |
| 21 or more | 1000 blocks | 450 |

## previousNames.txt

`identifier,previous name,previous name`

```
24,Furrian78,ThurianBohan
33,Xx__HexGamer__xX
```

If a player changes their name, add the old name here. The files in `Seasons/` can then have the old or the current name. The tools use
the current name, also if it is in the name of a wolf. The current name is in `players.txt` and the statistics: change it there, and in the texts in
`Reddit/`.

## controlPoints.txt

`x,y,z,biome`

```
-42,70,328,jungle
```

All locations get a structure, and two random ones are used in the game. They are chosen again each time you use `/uhc setup`.

The biome determines the structure, see `uhc.core.data.Building`. The locations belong to the world
seed in `uhc-plugin/server/server.properties`.

## quotes.txt

One quote per line, as it should appear in the chat. A random quote is shown every 7 minutes. Do not add empty lines.

```
<Kalazniq> It was fun hearing Bas die
```

## seasonData.txt

`season,number of players,year,month,day`

```
62,14,2026,02,28
```

The plugin uses this to determine who was a traitor recently.

## preAssignedTeams.txt

The identifiers of the players in a fixed team, one team per line. The file may be empty. The players also have to be marked as
participating in `players.txt`.

```
1,2
17,54
```

## playerConnections.txt

`player 1,player 2,[seasons]`

```
1,2,[13,24,31,45.1,62]
```

Lists the seasons in which two players were in a team together. Each pair has one line. The team generator can update this
file, see [Creating teams](../README.md#creating-teams).

## teams.txt

The names of the players on each team, with one team per line. The first line is Yellow, the second Blue, and so on, in the order of
`uhc.core.rules.Team`. The team generator makes this file, and `/uhc teams` reads it.

```
Snodog627,Bredark,Mr9Madness
Vogelfan,YeetFrog
```

## playerData.txt

`identifier,[participation],[kills],[position],[winner]`

```
3,[true,false,true],[1,0,2],[4,NaN,1],[false,false,true]
```

Each array has one value per season. The position is `NaN` for seasons in which the player did not take part.

The program does not use this file, and it is not up to date: it has 54 values per player, while `seasonData.txt` has more
seasons.

## Statistics

`Statistics/Data<season>.txt` contains the statistics of all seasons up to and including that season. These files replace the
`.mat` files of the MATLAB scripts. The commands `add-season` and `add-rank` make a new one, so you do not have to edit them by hand.

| Section | One line per | Contents |
|---|---|---|
| `[seasons]` | Season | Name, number of players, date, number of members in the winning team, and [rules](#rules-of-a-season) if there are any |
| `[players]` | Player, followed by their results | Identifier, name, active, rank and survival rate. Each result has one value per season |
| `[connections]` | Pair of players | Identifiers and the number of times they were in a team together |

`NaN` means that there is no value for that season.

The team generator uses the ranks, participation and connections in the latest file, so the connections in
`playerConnections.txt` do not affect the teams.

`Statistics/Markdown/` has [pages with tables](../Files/DIORITE/Statistics/Markdown/README.md), to read on GitHub. Do not edit them: the
commands `add-season` and `pages` write them again, from the latest statistics and the texts in `Reddit/`.

### Rules of a season

The community can decide that the results of a season count differently. Such a season has one or more rules at the end of its line:

```
S58,23,2025-04-19,2,no_winner,disqualified:ANDRIQS
```

| Rule | Meaning | Used for |
|---|---|---|
| `no_ranks` | The season does not count for the ranks, and nobody wins. `add-season` does not add kills and positions to the statistics of players | S10, S55 |
| `no_winner` | The first team does not get the win. The positions and kills still count | S45B, S58 |
| `disqualified:<player>` | The player gets 0 points and the last position, and their kills do not count. The season does count as one in which they played | S58 |

For a new season, add a line such as `rule:no_winner,disqualified:ANDRIQS` to its file in [`Seasons/`](#seasons). The texts for Reddit then
have no winner. Add a note that explains why to `stats-1.md` yourself.

To change the rules of an older season, add or change this line in its file, and use `update-stats`.

## Reddit

`stats-1.md`, `stats-2.md` and `rankings.md` each have the text of one post, see
[Updating the posts on Reddit](../README.md#updating-the-posts-on-reddit). The tools read the statistics from these files, so keep the
format of the lines:

- An empty line between all paragraphs, and `&nbsp;` between sections.
- `stats-2.md` starts with `**Death Tracker**`.
- `**Season 62:** ...`, `**1st-Snodog627 (65):** ...` and `**Snodog627:** S1: Gravity, S3: ...` for the lists.
- `\_` instead of `_` in names, and `\*` for the mark of a note.

## Seasons

`Seasons/S<season>.txt` contains what happened in a season. The command `read-log` makes it from the server log. Correct it by hand
before you use `add-season`, see [After the season](../README.md#after-the-season).

The files of S40, S54 and S55 are from recordings. The others up to S61 are made from the statistics, the texts for Reddit and
`playerConnections.txt`. Their first line says what is not known: teams without a known color are called `Team 1`, `Team 2` and so on. The
tests compare all files with the statistics.

**These files are leading for all statistics.** After a correction, use this command:

```
./gradlew -q :uhc-tools:run --args="update-stats"
```

It calculates the latest file in `Statistics/` again, with the whole history of the ranks, and the teams in it. It also updates the ranks in
`players.txt`, and `seasonData.txt`, `playerConnections.txt`, the texts in `Reddit/` and the pages. Notes that were written by hand in
`Reddit/` stay, such as the mark for a suicide. `./gradlew build` fails if a correction is not in the statistics yet.

Use a line with `//` to explain a difference with older statistics.

```
season:S63
date:2026-05-30
new:Newcomer
team:Yellow,Snodog627,Newcomer
team:Blue,Vogelfan,YeetFrog
traitor:Snodog627
iron:Newcomer
death:YeetFrog,Snodog627's Wolf
death:Vogelfan,Newcomer
victory:last_alive,Yellow
death:Newcomer,World Border
```

| Line | Contents |
|---|---|
| `rule` | What is different about the results, see [Rules of a season](#rules-of-a-season). Most seasons do not have this line |
| `new` | A player who plays for the first time. They get the next identifiers, in the order of `players.txt` |
| `team` | The name of the team, and its players |
| `traitor`, `iron` | A traitor, and an iron man. Use one line per player, or commas between them. `-` means nobody |
| `death` | A player who did not come back, and the cause: a player, the wolf of a player, or something else such as `Gravity`. The order is important. Use `Retirement` for somebody who left before the victory and did not come back |
| `victory` | `last_alive` or `control_point`, with the team or `Traitors`. Use `victory:none` if nobody won. **Deaths below this line are after the victory** |

These rules are the same as in the results of earlier seasons:

- **Position:** living winners are first. The other living players share the last position of the living. The dead follow, and the first
  death has the last position.
- **Kills:** a kill on a teammate only counts if one of the two is a traitor. A kill of a traitor on another traitor never counts, also if
  they are in different teams. Such a kill is only in the death tracker on Reddit, with `(Team kill)`. Kills after the victory do not count for the ranks, but they do on Reddit, with a note.
- **Last kill of the match:** if this is a kill on somebody on the same side, after the victory, it is not in the lists on Reddit, as a kill
  or as a death. A kill of a traitor on a loyal teammate is. The file of the season has the death in both cases.
- **Winners:** the whole team without its traitors, or all traitors.

### Lines in the server log

`[UHC] event=death season=63 time=1500 player=YeetFrog killer=Snodog627 cause=wolf final=true`

| Event | Values |
|---|---|
| `start` | `date`, and `test`: whether the server has `online-mode=false` |
| `join`, `leave` | `player`, and `team` for `join`. Everybody on a team gets a `join` at the start |
| `retirement` | `player`. A living player left before the victory, and did not come back within 5 minutes. A victory shortens this to 30 seconds. The line comes after that time, but its `time` is when they left |
| `death` | `player`, `killer`, `cause`, and `final`: whether the player does not come back |
| `iron_man` | `player` |
| `traitors` | `players`. This is written when the match is decided, or when it is stopped without a victory |
| `victory` | `type`, `winner`, and the players who are `alive` |
| `stop` | None |

`read-log` writes a retirement as `death:<player>,Retirement`, at the moment that the player left. It does the same for a player who left
less than 5 minutes before the victory, if they did not come back before the end of the match. Leaving after the victory is not a
retirement.

Each line also has the `season`, and the `time` in seconds since the start.

## Results of a season

Without a server log, you can write the results yourself. The command `add-rank` reads the results of a season from a text file that you make. It can be in any folder.

```
season:S62
date:2026-02-28
new:AmericanHawk23
// name,team,kills,position,won
Vogelfan,Yellow,3,1,true
SunshineWasTaken,Blue,3,2,false
AmericanHawk23,Yellow,0,11,false
```

- **new:** one line for each player who plays for the first time. They get the next identifiers, so use the same order as in
  `players.txt`.
- **team:** any name. Players with the same team count as playing together, also the traitors.
- **won:** `true` for everybody who won. A traitor on the winning team has `false`, unless the traitors won.

The complete results of S62 are in `uhc-tools/src/test/resources/S62.txt`.
