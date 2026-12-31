package uhc.game.world;

import uhc.arguments.block.BlockPos;
import uhc.arguments.block.ColumnPos;
import uhc.arguments.coordinate.Vec2;

/**
 * The size of the world and the places that are the same in every game.
 */
public final class WorldData {

    private WorldData() {}

    /** Lowest block of the world. */
    public static final int WORLD_BOTTOM = -64;

    /** The chunk that is always loaded, because it contains the admin entity. */
    public static final ColumnPos SPAWN_COLUMN = ColumnPos.absolute(0, 0);

    /** The place of the admin entity. */
    public static final BlockPos SPAWN_BOTTOM = BlockPos.absolute(0, WORLD_BOTTOM, 0);

    /** The center of the world for commands that spread entities. */
    public static final Vec2 CENTER = Vec2.absolute(0, 0);

    private static Integer worldRadius;

    /** Sets the size of the world for the number of players. */
    public static void calculateWorldSize(int players) {
        if (players < 1) {
            throw new IllegalArgumentException("World Error: At least one player has to participate.");
        }
        if (players <= 6) {
            worldRadius = 500;
        } else if (players <= 20) {
            worldRadius = 750;
        } else {
            worldRadius = 1000;
        }
    }

    /** @return the distance from the center to the border. */
    public static int getWorldRadius() {
        if (worldRadius == null) {
            throw new IllegalStateException("World Error: The world size has not been calculated yet.");
        }
        return worldRadius;
    }

    /** @return the minimum distance between teams when the game starts. */
    public static int getSpreadDistance() {
        return getWorldRadius() * 3 / 10;
    }

    /** @return the maximum distance from the center when the game starts. */
    public static int getSpreadRange() {
        return getWorldRadius() * 9 / 10;
    }

    /** @return the maximum distance from the center when a player respawns without a teammate. */
    public static int getRespawnRange() {
        return getWorldRadius() * 7 / 10;
    }

    public static int getWorldDiameter() {
        return 2 * getWorldRadius();
    }
}
