package uhc.core.rules;

/**
 * The size of the world and the number of care packages, which depend on the number of players.
 *
 * @param radius            the distance from the center to the border, in blocks.
 * @param carePackages      the number of care packages.
 * @param carePackageSpread the maximum distance between the center and a care package.
 */
public record WorldSize(int radius, int carePackages, int carePackageSpread) {

    public static WorldSize forPlayers(int players) {
        if (players <= 6) return new WorldSize(500, 200, 450);
        if (players <= 20) return new WorldSize(750, 200, 500);
        return new WorldSize(1000, 450, 750);
    }

    /** @return the minimum distance between teams at the start. */
    public int spreadDistance() {
        return radius * 3 / 10;
    }

    /** @return the maximum distance from the center at the start. */
    public int startRange() {
        return radius * 9 / 10;
    }

    /** @return the maximum distance from the center for a player that respawns without a teammate. */
    public int respawnRange() {
        return radius * 7 / 10;
    }
}
