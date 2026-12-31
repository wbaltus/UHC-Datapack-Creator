package uhc.game.control_points;

import uhc.core.Constants;

import java.util.List;

/**
 * The rules of the control points.
 */
public final class ControlPointConfig {

    private ControlPointConfig() {}

    /** Points per second for a team on the first and second control point. Its size is the amount of control points. */
    public static final List<Integer> ADD_RATES = List.of(2, 3);

    /** The amount of control points in a game. */
    public static final int AMOUNT = ADD_RATES.size();

    /** Points for one minute on the first control point. */
    public static final int SCORE_PER_MINUTE = Constants.minutesToSeconds(1) * ADD_RATES.get(0);

    /** Score with which a team wins. */
    public static final int MAX_SCORE = 20 * SCORE_PER_MINUTE;

    /** Score with which the second control point opens. */
    public static final int SECOND_POINT_SCORE = 6 * SCORE_PER_MINUTE;

    /** Distance from the beacon to the edge of a control point, in blocks. */
    public static final int RADIUS = 6;

    /** Highest block that is replaced by glass above a beacon. */
    public static final int BEAM_HEIGHT = 257;
}
