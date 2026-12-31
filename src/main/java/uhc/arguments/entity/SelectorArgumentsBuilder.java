package uhc.arguments.entity;

import uhc.arguments.block.BlockPos;
import uhc.arguments.coordinate.AbsoluteCoordinate;
import uhc.arguments.coordinate.Coordinate;
import uhc.game.team.TeamData;
import uhc.score.Range;
import uhc.data.nbt.BuildableNBT;
import uhc.data.nbt.tags.CompoundTag;
import uhc.data.nbt.util.TagConverter;
import uhc.resource.tag.EntityTag;
import uhc.resource.entity.EntityId;
import uhc.resource.gameplay.GameModeId;
import uhc.score.ScoreboardObjectiveId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Objects;

/**
 * 🎯 **Target Selector Argument Builder**
 * <p>
 * A fluent, type-safe builder designed to construct the argument block of a Minecraft
 * target selector (e.g., the part inside {@code @a[...]}).
 * </p>
 * <p>
 * <b>Strict Validation Policy:</b> This builder does not provide default values or
 * fallbacks. If an invalid range, null resource, or empty string is provided, the
 * builder will immediately throw an exception to prevent malformed command execution.
 * </p>
 */
public class SelectorArgumentsBuilder {

    // --- 📂 Internal State ---

    /** * A collection of formatted "key=value" strings ready for joining.
     * Arguments are stored in the order they are added.
     */
    private final List<String> arguments = new ArrayList<>();

    /** All scores together, because Minecraft allows the {@code scores} argument only once. */
    private final Map<ScoreboardObjectiveId, Range> requiredScores = new LinkedHashMap<>();

    // --- 🏗️ Constructors & Factories ---

    /** * Private constructor to enforce usage of the {@link #create()} factory method.
     */
    private SelectorArgumentsBuilder() {}

    /**
     * Creates a new, empty instance of the SelectorArgumentsBuilder.
     * @return A fresh builder instance.
     */
    public static SelectorArgumentsBuilder create() {
        return new SelectorArgumentsBuilder();
    }

    // --- 👤 Identity & Name Arguments ---

    /**
     * Filters entities by their exact display name.
     * @param name The literal name to target.
     * @return This builder instance for chaining.
     * @throws IllegalArgumentException if the name is null or blank.
     */
    public SelectorArgumentsBuilder name(String name) {
        return name(name, false);
    }

    /**
     * Filters or excludes entities based on their exact display name.
     * @param name The name string.
     * @param not  If true, prepends '!' to exclude entities with this name.
     * @return This builder instance for chaining.
     * @throws IllegalArgumentException if the name is null or blank.
     */
    public SelectorArgumentsBuilder name(String name, boolean not) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Selector Error: Entity name filter cannot be null or blank.");
        }
        try {
            String prefix = not ? "!" : "";
            this.arguments.add("name=" + prefix + name.trim());
            return this;
        } catch (Exception e) {
            throw new RuntimeException("Selector Error: Critical failure appending name argument.", e);
        }
    }

    // --- 🔢 Numerical & Core Arguments ---

    /**
     * Sets the 'limit' argument to restrict the number of entities selected.
     * @param limit Maximum entity count. Must be 1 or higher.
     * @return This builder instance for chaining.
     * @throws IllegalArgumentException if limit is less than 1.
     */
    public SelectorArgumentsBuilder limit(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("Selector Error: 'limit' must be at least 1 (received: " + limit + ").");
        }
        this.arguments.add("limit=" + limit);
        return this;
    }

    /**
     * Filters entities by distance.
     * @param range The allowed distances; must not be null.
     * @return This builder instance for chaining.
     */
    public SelectorArgumentsBuilder distance(Range range) {
        return range("distance", range);
    }

    /**
     * Sets a minimum distance. A small value excludes the entity that runs the command.
     * @param minimum The minimum distance in blocks. Must be positive.
     * @return This builder instance for chaining.
     * @throws IllegalArgumentException if the distance is not a positive number.
     */
    public SelectorArgumentsBuilder minDistance(double minimum) {
        if (!(minimum > 0) || Double.isInfinite(minimum)) {
            throw new IllegalArgumentException("Selector Error: The minimum distance must be positive (received: " + minimum + ").");
        }
        this.arguments.add("distance=" + minimum + "..");
        return this;
    }

    /**
     * Sets a maximum distance limit (formats as "..range").
     * @param range Maximum distance (radius). Must be non-negative.
     * @return This builder instance for chaining.
     * @throws IllegalArgumentException if range is negative.
     */
    public SelectorArgumentsBuilder distance(int range) {
        if (range < 0) {
            throw new IllegalArgumentException("Selector Error: Distance radius cannot be negative.");
        }
        this.arguments.add("distance=.." + range);
        return this;
    }

    /**
     * Filters players by their experience level.
     * @param range The allowed levels; must not be null.
     * @return This builder instance for chaining.
     */
    public SelectorArgumentsBuilder level(Range range) {
        return range("level", range);
    }

    private SelectorArgumentsBuilder range(String argument, Range range) {
        Objects.requireNonNull(range, "Selector Error: The range of '" + argument + "' cannot be null.");
        this.arguments.add(argument + "=" + range);
        return this;
    }

    // --- 📍 Spatial & Volume Arguments ---

    /**
     * Sets the corner where the selection box starts.
     * @param corner The position. Selectors do not accept relative coordinates like {@code ~5}.
     * @return This builder instance for chaining.
     * @throws IllegalArgumentException if a coordinate is not absolute.
     */
    public SelectorArgumentsBuilder origin(BlockPos corner) {
        Objects.requireNonNull(corner, "Selector Error: The origin cannot be null.");
        return coordinate("x", corner.getX()).coordinate("y", corner.getY()).coordinate("z", corner.getZ());
    }

    private SelectorArgumentsBuilder coordinate(String axis, Coordinate coordinate) {
        if (!(coordinate instanceof AbsoluteCoordinate)) {
            throw new IllegalArgumentException("Selector Error: '" + axis + "' needs an absolute coordinate (received: " + coordinate + ").");
        }
        this.arguments.add(axis + "=" + coordinate.format());
        return this;
    }

    /** Sets the selection box width (delta X). */
    public SelectorArgumentsBuilder dx(double dx) {
        this.arguments.add("dx=" + dx);
        return this;
    }

    /** Sets the selection box height (delta Y). */
    public SelectorArgumentsBuilder dy(double dy) {
        this.arguments.add("dy=" + dy);
        return this;
    }

    /** Sets the selection box depth (delta Z). */
    public SelectorArgumentsBuilder dz(double dz) {
        this.arguments.add("dz=" + dz);
        return this;
    }

    /** Filters entities by how far they look up or down, from -90 (up) to 90 (down). */
    public SelectorArgumentsBuilder xRotation(Range range) {
        return range("x_rotation", range);
    }

    /** Filters entities by the direction in which they look, from -180 to 180 (north). */
    public SelectorArgumentsBuilder yRotation(Range range) {
        return range("y_rotation", range);
    }

    // --- 🏷️ Registry & Identity Arguments ---

    /** Filters by entity type (e.g., minecraft:zombie). */
    public SelectorArgumentsBuilder type(EntityId type) {
        return type(type, false);
    }

    /** * Filters or excludes entities by type.
     * @param type The {@link EntityId} (non-null).
     * @param not  True to exclude the type.
     * @return This builder instance for chaining.
     */
    public SelectorArgumentsBuilder type(EntityId type, Boolean not) {
        Objects.requireNonNull(type, "Selector Error: EntityId cannot be null.");
        String prefix = (not != null && not) ? "!" : "";
        this.arguments.add("type=" + prefix + type.getResourceLocation());
        return this;
    }

    /** Filters entities containing the specified scoreboard tag. */
    public SelectorArgumentsBuilder tag(EntityTag tag) {
        return tag(tag, false);
    }

    /** * Filters or excludes entities based on scoreboard tags.
     * @param tag The {@link EntityTag} (non-null).
     * @param not True to exclude the tag.
     * @return This builder instance for chaining.
     */
    public SelectorArgumentsBuilder tag(EntityTag tag, Boolean not) {
        Objects.requireNonNull(tag, "Selector Error: EntityTag cannot be null.");
        String prefix = (not != null && not) ? "!" : "";
        this.arguments.add("tag=" + prefix + tag.toString());
        return this;
    }

    /** Filters players by gamemode. */
    public SelectorArgumentsBuilder gamemode(GameModeId gamemode) {
        return gamemode(gamemode, false);
    }

    /** * Filters or excludes players based on gamemode.
     * @param gamemode The {@link GameModeId} (non-null).
     * @param not      True to exclude the gamemode.
     * @return This builder instance for chaining.
     */
    public SelectorArgumentsBuilder gamemode(GameModeId gamemode, boolean not) {
        Objects.requireNonNull(gamemode, "Selector Error: GamemodeId cannot be null.");
        String prefix = not ? "!" : "";
        this.arguments.add("gamemode=" + prefix + gamemode.name().toLowerCase());
        return this;
    }

    // --- 👥 Team & Score Arguments ---

    /** Matches players and entities that are not on a team. */
    public SelectorArgumentsBuilder withoutTeam() {
        this.arguments.add("team=");
        return this;
    }

    /** Matches players and entities that are on a team, no matter which one. */
    public SelectorArgumentsBuilder withTeam() {
        this.arguments.add("team=!");
        return this;
    }

    /** Filters for a specific team. */
    public SelectorArgumentsBuilder team(TeamData team) {
        return team(team, false);
    }

    /**
     * Filters or excludes entities from a specific team.
     * @param team The team; must not be null.
     * @param not  True to exclude the team.
     */
    public SelectorArgumentsBuilder team(TeamData team, boolean not) {
        Objects.requireNonNull(team, "Selector Error: The team cannot be null.");
        this.arguments.add("team=" + (not ? "!" : "") + team.name());
        return this;
    }

    /** Matches one score with an exact value. */
    public SelectorArgumentsBuilder score(ScoreboardObjectiveId objective, int value) {
        return score(objective, Range.exact(value));
    }

    /** Matches one score with a range of values. Can be used more than once. */
    public SelectorArgumentsBuilder score(ScoreboardObjectiveId objective, Range range) {
        Objects.requireNonNull(objective, "Selector Error: The objective cannot be null.");
        Objects.requireNonNull(range, "Selector Error: The range of a score cannot be null.");
        requiredScores.put(objective, range);
        arguments.removeIf(argument -> argument.startsWith("scores={"));
        arguments.add(requiredScores.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(",", "scores={", "}")));
        return this;
    }

    // --- 📦 Technical Arguments ---

    /** * Filters entities by matching NBT data.
     * @param nbt The {@link BuildableNBT} data.
     */
    public SelectorArgumentsBuilder nbt(BuildableNBT nbt) {
        return nbt(nbt, false);
    }

    /** * Filters or excludes entities by matching NBT data.
     * @param nbt The {@link BuildableNBT} data.
     * @param not True to exclude matches.
     */
    public SelectorArgumentsBuilder nbt(BuildableNBT nbt, boolean not) {
        Objects.requireNonNull(nbt, "Selector Error: BuildableNBT cannot be null.");
        try {
            CompoundTag tag = nbt.build();
            String prefix = not ? "!" : "";
            this.arguments.add("nbt=" + prefix + TagConverter.toJson(tag));
            return this;
        } catch (Exception e) {
            throw new RuntimeException("Selector Error: Critical failure during NBT serialization.", e);
        }
    }

    // --- 🚀 Terminal Method ---

    /**
     * Finalizes the building process and wraps arguments in square brackets.
     * @return A formatted argument string (e.g., "[type=zombie,limit=1]") or empty if no arguments exist.
     */
    public String build() {
        if (arguments.isEmpty()) return "";
        return "[" + String.join(",", arguments) + "]";
    }

    /** Sets the order in which entities are picked when a limit is used. */
    public SelectorArgumentsBuilder sort(SortOrder order) {
        Objects.requireNonNull(order, "Selector Error: SortOrder cannot be null.");
        this.arguments.add("sort=" + order);
        return this;
    }
}
