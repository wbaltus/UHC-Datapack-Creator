package uhc.functions.support;

import uhc.arguments.entity.Entity;
import uhc.arguments.entity.SelectorArgumentsBuilder;
import uhc.arguments.entity.TargetSelector;
import uhc.game.team.TeamData;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Entities.entity;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Entities.randomPlayer;
import static uhc.functions.support.Entities.self;
import static uhc.functions.support.Entities.team;

/**
 * Short names for the players and entities that are used most.
 * <p>Use {@link #args()} to describe them, for example {@code everyone(args().tag(EntityTag.TRAITOR))}.</p>
 */
public final class Entities {

    private Entities() {}

    /** @return an empty description, to which conditions can be added. */
    public static SelectorArgumentsBuilder args() {
        return SelectorArgumentsBuilder.create();
    }

    /** @return all players. */
    public static Entity everyone() {
        return Entity.ofSelector(TargetSelector.ALL_PLAYERS);
    }

    /** @return all players that match the description. */
    public static Entity everyone(SelectorArgumentsBuilder arguments) {
        return Entity.ofSelector(TargetSelector.ALL_PLAYERS, arguments);
    }

    /** @return the nearest player that matches the description. */
    public static Entity player(SelectorArgumentsBuilder arguments) {
        return Entity.ofSelector(TargetSelector.NEAREST_PLAYER, arguments);
    }

    /** @return a random player that matches the description. */
    public static Entity randomPlayer(SelectorArgumentsBuilder arguments) {
        return Entity.ofSelector(TargetSelector.RANDOM_PLAYER, arguments);
    }

    /** @return the nearest entity that matches the description. */
    public static Entity entity(SelectorArgumentsBuilder arguments) {
        return Entity.ofSelector(TargetSelector.NEAREST_ENTITY, arguments);
    }

    /** @return all entities that match the description. */
    public static Entity entities(SelectorArgumentsBuilder arguments) {
        return Entity.ofSelector(TargetSelector.ALL_ENTITIES, arguments);
    }

    /** @return the player or entity that runs the command. */
    public static Entity self() {
        return Entity.ofSelector(TargetSelector.SENDER);
    }

    /** @return the player or entity that runs the command, if it matches the description. */
    public static Entity self(SelectorArgumentsBuilder arguments) {
        return Entity.ofSelector(TargetSelector.SENDER, arguments);
    }

    /** @return all players on a team. */
    public static Entity team(TeamData team) {
        return everyone(args().team(team.name()));
    }
}
