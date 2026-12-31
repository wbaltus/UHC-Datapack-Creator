package uhc.game.control_points;

import uhc.arguments.entity.Entity;
import uhc.arguments.entity.TargetSelector;
import uhc.command.MinecraftCommand;
import uhc.command.commands.AttributeCommand;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.resource.attribute.AttributeId;
import uhc.resource.effect.EffectId;
import uhc.resource.sound.SoundId;

import java.util.List;
import java.util.function.Function;

/**
 * A reward for a team that reaches a control point score.
 *
 * @param id     the number of the perk, starting at 1.
 * @param score  the score that is needed.
 * @param sound  the sound that everybody hears.
 * @param reward creates the command that gives the reward to the players.
 */
public record Perk(int id, int score, SoundId sound, Function<Entity, MinecraftCommand> reward) {

    /** Long enough to last the entire game, in seconds. */
    private static final int ENTIRE_GAME = 999999;

    private static final double SMALL_SCALE = 0.8;

    /** All perks, ordered by score. */
    public static final List<Perk> ALL = List.of(
            new Perk(1, 3 * ControlPointConfig.SCORE_PER_MINUTE, SoundId.BASALT, effect(EffectId.SPEED, 0)),
            new Perk(2, 6 * ControlPointConfig.SCORE_PER_MINUTE, SoundId.CRIMSON, Perk::shrink),
            new Perk(3, 12 * ControlPointConfig.SCORE_PER_MINUTE, SoundId.WARPED, effect(EffectId.HASTE, 2)),
            new Perk(4, 15 * ControlPointConfig.SCORE_PER_MINUTE, SoundId.WITHER, effect(EffectId.ABSORPTION, 1)));

    private static Function<Entity, MinecraftCommand> effect(EffectId effect, int amplifier) {
        return players -> EffectCommand.give(players, effect, ENTIRE_GAME, amplifier, false);
    }

    private static MinecraftCommand shrink(Entity players) {
        return ExecuteCommand.create()
                .as(players)
                .run(AttributeCommand.setBase(Entity.ofSelector(TargetSelector.SENDER), AttributeId.SCALE, SMALL_SCALE));
    }
}
