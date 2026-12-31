package uhc.functions.player_death;

import uhc.arguments.coordinate.Vec3;
import uhc.arguments.entity.Entity;
import uhc.arguments.entity.SelectorArgumentsBuilder;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.GameModeCommand;
import uhc.command.commands.PlaySoundCommand;
import uhc.command.commands.ScoreboardCommand;
import uhc.command.commands.TagCommand;
import uhc.command.commands.TellrawCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.game.GameOptions;
import uhc.game.GameRules;
import uhc.resource.color.TextColor;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.sound.SoundId;
import uhc.resource.sound.SoundSource;
import uhc.resource.tag.EntityTag;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;
import uhc.text.TextComponent;

import static uhc.core.Constants.admin;
import static uhc.core.Constants.minutesToTicks;
import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entity;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Messages.banner;
import static uhc.functions.support.Messages.text;

/**
 * Handles the death of a player.
 */
public class PlayerDeathFunction extends GeneratedFunction {

    public PlayerDeathFunction() {
        super(FunctionPath.HANDLE_PLAYER_DEATH, "Player Death");
    }

    @Override
    protected void build(Function function) {
        function.addLine(PlaySoundCommand.create(SoundId.THUNDER)
                .source(SoundSource.MASTER)
                .targets(everyone())
                .pos(Vec3.relative(0, 50, 0))
                .volume(100));
        function.addLine(GameModeCommand.of(GameModeId.SPECTATOR, everyone(dead().gamemode(GameModeId.SPECTATOR, true))));
        function.addLine(ScoreboardCommand.setScore(admin, ScoreboardObjectiveId.MIN_HEALTH, 20));

        prepareRespawn(function);
        if (GameOptions.TRAITOR_FACTION) {
            function.addComment("Announce the death of a traitor");
            function.addLine(ExecuteCommand.create()
                    .ifEntity(player(dead().tag(EntityTag.TRAITOR)))
                    .run(banner(
                            new TextComponent[]{text("A TRAITOR HAS BEEN ELIMINATED", TextColor.RED)},
                            new TextComponent[]{text("WELL DONE", TextColor.GOLD)})));
        }
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            markKiller(function);
        }
        function.addLine(ScoreboardCommand.reset(player(dead()), ScoreboardObjectiveId.DEATHS));
    }

    private static SelectorArgumentsBuilder dead() {
        return args().score(ScoreboardObjectiveId.DEATHS, 1);
    }

    private void prepareRespawn(Function function) {
        function.addComment("Drop the head, and respawn if that is still allowed");
        final Entity respawnDisabled = entity(args().tag(EntityTag.RESPAWN_DISABLED));
        final SelectorArgumentsBuilder respawning = GameOptions.TRAITOR_FACTION
                ? dead().tag(EntityTag.TRAITOR, true)
                : dead();
        function.addLine(ExecuteCommand.create().unlessEntity(respawnDisabled)
                .run(TagCommand.add(player(respawning), EntityTag.RESPAWN)));
        function.addLine(call(FunctionPath.DROP_PLAYER_HEADS));

        if (GameOptions.RESPAWN_BEFORE_KILLS) {
            final Entity pvpAllowed = entity(args().score(ScoreboardObjectiveId.GAME_TIME,
                    Range.min(minutesToTicks(GameRules.RESPAWN_MINUTES))));
            final Entity killer = player(args().score(ScoreboardObjectiveId.KILLS, Range.min(1)));
            function.addLine(ExecuteCommand.create().unlessEntity(respawnDisabled).ifEntity(pvpAllowed).ifEntity(killer)
                    .run(call(FunctionPath.DISABLE_RESPAWN)));
            function.addLine(ExecuteCommand.create().unlessEntity(pvpAllowed)
                    .run(ScoreboardCommand.setScore(killer, ScoreboardObjectiveId.KILLS, 0)));
        }
        function.addLine(ExecuteCommand.create().unlessEntity(respawnDisabled)
                .run(callAfterTicks(FunctionPath.RESPAWN_PLAYER, 5)));
    }

    /** A player without a team that kills another one can no longer form a team. */
    private void markKiller(Function function) {
        function.addComment("Remember who killed a player without a team");
        final Entity killer = player(args().withoutTeam().score(ScoreboardObjectiveId.TEMP_KILLS, 1));
        final Entity victim = player(dead().withoutTeam());
        function.addLine(ExecuteCommand.create().ifEntity(killer).ifEntity(victim)
                .unlessScore(killer, ScoreboardObjectiveId.IS_KILLER, Range.exact(1))
                .run(TellrawCommand.create(killer, text("Looks like you do not want a teammate.", TextColor.RED).bold(true))));
        function.addLine(ExecuteCommand.create().ifEntity(killer).ifEntity(victim)
                .run(ScoreboardCommand.setScore(killer, ScoreboardObjectiveId.IS_KILLER, 1)));
        function.addLine(ScoreboardCommand.reset(player(args().score(ScoreboardObjectiveId.TEMP_KILLS, 1)), ScoreboardObjectiveId.TEMP_KILLS));
    }
}
