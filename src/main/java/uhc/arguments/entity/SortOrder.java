package uhc.arguments.entity;

/**
 * The order in which a target selector picks entities.
 */
public enum SortOrder {
    ARBITRARY,
    FURTHEST,
    NEAREST,
    RANDOM;

    @Override
    public String toString() {
        return name().toLowerCase();
    }
}
