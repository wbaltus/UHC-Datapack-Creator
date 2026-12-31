package uhc.game.team;

import uhc.arguments.entity.Entity;
import uhc.resource.color.BossbarColor;
import uhc.resource.color.DyeColor;
import uhc.resource.color.TextColor;
import uhc.text.TextComponent;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

/**
 * A team and everything that has its color.
 */
public final class TeamData {

    private final int id;
    private final String title;
    private final TextColor textColor;
    private final BossbarColor bossbarColor;
    private final DyeColor dyeColor;
    private final int collarColor;
    private final float[] rgb;

    private TeamData(int id, String title, TextColor textColor, BossbarColor bossbarColor,
                     DyeColor dyeColor, int collarColor, float[] rgb) {
        this.id = id;
        this.title = Objects.requireNonNull(title, "Team Error: The title cannot be null.");
        this.textColor = Objects.requireNonNull(textColor, "Team Error: TextColor cannot be null.");
        this.bossbarColor = Objects.requireNonNull(bossbarColor, "Team Error: BossbarColor cannot be null.");
        this.dyeColor = Objects.requireNonNull(dyeColor, "Team Error: DyeColor cannot be null.");
        this.collarColor = collarColor;
        if (rgb == null || rgb.length != 3) {
            throw new IllegalArgumentException("Team Error: The RGB array must contain exactly 3 values.");
        }
        this.rgb = Arrays.copyOf(rgb, 3);
    }

    /**
     * @param id           the number of the team, starting at 0.
     * @param title        the name that players see, for example "Dark Red".
     * @param textColor    the color in chat and of the name above players.
     * @param bossbarColor the color of the bossbar of a control point, which has fewer options.
     * @param dyeColor     the color of the bundle and the beacon beam.
     * @param collarColor  the ID of the color of wolf collars.
     * @param rgb          the color of the particles that point to a teammate, each from 0 to 1.
     */
    public static TeamData of(int id, String title, TextColor textColor, BossbarColor bossbarColor,
                              DyeColor dyeColor, int collarColor, float[] rgb) {
        return new TeamData(id, title, textColor, bossbarColor, dyeColor, collarColor, rgb);
    }

    /** @return the name in commands, for example "Team10". */
    public String name() {
        return "Team" + id;
    }

    /** @return the name for players, for example "Dark Red". */
    public String title() {
        return title;
    }

    /** @return the name in capitals, for example "DARK RED". */
    public String upper() {
        return title.toUpperCase(Locale.ROOT);
    }

    /** @return the name without spaces, for example "DarkRed". */
    public String pascal() {
        return title.replace(" ", "");
    }

    /** @return the name on the scoreboard that holds the control point score of the team. */
    public Entity entity() {
        return Entity.ofName(pascal());
    }

    /** @return the holder of the scores that players do not see. */
    public Entity scoreHolder() {
        return Entity.ofName(name());
    }

    public TextComponent getDisplayName() {
        return TextComponent.text(title).color(textColor);
    }

    public int getId() { return id; }
    public TextColor getTextColor() { return textColor; }
    public BossbarColor getBossbarColor() { return bossbarColor; }
    public DyeColor getDyeColor() { return dyeColor; }
    public int getCollarColor() { return collarColor; }
    public float[] getRgb() { return Arrays.copyOf(rgb, 3); }
}
