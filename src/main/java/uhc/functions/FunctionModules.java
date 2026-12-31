package uhc.functions;

import uhc.functions.care_packages.DropCarePackagesFunction;
import uhc.functions.control_point.ControlPointCapturedFunction;
import uhc.functions.control_point.ControlPointFunction;
import uhc.functions.control_point.ControlPointMessagesFunction;
import uhc.functions.control_point.ControlPointRecordsFunction;
import uhc.functions.control_point.ControlPointScoreFunction;
import uhc.functions.control_point.ControlPointTimerFunction;
import uhc.functions.control_point.ControlPointVisualsFunction;
import uhc.functions.control_point.InitializeControlPointFunction;
import uhc.functions.control_point.PerkFunction;
import uhc.functions.control_point.PerksCheckFunction;
import uhc.functions.control_point.ProtectBeaconFunction;
import uhc.functions.control_point.SecondControlPointFunction;
import uhc.functions.control_point.SpawnControlPointsFunction;
import uhc.functions.control_point.TeamScoreFunction;
import uhc.functions.display.AnnounceIronManFunction;
import uhc.functions.display.CheckIronManFunction;
import uhc.functions.display.DisplayQuotesFunction;
import uhc.functions.display.DisplayRankFunction;
import uhc.functions.display.EternalDayFunction;
import uhc.functions.display.MinutesRemainingFunction;
import uhc.functions.display.PvpMessageFunction;
import uhc.functions.display.ScheduleMessagesFunction;
import uhc.functions.fun.BattleRoyaleFunction;
import uhc.functions.fun.EquipGearFunction;
import uhc.functions.fun.GodModeFunction;
import uhc.functions.game_end.DeathMatchFunction;
import uhc.functions.game_end.InitiateDeathMatchFunction;
import uhc.functions.game_end.SoloVictoryMessageFunction;
import uhc.functions.game_end.TeamsAliveCheckFunction;
import uhc.functions.game_end.TeamsHighscoreCheckFunction;
import uhc.functions.game_end.TraitorVictoryMessageFunction;
import uhc.functions.game_end.VictoryFunction;
import uhc.functions.game_end.VictoryMessageFunction;
import uhc.functions.init.InitializeFunction;
import uhc.functions.init.LoadFunction;
import uhc.functions.init.LoadTag;
import uhc.functions.player_death.DisableRespawnFunction;
import uhc.functions.player_death.DropHeadsFunction;
import uhc.functions.player_death.PlayerDeathFunction;
import uhc.functions.player_death.RespawnPlayerFunction;
import uhc.functions.startup.DeveloperModeFunction;
import uhc.functions.startup.DeveloperPotionControlFunction;
import uhc.functions.startup.DeveloperTimerFunction;
import uhc.functions.startup.GameStarterFunction;
import uhc.functions.startup.IntoCallsFunction;
import uhc.functions.startup.PredictionsFunction;
import uhc.functions.startup.PredictionsLoopFunction;
import uhc.functions.startup.RandomTeamsFunction;
import uhc.functions.startup.SpreadPlayersFunction;
import uhc.functions.startup.StartGameFunction;
import uhc.functions.startup.StartPotionsFunction;
import uhc.functions.startup.SurvivalModeFunction;
import uhc.functions.team_creation.JoinTeamFunction;
import uhc.functions.team_creation.UpdatePlayerDistanceFunction;
import uhc.functions.timer.ClearScheduleFunction;
import uhc.functions.timer.FiveTickTimerFunction;
import uhc.functions.timer.SecondTimerFunction;
import uhc.functions.timer.TickTimerFunction;
import uhc.functions.traitor.TraitorActionbarFunction;
import uhc.functions.traitor.TraitorCheckFunction;
import uhc.functions.traitor.TraitorFiveTickTimerFunction;
import uhc.functions.traitor.TraitorHandoutFunction;
import uhc.functions.traitor.TraitorSecondTimerFunction;
import uhc.functions.util.ClearEnderChestFunction;
import uhc.functions.util.DebugFunction;
import uhc.functions.util.HorseFrostWalkerFunction;
import uhc.functions.util.LocateTeammateFunction;
import uhc.functions.util.RemoveBannedItemsFunction;
import uhc.functions.util.UpdateMinHealthFunction;
import uhc.functions.util.UpdateMineCountFunction;
import uhc.functions.util.UpdateSidebarFunction;
import uhc.functions.util.WolfUpdatesFunction;
import uhc.game.GameOptions;
import uhc.game.control_points.ControlPointData;
import uhc.game.control_points.ControlPointRegistry;
import uhc.game.control_points.Perk;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;

import java.util.ArrayList;
import java.util.List;

/**
 * All parts of the datapack. This is the place to add a new function.
 */
public final class FunctionModules {

    private FunctionModules() {}

    /** @return the parts that are needed for the active {@link GameOptions}. */
    public static List<DatapackFunction> getActive() {
        final List<DatapackFunction> modules = new ArrayList<>();
        addStartup(modules);
        addGame(modules);
        addGameEnd(modules);
        addUtilities(modules);
        if (GameOptions.CARE_PACKAGES) {
            modules.add(new DropCarePackagesFunction());
        }
        if (GameOptions.CONTROL_POINTS) {
            addControlPoints(modules);
        }
        if (GameOptions.TRAITOR_FACTION) {
            addTraitors(modules);
        }
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            modules.add(new JoinTeamFunction());
            modules.add(new UpdatePlayerDistanceFunction());
            modules.add(new SoloVictoryMessageFunction());
        }
        return List.copyOf(modules);
    }

    /** Everything until the game begins. */
    private static void addStartup(List<DatapackFunction> modules) {
        modules.add(new LoadTag());
        modules.add(new LoadFunction());
        modules.add(new InitializeFunction());
        modules.add(new DeveloperModeFunction());
        modules.add(new StartPotionsFunction());
        modules.add(new DeveloperPotionControlFunction());
        modules.add(new DeveloperTimerFunction());
        for (int teamSize = 1; teamSize <= RandomTeamsFunction.MAX_TEAM_SIZE; teamSize++) {
            modules.add(new RandomTeamsFunction(teamSize));
        }
        modules.add(new PredictionsFunction());
        modules.add(new PredictionsLoopFunction());
        modules.add(new IntoCallsFunction());
        modules.add(new SpreadPlayersFunction());
        modules.add(new SurvivalModeFunction());
        modules.add(new StartGameFunction());
        modules.add(new GameStarterFunction());
    }

    /** Timers, messages and the death of players. */
    private static void addGame(List<DatapackFunction> modules) {
        modules.add(new TickTimerFunction());
        modules.add(new FiveTickTimerFunction());
        modules.add(new SecondTimerFunction());
        modules.add(new ClearScheduleFunction());

        modules.add(new DisplayRankFunction());
        modules.add(new DisplayQuotesFunction());
        modules.add(new ScheduleMessagesFunction());
        modules.add(new PvpMessageFunction());
        if (GameOptions.ETERNAL_DAY) {
            modules.add(new EternalDayFunction());
        }
        modules.add(new CheckIronManFunction());
        modules.add(new AnnounceIronManFunction());

        modules.add(new PlayerDeathFunction());
        modules.add(new DropHeadsFunction());
        modules.add(new RespawnPlayerFunction());
        modules.add(new DisableRespawnFunction());
    }

    private static void addGameEnd(List<DatapackFunction> modules) {
        modules.add(new TeamsAliveCheckFunction());
        for (TeamData team : TeamRegistry.ALL) {
            modules.add(new VictoryMessageFunction(team));
        }
        modules.add(new VictoryFunction());
        modules.add(new InitiateDeathMatchFunction());
        modules.add(new MinutesRemainingFunction(2));
        modules.add(new MinutesRemainingFunction(1));
        modules.add(new DeathMatchFunction());
    }

    private static void addUtilities(List<DatapackFunction> modules) {
        modules.add(new ClearEnderChestFunction());
        modules.add(new HorseFrostWalkerFunction());
        modules.add(new UpdateSidebarFunction());
        modules.add(new UpdateMineCountFunction());
        modules.add(new UpdateMinHealthFunction());
        modules.add(new RemoveBannedItemsFunction());
        modules.add(new LocateTeammateFunction());
        modules.add(new WolfUpdatesFunction());
        modules.add(new DebugFunction(true));
        modules.add(new DebugFunction(false));

        modules.add(new EquipGearFunction());
        modules.add(new GodModeFunction());
        modules.add(new BattleRoyaleFunction());
    }

    private static void addControlPoints(List<DatapackFunction> modules) {
        modules.add(new ControlPointTimerFunction());
        modules.add(new SpawnControlPointsFunction());
        modules.add(new InitializeControlPointFunction());
        modules.add(new SecondControlPointFunction());
        modules.add(new ControlPointCapturedFunction());
        modules.add(new TeamScoreFunction());
        for (ControlPointData controlPoint : ControlPointRegistry.getActivePoints()) {
            modules.add(new ControlPointFunction(controlPoint));
            modules.add(new ControlPointScoreFunction(controlPoint));
            modules.add(new ControlPointMessagesFunction(controlPoint));
            modules.add(new ControlPointRecordsFunction(controlPoint));
            modules.add(new ControlPointVisualsFunction(controlPoint));
            modules.add(new ProtectBeaconFunction(controlPoint));
        }
        modules.add(new PerksCheckFunction());
        for (Perk perk : Perk.ALL) {
            modules.add(new PerkFunction(perk));
        }
        modules.add(new TeamsHighscoreCheckFunction());
    }

    private static void addTraitors(List<DatapackFunction> modules) {
        modules.add(new TraitorHandoutFunction());
        modules.add(new TraitorFiveTickTimerFunction());
        modules.add(new TraitorSecondTimerFunction());
        modules.add(new TraitorActionbarFunction());
        modules.add(new TraitorCheckFunction());
        modules.add(new TraitorVictoryMessageFunction());
    }
}
