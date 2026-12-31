package uhc.game;

/**
 * Switches for the optional parts of the UHC.
 * Change a value here and re-run the program to generate a datapack with or without that part.
 */
public final class GameOptions {

    private GameOptions() {}

    /** Install the plugins that allow players to join with other Minecraft versions. */
    public static final boolean OTHER_VERSIONS = true;

    /** Install the plugins that help to find performance issues and pre-generate the world. */
    public static final boolean DEBUG = true;

    /** Allow bots to join, which requires the server to run in offline mode. */
    public static final boolean BOTS = false;

    /** Install the proximity voice chat plugin. */
    public static final boolean PROXIMITY_CHAT = true;

    /** Drop chests with loot during the game. */
    public static final boolean CARE_PACKAGES = true;

    /** Add control points that give perks and can win the game. */
    public static final boolean CONTROL_POINTS = true;

    /** Assign traitors during the game. */
    public static final boolean TRAITOR_FACTION = true;

    /** How the traitors are chosen. */
    public static final TraitorMode TRAITOR_MODE = TraitorMode.FIRST_TWO_TEAMS;

    /** Stop the daylight cycle after the first night. */
    public static final boolean ETERNAL_DAY = true;

    /** Everybody starts alone and forms a team during the game. */
    public static final boolean TEAM_CREATION_IN_GAME = false;

    /** Players respawn until the first kill, instead of only during the first 20 minutes. */
    public static final boolean RESPAWN_BEFORE_KILLS = true;
}
