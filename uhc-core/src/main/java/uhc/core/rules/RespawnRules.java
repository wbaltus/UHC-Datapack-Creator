package uhc.core.rules;

/** Decides whether a player that died comes back. It only has simple fields, so that it can be saved. */
public final class RespawnRules {

    private boolean disabled;

    /**
     * Registers a death.
     *
     * @param seconds the time since the start of the match.
     * @param killed  whether another player was the killer.
     * @param traitor whether the player was a traitor. They never come back.
     * @return whether the player respawns.
     */
    public boolean die(GameConfig config, int seconds, boolean killed, boolean traitor) {
        if (seconds >= config.respawnTime() && (killed || !config.respawnBeforeKills())) {
            disabled = true;
        }
        return !disabled && !traitor;
    }

    public boolean isDisabled() {
        return disabled;
    }

    /**
     * @param lowest the lowest health of all living players, from 1 to 20.
     * @return the health of a player that comes back, which is half of that.
     */
    public static int healthAfterRespawn(int lowest) {
        return (Math.clamp(lowest, 1, 20) + 1) / 2;
    }
}
