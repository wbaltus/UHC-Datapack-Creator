package uhc.game;

/**
 * Times and limits of the game.
 */
public final class GameRules {

    private GameRules() {}

    /** Minutes until PvP is announced as not allowed. */
    public static final int PVP_MESSAGE_MINUTES = 5;

    /** Minutes until the first night is over and it stays day. */
    public static final int ETERNAL_DAY_MINUTES = 20;

    /** Minutes in which players respawn, if that does not depend on kills. */
    public static final int RESPAWN_MINUTES = 20;

    /** Minutes until the care packages drop. */
    public static final int CARE_PACKAGE_MINUTES = 20;

    /** Minutes until the first control point opens. */
    public static final int CONTROL_POINT_MINUTES = 30;

    /** Minutes until the traitors are chosen. */
    public static final int TRAITOR_MINUTES = 40;

    /** Minutes between two quotes. */
    public static final int QUOTE_MINUTES = 7;

    /** The damage that an iron man may have taken, in tenths of half a heart. */
    public static final int IRON_MAN_MAX_DAMAGE = 9;

    /** The distance within which players can form a team during the game, in blocks. */
    public static final int JOIN_DISTANCE = 10;
}
