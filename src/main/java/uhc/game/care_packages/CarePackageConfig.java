package uhc.game.care_packages;

/**
 * The amount of care packages and the area in which they land.
 *
 * @param amount the number of care packages.
 * @param spread the maximum distance from the center of the world, in blocks.
 */
public record CarePackageConfig(int amount, int spread) {

    /** Height from which the care packages fall. */
    public static final int DROP_HEIGHT = 300;

    /** Minimum distance between two care packages, in blocks. */
    public static final int MIN_DISTANCE = 10;

    /** @return the settings that fit the number of players. */
    public static CarePackageConfig forPlayers(int players) {
        if (players <= 6) {
            return new CarePackageConfig(200, 450);
        }
        if (players <= 20) {
            return new CarePackageConfig(200, 500);
        }
        return new CarePackageConfig(450, 750);
    }
}
