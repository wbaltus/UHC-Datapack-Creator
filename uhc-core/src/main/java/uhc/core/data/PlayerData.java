package uhc.core.data;

/**
 * A known player.
 *
 * @param id            the number that never changes.
 * @param name          the Minecraft username.
 * @param rank          the rank, which is used to choose the traitors.
 * @param lastTraitor   the last season in which the player was a traitor, or 0.
 * @param participating whether the player takes part in the coming season.
 */
public record PlayerData(int id, String name, int rank, double lastTraitor, boolean participating) {

    public PlayerData {
        if (id < 0) throw new IllegalArgumentException("The identifier cannot be negative.");
        if (name.isBlank()) throw new IllegalArgumentException("The name cannot be empty.");
        if (rank < 0) throw new IllegalArgumentException("The rank cannot be negative.");
    }
}
