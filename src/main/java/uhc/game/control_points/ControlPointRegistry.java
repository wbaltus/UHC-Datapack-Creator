package uhc.game.control_points;

import uhc.data.files.CommunityFiles.ControlPointLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * The control points of the current session.
 * <p>All locations are built in the world, but only the first {@link ControlPointConfig#AMOUNT} of a
 * shuffled list are used in the game. They have the IDs 1 and 2.</p>
 */
public final class ControlPointRegistry {

    /** Set {@code -Duhc.seed=<number>} to choose the same control points every run. */
    private static final String SEED_PROPERTY = "uhc.seed";

    private static List<ControlPointData> controlPoints = List.of();

    private ControlPointRegistry() {}

    /** Replaces the control points and chooses which of them are used. */
    public static void load(List<ControlPointLocation> locations) {
        Objects.requireNonNull(locations, "Control Point Error: The locations cannot be null.");
        if (locations.size() < ControlPointConfig.AMOUNT) {
            throw new IllegalArgumentException("Control Point Error: " + ControlPointConfig.AMOUNT
                    + " control points are needed, but only " + locations.size() + " are available.");
        }

        final List<ControlPointLocation> shuffled = new ArrayList<>(locations);
        final Long seed = Long.getLong(SEED_PROPERTY);
        Collections.shuffle(shuffled, seed == null ? new Random() : new Random(seed));

        final List<ControlPointData> result = new ArrayList<>();
        for (int i = 0; i < shuffled.size(); i++) {
            final int rate = i < ControlPointConfig.AMOUNT ? ControlPointConfig.ADD_RATES.get(i) : 0;
            result.add(new ControlPointData(i + 1, ControlPointConfig.MAX_SCORE, rate, shuffled.get(i).pos(), shuffled.get(i).biome()));
        }
        controlPoints = List.copyOf(result);
    }

    /** @return the control points that are used in the game. */
    public static List<ControlPointData> getActivePoints() {
        return getAll().subList(0, ControlPointConfig.AMOUNT);
    }

    /** @return all control points that are built in the world. */
    public static List<ControlPointData> getAll() {
        if (controlPoints.isEmpty()) {
            throw new IllegalStateException("Control Point Error: The control points have not been loaded yet.");
        }
        return controlPoints;
    }
}
