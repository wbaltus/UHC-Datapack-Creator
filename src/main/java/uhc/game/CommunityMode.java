package uhc.game;

/**
 * The communities a UHC can be generated for.
 * The number of a community in the menu is its position in this list.
 */
public enum CommunityMode {
    DIORITE,
    URE,
    KINJIN;

    /** @return the name of the folder in {@code Files} with the data of this community. */
    public String getFolder() {
        return name();
    }

    /**
     * @param number the number used in the menu.
     * @return the community with this number.
     */
    public static CommunityMode fromNumber(int number) {
        if (number < 0 || number >= values().length) {
            throw new IllegalArgumentException("Unknown gamemode " + number + ". Choose a number from 0 to " + (values().length - 1) + ".");
        }
        return values()[number];
    }
}
