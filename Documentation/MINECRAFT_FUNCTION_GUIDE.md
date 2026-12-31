# Function list

All functions in the datapack, what they do, and which functions call them.

## Running a function

Functions are in folders, and the folder is a part of the name. For example:

```
/function uhc:startup/start_game
```

An `i` at the end of a name stands for a number, for example `control_point_1`.

The [README](../README.md#running-a-season) explains which functions you need to run a season.

## Reading the list

- **Location:** the complete name, to use in a command.
- **Execution:** whether the function runs once, or is repeated by a timer. A function with conditions can be checked more
  often than it really runs.
- **Parents:** the functions that call this function. A function without parents is run by hand.
- **Children:** the functions that this function calls. The potions of `developer_mode` are listed as children of
  `developer_potion_control`.

The comment at the top of each `.mcfunction` file shows which Java class made it. See
[How the code works](CODE_GUIDE.md) for the timers, and to add or change a function. Add new functions to this list by hand.

## Functions

### announce_iron_man
- Sends a message in chat that Iron Man is crowned
- Location: `uhc:display/announce_iron_man`
- Execution: Runs once when it is called
- Parents: `check_iron_man`, `victory`
- Children: -

### battle_royale
- Spreads players for battle royale mode.
- Location: `uhc:fun/battle_royale`
- Execution: Runs once when it is called
- Note: Not used in regular game
- Parents: -
- Children: -

### check_iron_man
- Regularly checks which players are still at full health.
- Location: `uhc:display/check_iron_man`
- Execution: Repeats every second
- Parents: `timer_main_20`
- Children: `announce_iron_man`

### clear_enderchest
- Clears all players' Ender Chests.
- Location: `uhc:util/clear_enderchest`
- Execution: Runs once when it is called
- Parents: `survival_mode`
- Children: -

### clear_schedule
- Clears scheduled functions.
- Location: `uhc:timer/clear_schedule`
- Execution: Runs once when it is called
- Parents: `developer_mode`
- Children: -

### control_point_captured
- Announces that the Control Point has been captured.
- Location: `uhc:control_point/control_point_captured`
- Execution: Runs once when it is called
- Parents: `timer_control_point_20`
- Children: `teams_highscore_alive_check`

### control_point_i
- Update amount of players on Control Point `i`. Call Control Point score, messages and visuals functions.
- Location: `uhc:control_point/control_point_i`
- Execution: Repeats every second
- Parents: `timer_control_point_20`
- Children: `control_point_messages_i`, `control_point_score_i`, `control_point_update_records_i`, `control_point_visuals_i`

### control_point_messages_i
- Message logic and announcements for Control Point attacks and abandonment
- Location: `uhc:control_point/messages/control_point_messages_i`
- Execution: Repeats every second
- Parents: `control_point_i`
- Children: -

### control_point_perks_check
- Checks if Control Point perks can be handed out.
- Location: `uhc:control_point/control_point_perks_check`
- Execution: Repeats every second
- Parents: `timer_control_point_20`
- Children: `perk_i`

### control_point_score_i
- Add CP score to teams on the Control Point.
- Location: `uhc:control_point/score/control_point_score_i`
- Execution: Repeats every second
- Parents: `control_point_i`
- Children: -

### control_point_team_score
- Add CP score from both CP1 and CP2 to form a team score.
- Location: `uhc:control_point/score/control_point_team_score`
- Execution: Repeats every second
- Parents: `timer_control_point_20`
- Children: -

### control_point_update_records_i
- Update value and color of team with most points on the Control Point.
- Location: `uhc:control_point/score/control_point_update_records_i`
- Execution: Repeats every second
- Parents: `control_point_i`
- Children: -

### control_point_visuals_i
- Update color of bossbars, glass blocks, locator bar waypoints, and keep the beacon active.
- Location: `uhc:control_point/visuals/control_point_visuals_i`
- Execution: Repeats every second
- Parents: `control_point_i`
- Children: `protect_beacon_i`

### death_match
- Prepares world for deathmatch and spreads living players.
- Location: `uhc:game_end/death_match`
- Execution: Runs once when it is called
- Parents: `initiate_deathmatch`
- Children: -

### debug_give
- Give player access to debug messages.
- Location: `uhc:util/debug/debug_give`
- Execution: Runs once when it is called
- Parents: -
- Children: -

### debug_remove
- Revoke player access to debug messages.
- Location: `uhc:util/debug/debug_remove`
- Execution: Runs once when it is called
- Parents: -
- Children: -

### developer_mode
- Resets everything of the previous game, so that a new game can be prepared.
- Location: `uhc:startup/developer/developer_mode`
- Execution: Runs once when it is called
- Parents: `developer_potion_control`
- Children: `clear_schedule`, `display_rank`, `spawn_control_points`, `start_potions`, `timer_developer_20`

### developer_potion_control
- Turn potion effect into function execution.
- Location: `uhc:startup/developer/developer_potion_control`
- Execution: Repeats every second
- Parents: `timer_developer_20`
- Children: `developer_mode`, `into_calls`, `predictions`, `spread_players`, `start_game`, `survival_mode`, `teams`

### disable_respawn
- Disable automatic respawn mechanic.
- Location: `uhc:death_handler/disable_respawn`
- Execution: Runs once when it is called
- Parents: `game_starter`, `handle_player_death`
- Children: -

### display_quotes
- Displays quotes during gameplay.
- Location: `uhc:display/display_quotes`
- Execution: Repeats itself every 7 minutes
- Parents: `game_starter`
- Children: -

### display_rank
- Sets the rank of each player and shows the ranks in the sidebar.
- Location: `uhc:display/display_rank`
- Execution: Runs once when it is called
- Parents: `developer_mode`
- Children: -

### drop_carepackages
- Summon Care Packages as falling blocks.
- Location: `uhc:care_packages/drop_carepackages`
- Execution: Runs once when it is called
- Parents: `timer_main_1`
- Children: -

### drop_player_heads
- Drops player heads upon death.
- Location: `uhc:death_handler/drop_player_heads`
- Execution: Runs once when it is called
- Parents: `handle_player_death`
- Children: -

### equip_gear
- Equips players with basic iron armor and weapons.
- Location: `uhc:fun/equip_gear`
- Execution: Runs once when it is called
- Parents: -
- Children: -

### game_starter
- Calls timer functions at the start of the game.
- Location: `uhc:startup/game_starter`
- Execution: Runs once when it is called
- Parents: `start_game`
- Children: `disable_respawn`, `display_quotes`, `messages_schedule_single`, `timer_main_1`, `timer_main_20`, `timer_main_5`

### god_mode
- Enables invincibility for caller.
- Location: `uhc:fun/god_mode`
- Execution: Runs once when it is called
- Parents: -
- Children: -

### handle_player_death
- Handles events and clean-up when a player dies.
- Location: `uhc:death_handler/handle_player_death`
- Execution: Runs once when it is called
- Parents: `timer_main_20`
- Children: `disable_respawn`, `drop_player_heads`, `respawn_player`

### horse_frost_walker
- Applies Frost Walker effect to horses.
- Location: `uhc:util/horse_frost_walker`
- Execution: Repeats every tick
- Parents: `timer_main_1`
- Children: -

### initialize
- Sets the game rules, and makes the scoreboard, teams, bossbars and spawn platform. Run it once in a new world.
- Location: `uhc:init/initialize`
- Execution: Runs once when it is called
- Parents: -
- Children: -

### initialize_control_point
- Opens the first control point and shows both control points on the locator bar.
- Location: `uhc:control_point/initialize_control_point`
- Execution: Runs once when it is called
- Parents: `timer_main_1`
- Children: `timer_control_point_20`

### initiate_deathmatch
- Schedules deathmatch related functions.
- Location: `uhc:game_end/initiate_deathmatch`
- Execution: Runs once when it is called
- Parents: `victory`
- Children: `death_match`, `timer_minute_i`

### into_calls
- Teleport all players for the start of the game.
- Location: `uhc:startup/into_calls`
- Execution: Runs once when it is called
- Parents: `developer_potion_control`
- Children: -

### join_team
- Make custom team during the game.
- Location: `uhc:team_creation/join_team`
- Execution: Runs once when it is called
- Note: Only exists with `GameOptions.TEAM_CREATION_IN_GAME`
- Parents: `update_player_distance`
- Children: -

### load
- Shows in the server log that the datapack has been loaded.
- Location: `uhc:init/load`
- Execution: Runs once when it is called
- Parents: -
- Children: -

### locate_teammate
- Create particle effect to find closest team mate while holding the team mate tracker.
- Location: `uhc:util/locate_teammate`
- Execution: Repeats every tick
- Parents: `timer_main_1`
- Children: -

### messages_eternal_day
- Eternal day enabled message
- Location: `uhc:display/messages_eternal_day`
- Execution: Runs once when it is called
- Parents: `messages_schedule_single`
- Children: -

### messages_pvp
- PVP disabled message
- Location: `uhc:display/messages_pvp`
- Execution: Runs once when it is called
- Parents: `messages_schedule_single`
- Children: -

### messages_schedule_single
- Combination function for all single send messages
- Location: `uhc:display/messages_schedule_single`
- Execution: Runs once when it is called
- Parents: `game_starter`
- Children: `messages_eternal_day`, `messages_pvp`

### perk_i
- Give perk `i` to teams who have accumulated enough CP score.
- Location: `uhc:control_point/perks/perk_i`
- Execution: Runs once when it is called
- Parents: `control_point_perks_check`
- Children: -

### predictions
- Teleport all players into the void for season predictions.
- Location: `uhc:startup/predictions`
- Execution: Runs once when it is called
- Parents: `developer_potion_control`
- Children: `predictions_loop`

### predictions_loop
- Check which team comes out as winner in the predictions.
- Location: `uhc:startup/predictions_loop`
- Execution: Repeats itself every tick
- Parents: `predictions`
- Children: -

### protect_beacon_i
- Replaces blocks above Control Point `i` with glass, so that they do not block the beacon beam.
- Location: `uhc:control_point/visuals/protect_beacon_i`
- Execution: Repeats every second
- Parents: `control_point_visuals_i`
- Children: -

### random_teams_i
- Randomly assigns players without a team to teams of `i` players (1-8).
- Location: `uhc:startup/teams/random_teams_i`
- Execution: Runs once when it is called
- Parents: -
- Children: -

### remove_banned_items
- Strips items that are not allowed in gameplay.
- Location: `uhc:util/remove_banned_items`
- Execution: Repeats every 5 ticks
- Parents: `timer_main_5`
- Children: -

### respawn_player
- Respawns player, remove death items, give team mate tools, reset health.
- Location: `uhc:death_handler/respawn_player`
- Execution: Runs once when it is called
- Parents: `handle_player_death`
- Children: -

### second_control_point
- Opens the second control point and announces it.
- Location: `uhc:control_point/spawn/second_control_point`
- Execution: Runs once when it is called
- Parents: `timer_control_point_20`
- Children: -

### spawn_control_points
- Spawns all control points into the game world and modifies the terrain to enable the beacon beam.
- Location: `uhc:control_point/spawn_control_points`
- Execution: Runs once when it is called
- Parents: `developer_mode`
- Children: -

### spread_players
- Spreads players/teams randomly across the map.
- Location: `uhc:startup/spread_players`
- Execution: Runs once when it is called
- Parents: `developer_potion_control`
- Children: -

### start_game
- Begins the match and all core timers.
- Location: `uhc:startup/start_game`
- Execution: Runs once when it is called
- Parents: `developer_potion_control`
- Children: `game_starter`

### start_potions
- Give player potions to activate the start of game functions.
- Location: `uhc:startup/start_potions`
- Execution: Runs once when it is called
- Parents: `developer_mode`
- Children: -

### survival_mode
- Set all gamerules to play mode.
- Location: `uhc:startup/survival_mode`
- Execution: Runs once when it is called
- Parents: `developer_potion_control`
- Children: `clear_enderchest`

### teams
- Puts players on the teams of the team generator. Only exists after you generate teams in the menu.
- Location: `uhc:startup/teams/teams`
- Execution: Runs once when it is called
- Parents: `developer_potion_control`
- Children: -

### teams_alive_check
- Checks if only a single team/player is alive.
- Location: `uhc:game_end/teams_alive_check`
- Execution: Repeats every 5 ticks
- Parents: `traitor_check`
- Children: `victory_message_i`, `victory_message_solo`

### teams_highscore_alive_check
- Check if a team/player/traitor has captured the Control Point.
- Location: `uhc:game_end/teams_highscore_alive_check`
- Execution: Runs once when it is called
- Parents: `control_point_captured`
- Children: `victory_message_i`, `victory_message_solo`, `victory_message_traitor`

### timer_control_point_20
- Timer for Control Point related functions with interval of 20 ticks
- Location: `uhc:control_point/timer_control_point_20`
- Execution: Repeats itself every second
- Parents: `initialize_control_point`
- Children: `control_point_captured`, `control_point_i`, `control_point_perks_check`, `control_point_team_score`, `second_control_point`

### timer_developer_20
- Timer for developer related functions with interval of 20 ticks
- Location: `uhc:startup/developer/timer_developer_20`
- Execution: Repeats itself every second
- Parents: `developer_mode`
- Children: `developer_potion_control`

### timer_main_1
- Timer for main functions with interval of 1 tick
- Location: `uhc:timer/timer_main_1`
- Execution: Repeats itself every tick
- Parents: `game_starter`
- Children: `drop_carepackages`, `horse_frost_walker`, `initialize_control_point`, `locate_teammate`, `traitor_handout`, `update_min_health`

### timer_main_20
- Timer for main functions with interval of 20 ticks
- Location: `uhc:timer/timer_main_20`
- Execution: Repeats itself every second
- Parents: `game_starter`
- Children: `check_iron_man`, `handle_player_death`, `update_mine_count`, `update_sidebar`, `wolf_updates`

### timer_main_5
- Timer for main functions with interval of 5 ticks
- Location: `uhc:timer/timer_main_5`
- Execution: Repeats itself every 5 ticks
- Parents: `game_starter`
- Children: `remove_banned_items`, `update_player_distance`

### timer_minute_i
- Announces that there are 1 or 2 minutes remaining.
- Location: `uhc:display/timer/timer_minute_i`
- Execution: Runs once when it is called
- Parents: `initiate_deathmatch`
- Children: -

### timer_traitor_20
- Timer for Traitor Faction functions with interval of 20 ticks
- Location: `uhc:traitor/timer_traitor_20`
- Execution: Repeats itself every second
- Parents: `traitor_handout`
- Children: `traitor_actionbar`

### timer_traitor_5
- Timer for Traitor Faction functions with interval of 5 ticks
- Location: `uhc:traitor/timer_traitor_5`
- Execution: Repeats itself every 5 ticks
- Parents: `traitor_handout`
- Children: `traitor_check`

### traitor_actionbar
- Shows the traitors who the other traitors are.
- Location: `uhc:traitor/traitor_actionbar`
- Execution: Repeats every second
- Parents: `timer_traitor_20`
- Children: -

### traitor_check
- Checks whether traitors and non-traitors are alive.
- Location: `uhc:traitor/traitor_check`
- Execution: Repeats every 5 ticks
- Parents: `timer_traitor_5`
- Children: `teams_alive_check`, `victory_message_traitor`

### traitor_handout
- Chooses the traitors.
- Location: `uhc:traitor/traitor_handout`
- Execution: Runs once when it is called
- Parents: `timer_main_1`
- Children: `timer_traitor_20`, `timer_traitor_5`

### update_min_health
- Updates the current minimum health of all players.
- Location: `uhc:util/update_min_health`
- Execution: Repeats every tick
- Parents: `timer_main_1`
- Children: -

### update_mine_count
- Tracks how many stone-like blocks have been mined.
- Location: `uhc:util/update_mine_count`
- Execution: Repeats every second
- Parents: `timer_main_20`
- Children: -

### update_player_distance
- Updates how far players are from a player trying to form a team.
- Location: `uhc:team_creation/update_player_distance`
- Execution: Runs once when it is called
- Note: Only exists with `GameOptions.TEAM_CREATION_IN_GAME`
- Parents: `timer_main_5`
- Children: `join_team`

### update_sidebar
- Updates sidebar scoreboard elements.
- Location: `uhc:util/update_sidebar`
- Execution: Repeats every second
- Parents: `timer_main_20`
- Children: -

### victory
- Triggers end-game victory logic.
- Location: `uhc:display/victory/victory`
- Execution: Runs once when it is called
- Parents: `victory_message_i`, `victory_message_solo`, `victory_message_traitor`
- Children: `announce_iron_man`, `initiate_deathmatch`

### victory_message_i
- Variants of different victory message displays.
- Location: `uhc:display/victory/victory_message_i`
- Execution: Runs once when it is called
- Parents: `teams_alive_check`, `teams_highscore_alive_check`
- Children: `victory`

### victory_message_solo
- Custom message for solo winner.
- Location: `uhc:display/victory/victory_message_solo`
- Execution: Runs once when it is called
- Note: Only exists with `GameOptions.TEAM_CREATION_IN_GAME`
- Parents: `teams_alive_check`, `teams_highscore_alive_check`
- Children: `victory`

### victory_message_traitor
- Displays win message if Traitor Faction wins.
- Location: `uhc:display/victory/victory_message_traitor`
- Execution: Runs once when it is called
- Parents: `teams_highscore_alive_check`, `traitor_check`
- Children: `victory`

### wolf_updates
- Update wolf parameters, such as collar color, base health, and baby elimination
- Location: `uhc:util/wolf_updates`
- Execution: Repeats every second
- Parents: `timer_main_20`
- Children: -
