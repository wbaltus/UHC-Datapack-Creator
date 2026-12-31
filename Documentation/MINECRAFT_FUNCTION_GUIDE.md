# UHC Function List

All functions in the generated datapack, with their purpose and how they are executed. Functions are in the `uhc`
namespace: run one with `/function uhc:<name>`. They are created in `src/Main.java`, except for `game_starter`
(`src/GameStart.java`) and the timers (`src/Update.java`).

- **Execution method:** single-use functions run once when called, continuous functions are repeated by a timer.
- **Parents:** functions that call this function. Functions without parents are run by hand.
- **Children:** functions that are called by this function. A function that schedules itself is not listed as its own child.
- An `i` in a name stands for a number, for example `perk_1`.

The functions at the start of the game are activated with potions, see the [README](../README.md#starting-the-game).

## Timers

The timers repeat themselves and call all continuous functions.

| Timer | Interval | Started by |
|---|---|---|
| `timer_main_1` | 1 tick | `game_starter` |
| `timer_main_5` | 5 ticks | `game_starter` |
| `timer_main_20` | 20 ticks | `game_starter` |
| `timer_control_point_20` | 20 ticks | `initialize_control_point` |
| `timer_traitor_5` | 5 ticks | `traitor_handout` |
| `timer_traitor_20` | 20 ticks | `traitor_handout` |
| `timer_developer_20` | 20 ticks | `developer_mode` |

## Functions

### **announce_iron_man**
  - Sends a message in chat that Iron Man is crowned
  - Execution Method: Single-use
  - Parents: check_iron_man, victory
  - Children: -

### **battle_royale**
  - Spreads players for battle royale mode.
  - Execution Method: Single-use
  - Note: Not used in regular game
  - Parents: -
  - Children: -

### **check_iron_man**
  - Regularly checks which players are still at full health.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_main_20
  - Children: announce_iron_man

### **clear_enderchest**
  - Clears all players' Ender Chests.
  - Execution Method: Single-use
  - Parents: survival_mode
  - Children: -

### **clear_schedule**
  - Clears scheduled functions.
  - Execution Method: Single-use
  - Parents: developer_mode
  - Children: -

### **control_point_i**
  - Update amount of players on Control Point `i`. Call Control Point score, messages and visuals functions.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_control_point_20
  - Children: control_point_messages_i, control_point_score_i, control_point_update_records_i, control_point_visuals_i

### **control_point_captured**
  - Announces that the Control Point has been captured.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_control_point_20
  - Children: teams_highscore_alive_check

### **control_point_messages_i**
  - Message logic and announcements for Control Point attacks and abandonment
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: control_point_i
  - Children: -

### **control_point_perks_check**
  - Checks if Control Point perks can be handed out.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_control_point_20
  - Children: perk_i

### **control_point_score_i**
  - Add CP score to teams on the Control Point.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: control_point_i
  - Children: -

### **control_point_team_score**
  - Add CP score from both CP1 and CP2 to form a team score.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_control_point_20
  - Children: -

### **control_point_update_records_i**
  - Update value and color of team with most points on the Control Point.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: control_point_i
  - Children: -

### **control_point_visuals_i**
  - Update color of bossbars, glass blocks, locator bar waypoints, and keep the beacon active.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: control_point_i
  - Children: protect_beacon_i

### **death_match**
  - Prepares world for deathmatch and spreads living players.
  - Execution Method: Single-use
  - Parents: initiate_deathmatch
  - Children: -

### **debug_give**
  - Give player access to debug messages.
  - Execution Method: Single-use
  - Parents: -
  - Children: -

### **debug_remove**
  - Revoke player access to debug messages.
  - Execution Method: Single-use
  - Parents: -
  - Children: -

### **developer_mode**
  - Resets the game to the state before the start, places the Control Points and gives the start potions.
  - Execution Method: Single-use
  - Parents: developer_potion_control
  - Children: clear_schedule, display_rank, spawn_control_points, start_potions, timer_developer_20

### **developer_potion_control**
  - Turn potion effect into function execution.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_developer_20
  - Children: developer_mode, into_calls, predictions, random_teams (does not exist, see random_teamsi), spread_players, start_game, survival_mode

### **disable_respawn**
  - Disable automatic respawn mechanic.
  - Execution Method: Single-use
  - Parents: handle_player_death
  - Children: -

### **display_quotes**
  - Displays quotes during gameplay.
  - Execution Method: Continuous (self-scheduling)
  - Interval: 7 minutes
  - Parents: game_starter
  - Children: -

### **display_rank**
  - Sets the rank of each player and shows the ranks in the sidebar.
  - Execution Method: Single-use
  - Parents: developer_mode
  - Children: -

### **drop_carepackages**
  - Summon Care Packages as falling blocks.
  - Execution Method: Single-use
  - Parents: timer_main_1
  - Children: -

### **drop_player_heads**
  - Drops player heads upon death.
  - Execution Method: Continuous
  - Parents: handle_player_death
  - Children: -

### **equip_gear**
  - Equips players with basic iron armor and weapons.
  - Execution Method: Single-use
  - Parents: -
  - Children: -

### **game_starter**
  - Calls timer functions at the start of the game.
  - Execution Method: Single-use
  - Parents: start_game
  - Children: display_quotes, messages_schedule_single, timer_main_1, timer_main_20, timer_main_5

### **god_mode**
  - Enables invincibility for caller.
  - Execution Method: Single-use
  - Parents: -
  - Children: -

### **handle_player_death**
  - Handles events and clean-up when a player dies.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_main_20
  - Children: disable_respawn, drop_player_heads, respawn_player

### **horse_frost_walker**
  - Applies Frost Walker effect to horses.
  - Execution Method: Continuous
  - Interval: 1 tick
  - Parents: timer_main_1
  - Children: -

### **initialize**
  - Creates necessary scoreboard objectives, teams and start structures.
  - Execution Method: Single-use
  - Parents: -
  - Children: -

### **initialize_control_point**
  - Activates command blocks for Control Point functions. Sends activation message.
  - Execution Method: Single-use
  - Parents: timer_main_1
  - Children: timer_control_point_20

### **initiate_deathmatch**
  - Schedules deathmatch related functions.
  - Execution Method: Single-use
  - Parents: victory
  - Children: death_match, minute_1, minute_2

### **into_calls**
  - Teleport all players for the start of the game.
  - Execution Method: Single-use
  - Parents: developer_potion_control
  - Children: -

### **join_team**
  - Make custom team during the game.
  - Execution Method: Single-use
  - Note: Only generated if `OperationMode.teamCreationInGame` is on.
  - Parents: update_player_distance
  - Children: -

### **locate_teammate**
  - Create particle effect to find closest team mate while holding the team mate tracker.
  - Execution Method: Continuous
  - Interval: 1 tick
  - Parents: timer_main_1
  - Children: -

### **messages_eternal_day**
  - Eternal day enabled message
  - Execution Method: Single-use
  - Parents: messages_schedule_single
  - Children: -

### **messages_pvp**
  - PVP disabled message
  - Execution Method: Single-use
  - Parents: messages_schedule_single
  - Children: -

### **messages_schedule_single**
  - Combination function for all single send messages
  - Execution Method: Single-use
  - Parents: game_starter
  - Children: messages_eternal_day, messages_pvp

### **minute_1 and minute_2**
  - Announces that there are 1, 2 minutes remaining, respectively.
  - Execution Method: Single-use
  - Parents: initiate_deathmatch
  - Children: -

### **perk_i**
  - Give perk `i` to teams who have accumulated enough CP score.
  - Execution Method: Single-use
  - Parents: control_point_perks_check
  - Children: -

### **predictions**
  - Teleport all players into the void for season predictions.
  - Execution Method: Single-use
  - Parents: developer_potion_control
  - Children: predictions_loop

### **predictions_loop**
  - Check which team comes out as winner in the predictions.
  - Execution Method: Continuous, self-scheduling
  - Interval: 1 tick
  - Parents: predictions
  - Children: -

### **protect_beacon_i**
  - Replaces blocks above Control Point `i` with glass, so that they do not block the beacon beam.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: control_point_visuals_i
  - Children: -

### **random_teamsi**
  - Randomly assigns players without a team to teams of `i` players (1-8).
  - Execution Method: Single-use
  - Parents: -
  - Children: -

### **remove_banned_items**
  - Strips items that are not allowed in gameplay.
  - Execution Method: Continuous
  - Interval: 5 ticks
  - Parents: timer_main_5
  - Children: -

### **respawn_player**
  - Respawns player, remove death items, give team mate tools, reset health.
  - Execution Method: Single-use
  - Parents: handle_player_death
  - Children: -

### **second_control_point**
  - Enables command block execution for CP2. Announces activation.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_control_point_20
  - Children: -

### **spawn_control_points**
  - Spawns all control points into the game world and modifies the terrain to enable the beacon beam.
  - Execution Method: Single-use
  - Parents: developer_mode
  - Children: -

### **spread_players**
  - Spreads players/teams randomly across the map.
  - Execution Method: Single-use
  - Parents: developer_potion_control
  - Children: -

### **start_game**
  - Begins the match and all core timers.
  - Execution Method: Single-use
  - Parents: developer_potion_control
  - Children: game_starter

### **start_potions**
  - Give player potions to activate the start of game functions.
  - Execution Method: Single-use
  - Parents: developer_mode
  - Children: -

### **survival_mode**
  - Set all gamerules to play mode.
  - Execution Method: Single-use
  - Parents: developer_potion_control
  - Children: clear_enderchest

### **teams**
  - Assigns the teams that were created with the team generator. Only exists after teams have been generated.
  - Execution Method: Single-use
  - Parents: -
  - Children: -

### **teams_alive_check**
  - Checks if only a single team/player is alive.
  - Execution Method: Continuous
  - Interval: 5 ticks
  - Parents: traitor_check (Traitor Faction enabled), timer_main_20 (Traitor Faction disabled)
  - Children: victory_message_0 to victory_message_12

### **teams_highscore_alive_check**
  - Check if a team/player/traitor has captured the Control Point.
  - Execution Method: Continuous
  - Parents: control_point_captured
  - Children: victory_message_0 to victory_message_12, victory_message_traitor

### **timer_control_point_20**
  - Timer for Control Point related functions with interval of 20 ticks
  - Execution Method: Continuous (self-scheduling)
  - Interval: 20 ticks
  - Parents: initialize_control_point
  - Children: control_point_captured, control_point_i, control_point_perks_check, control_point_team_score, second_control_point

### **timer_developer_20**
  - Timer for developer related functions with interval of 20 ticks
  - Execution Method: Continuous (self-scheduling)
  - Interval: 20 ticks
  - Parents: developer_mode
  - Children: developer_potion_control

### **timer_main_1**
  - Timer for main functions with interval of 1 tick
  - Execution Method: Continuous (self-scheduling)
  - Interval: 1 tick
  - Parents: game_starter
  - Children: drop_carepackages, horse_frost_walker, initialize_control_point, locate_teammate, traitor_handout, update_min_health

### **timer_main_20**
  - Timer for main functions with interval of 20 ticks
  - Execution Method: Continuous (self-scheduling)
  - Interval: 20 ticks
  - Parents: game_starter
  - Children: check_iron_man, handle_player_death, update_mine_count, update_sidebar, wolf_updates

### **timer_main_5**
  - Timer for main functions with interval of 5 ticks
  - Execution Method: Continuous (self-scheduling)
  - Interval: 5 ticks
  - Parents: game_starter
  - Children: remove_banned_items

### **timer_traitor_20**
  - Timer for Traitor Faction functions with interval of 20 ticks
  - Execution Method: Continuous (self-scheduling)
  - Interval: 20 ticks
  - Parents: traitor_handout
  - Children: traitor_actionbar

### **timer_traitor_5**
  - Timer for Traitor Faction functions with interval of 5 ticks
  - Execution Method: Continuous (self-scheduling)
  - Interval: 5 ticks
  - Parents: traitor_handout
  - Children: traitor_check

### **traitor_actionbar**
  - Displays Traitor Faction to its members. Calls Traitor victory check.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_traitor_20
  - Children: -

### **traitor_check**
  - Checks whether traitors and non-traitors are alive.
  - Execution Method: Continuous
  - Interval: 5 ticks
  - Parents: timer_traitor_5
  - Children: teams_alive_check, victory_message_traitor

### **traitor_handout**
  - Assigns random eligible players to the Traitor Faction.
  - Execution Method: Single-use
  - Parents: timer_main_1
  - Children: timer_traitor_20, timer_traitor_5

### **update_min_health**
  - Updates the current minimum health of all players.
  - Execution Method: Continuous
  - Interval: 1 tick
  - Parents: timer_main_1
  - Children: -

### **update_mine_count**
  - Tracks how many stone-like blocks have been mined.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_main_20
  - Children: -

### **update_player_distance**
  - Updates how far players are from a player trying to form a team.
  - Execution Method: Continuous
  - Interval: 5 ticks
  - Note: Only generated if `OperationMode.teamCreationInGame` is on.
  - Parents: timer_main_5
  - Children: join_team

### **update_sidebar**
  - Updates sidebar scoreboard elements.
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_main_20
  - Children: -

### **victory**
  - Triggers end-game victory logic.
  - Execution Method: Single-use
  - Parents: victory_message_0 to victory_message_12, victory_message_traitor
  - Children: announce_iron_man, initiate_deathmatch

### **victory_message_0** to **victory_message_12**
  - Variants of different victory message displays.
  - Execution Method: Single-use
  - Parents: teams_alive_check, teams_highscore_alive_check
  - Children: victory

### **victory_message_solo**
  - Custom message for solo winner.
  - Execution Method: Single-use
  - Note: Only generated if `OperationMode.teamCreationInGame` is on.
  - Parents: teams_alive_check, teams_highscore_alive_check
  - Children: victory

### **victory_message_traitor**
  - Displays win message if Traitor Faction wins.
  - Execution Method: Single-use
  - Parents: teams_highscore_alive_check, traitor_check
  - Children: victory

### **wolf_updates**
  - Update wolf parameters, such as collar color, base health, and baby elimination
  - Execution Method: Continuous
  - Interval: 20 ticks
  - Parents: timer_main_20
  - Children: -
