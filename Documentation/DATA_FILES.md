# Data files

Each community has its own folder in `Files`: `DIORITE`, `URE` and `KINJIN`. The files are plain text without a header, with
one entry per line and values separated by commas. Do not add spaces around the values.

Players are identified by a number that never changes. Seasons are numbers too; seasons that were played in parts have a
decimal, such as `45.1` and `45.2`.

The program reads the files at the start, and again when you use `r` in the menu. If a line is wrong, it shows the line and the
file.

| File | Used for | Read by |
|---|---|---|
| [`uhc_data.txt`](#uhc_datatxt) | Settings of the season | Datapack |
| [`players.txt`](#playerstxt) | Players, ranks and participation | Datapack, teams, statistics |
| [`controlPoints.txt`](#controlpointstxt) | Possible Control Point locations | Datapack |
| [`quotes.txt`](#quotestxt) | Quotes that are shown during the game | Datapack |
| [`seasonData.txt`](#seasondatatxt) | All seasons | Datapack |
| [`preAssignedTeams.txt`](#preassignedteamstxt) | Fixed teams | Teams, statistics |
| [`playerConnections.txt`](#playerconnectionstxt) | Who was in a team together | Updated by teams |
| [`playerData.txt`](#playerdatatxt) | Results per player | Nothing |
| [`Statistics/`](#statistics) | Results and ranks of all seasons | Teams, statistics |
| `Reddit/` | Texts of the Reddit posts | Nothing |

`nicknames.txt`, `playerConnections_copy.txt` and `Statistics/Output/` are generated, and ignored by git.

The Java code that reads these files is in `uhc.data.files.CommunityFiles`. The statistics have their own code in
`uhc.statistics.StatData`.

## uhc_data.txt

One setting per line, as `name:value`. Other lines, such as `teamMode`, are ignored.

| Setting | Example | Description |
|---|---|---|
| `uhcNumber` | `62` | Season, used in the name of the datapack and server. Has to be a number to generate teams |
| `communityName` | `THE DIORITE EXPERTS` | Shown in chat messages and the server list |
| `startCoordinate` | `0,66,0` | Location to which players are teleported by Into Calls |
| `minTraitorRank` | `40` | Minimum rank of the first two traitors. Extra traitors, see `GameOptions.TRAITOR_MODE`, can have any rank |
| `traitorWaitTime` | `2` | Players who were a traitor in the last seasons of `seasonData.txt` have to wait. This is the number of seasons. `0` turns this off |

The last two are only needed if `GameOptions.TRAITOR_FACTION` is on.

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

## controlPoints.txt

`x,y,z,biome`

```
-42,70,328,jungle
```

All locations get a structure, and two random ones are used in the game. They are chosen again each time the datapack is
generated.

The biome determines the structure, see `ControlPointStructure`. It has to be a name in `uhc.resource.world.BiomeId`. The
locations belong to the world seed in `uhc.server.ServerFiles`.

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

The program uses this to determine who was a traitor recently.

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
`.mat` files of the MATLAB scripts. `uhc.statistics.AddRank` makes a new one, so you do not have to edit them by hand.

| Section | One line per | Contents |
|---|---|---|
| `[seasons]` | Season | Name, number of players, date and number of members in the winning team |
| `[players]` | Player, followed by their results | Identifier, name, active, rank and survival rate. Each result has one value per season |
| `[connections]` | Pair of players | Identifiers and the number of times they were in a team together |

`NaN` means that there is no value for that season.

The team generator uses the ranks, participation and connections in the latest file, so the connections in
`playerConnections.txt` do not affect the teams.
