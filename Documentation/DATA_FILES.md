# Data files

Each community has its own folder in `Files`: `DIORITE`, `URE` and `KINJIN`. The files are plain text without a header, with
one entry per line and values separated by commas. Do not add spaces or empty lines.

Players are identified by a number that never changes. Seasons are numbers too; seasons that were played in parts have a
decimal, such as `45.1` and `45.2`.

| File | Used for | Read by |
|---|---|---|
| [`uhc_data.txt`](#uhc_datatxt) | Settings of the season | Datapack |
| [`players.txt`](#playerstxt) | Players, ranks and participation | Datapack, teams, MATLAB |
| [`controlPoints.txt`](#controlpointstxt) | Possible Control Point locations | Datapack |
| [`quotes.txt`](#quotestxt) | Quotes that are shown during the game | Datapack |
| [`seasonData.txt`](#seasondatatxt) | All seasons | Datapack, teams |
| [`preAssignedTeams.txt`](#preassignedteamstxt) | Fixed teams | Teams, MATLAB |
| [`playerConnections.txt`](#playerconnectionstxt) | Who was in a team together | Teams |
| [`playerData.txt`](#playerdatatxt) | Results per player | `QuickTest` only |
| `Reddit/` | Texts of the Reddit posts | - |

`nicknames.txt` and `playerConnections_copy.txt` are generated, and ignored by git.

## uhc_data.txt

One setting per line, as `name:value`.

| Setting | Example | Description |
|---|---|---|
| `uhcNumber` | `62` | Season, used in the name of the datapack and server. Has to be a number to generate teams |
| `teamMode` | `1` | Required, but not used at the moment |
| `startCoordinate` | `0,66,0` | Location to which players are teleported by `into_calls` |
| `minTraitorRank` | `40` | Minimum rank to become a traitor |
| `traitorWaitTime` | `2` | A traitor can't become one again until this many seasons have been played. `0` turns this off |
| `communityName` | `THE DIORITE EXPERTS` | Shown in chat messages and the server list |

## players.txt

`identifier,name,rank,last traitor season,participating`

```
1,Snodog627,78,62,true
```

- **Name:** the exact Minecraft username.
- **Rank:** a whole number, calculated with the MATLAB scripts. For a new player this is an estimate.
- **Last traitor season:** `0` if the player has never been a traitor.
- **Participating:** `true` if the player takes part in the coming season. The number of participants also determines the
  size of the world and the amount of Care Packages.

## controlPoints.txt

`x,y,z,biome`

```
-42,70,328,jungle
```

Two random locations are chosen each time the datapack is generated. The biome determines which structure is placed, and has
to be a value of `src/Enums/Biome.java`. The locations belong to the world seed in `Main.makeServerProperties`.

## quotes.txt

One quote per line, as it should appear in the chat. A random quote is shown every 7 minutes.

```
<Kalazniq> It was fun hearing Bas die
```

## seasonData.txt

`season,number of players,year,month,day`

```
62,14,2026,02,28
```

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

This file is not up to date: it has 54 values per player, while `seasonData.txt` has more seasons. It is only used by
`QuickTest`, which is not needed to run a season.
