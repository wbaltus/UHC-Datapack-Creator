package uhc.core.rules;

/** All teams, in the order in which they are filled. */
public enum Team {
    YELLOW("Yellow"),
    BLUE("Blue"),
    RED("Red"),
    PURPLE("Purple"),
    GREEN("Green"),
    PINK("Pink"),
    BLACK("Black"),
    ORANGE("Orange"),
    GRAY("Gray"),
    AQUA("Aqua"),
    DARK_RED("Dark Red"),
    DARK_BLUE("Dark Blue"),
    DARK_AQUA("Dark Aqua");

    private final String title;

    Team(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
