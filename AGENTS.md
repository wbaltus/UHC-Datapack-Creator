# Instructions for coding agents

A Paper plugin (Minecraft 26.3, Java 25) that runs a UHC season for one community, with command line tools for teams and ranks.
Start with [CODE_GUIDE.md](Documentation/CODE_GUIDE.md) for the design, and [DATA_FILES.md](Documentation/DATA_FILES.md) for the
file formats.

## Commands

```bash
./gradlew build                                        # compile and run all tests, takes seconds
./gradlew :uhc-core:test --tests '*ControlPointsTest'  # one test class
./gradlew runServer                                    # real Paper server in run/, up to 8 GB of memory, runs until "stop"
./gradlew -q :uhc-tools:run --args="teams auto"        # overwrites teams.txt and playerConnections_copy.txt
```

Run `./gradlew build` after every change. Downloads from Mojang sometimes fail with an SSL error; try again before you look for a cause.

## Modules

| Module | Contents | Rule |
|---|---|---|
| `uhc-core` | Rules of the game, reading data files | No Minecraft or Paper classes, and no dependencies |
| `uhc-plugin` | Listeners, commands, display, world | No rules here. Ask `uhc-core` what should happen |
| `uhc-tools` | Teams, ranks, statistics | Runs outside Minecraft |

## Rules for changes

- **The community decides the game rules.** Do not change times, scores, respawning, traitors or victories as part of another change. If
  old behaviour looks like a bug, report it. Known cases are below.
- **A changed rule needs a changed test.** Tests for rules are in `uhc-core`. `GameTest` in `uhc-plugin` plays matches with MockBukkit.
- **State of a match belongs in `GameState`**, with simple fields that Gson can save. Fields in a feature are lost in a restart. After a
  crash, Minecraft's own data can be minutes older than `match.json`.
- **Who is alive:** use `Game.survivors()` or `Game.living()`. They include players who are about to respawn, and players who lost the
  connection less than 5 minutes ago. With only the online players, the wrong team can win.
- **Randomness** in `uhc-core` is passed in as a parameter, so that tests can repeat it.
- **Times** in `GameConfig` are in seconds. `Match` counts ticks, 20 per second.
- **World:** load chunks with `getChunkAtAsync`, and change blocks only on the main thread.
- **`UhcPlugin` cannot be `final`**, because MockBukkit extends it.
- **The world seed and `controlPoints.txt` belong together.** Never change only one of them.
- **Documentation:** change the README and guides together with the behaviour that they describe.

## Style

- Simple English in comments, messages and documentation. Comments explain why, not what.
- `final` for local variables in `uhc-core` and `uhc-plugin`. Small classes with one subject.
- The compiler shows all warnings. Do not add new ones.

## What the tests do not cover

MockBukkit cannot check structures, loot tables, world generation or Minecraft commands such as `spreadplayers`. Try those on a real
server with short times, see [Testing with bots](README.md#testing-with-bots). Particles, sounds, boss bars and the locator bar need a
person who looks at them. Say clearly which of these you did not check.

## Be careful with

- `Files/DIORITE`: real data of the community, not test data. Tests may read it, but write to a temporary folder.
- `run/`: the server of the user, with their world and settings. It is not in git, so nothing in it can be restored.
- `online-mode=false`: only for bots, on a server that others cannot reach.
- `quotes.txt`: real quotes, with strong language. Do not edit or remove them unless the user asks.
- `.jar` files: git ignores them, except the Gradle wrapper and the bots. Gradle downloads the dependencies.
- Git: do not commit or push unless the user asks. `Closes #142` in a commit or pull request closes that Issue on `Acceptance`
  and `epic/rewrite`.

## Known behaviour that looks wrong

These were the same before the rewrite, and stay until the community decides:

- With `FIRST_TWO_TEAMS`, the second traitor can be chosen again as an extra traitor. There are then three traitors instead of four.
- In the same mode, the extra traitors can be players who were a traitor recently.
- Without a kill by a player after 20 minutes, players still respawn during the death match.

This is new since the rewrite, and also waits for a decision: if players come back at the same moment, each one gets half of the health of
the one before. The datapack gave them all the same health.

If everybody dies at the same moment, nobody wins, and the match runs until `/uhc stop`. This is new: the datapack let all teams win.

The old datapack generator is in commit `59a7f29`. The end of the code guide shows where each function went.
