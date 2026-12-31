package uhc.game.team;

import uhc.resource.color.BossbarColor;
import uhc.resource.color.DyeColor;
import uhc.resource.color.TextColor;

import java.util.List;

/**
 * All teams. Every line is the complete definition of one team.
 */
public final class TeamRegistry {

    private TeamRegistry() {}

    public static final List<TeamData> ALL = List.of(
            TeamData.of(0, "Yellow", TextColor.YELLOW, BossbarColor.YELLOW, DyeColor.YELLOW, 4, rgb(1.0f, 1.0f, 0.3f)),
            TeamData.of(1, "Blue", TextColor.BLUE, BossbarColor.BLUE, DyeColor.LIGHT_BLUE, 3, rgb(0.3f, 0.3f, 1.0f)),
            TeamData.of(2, "Red", TextColor.RED, BossbarColor.RED, DyeColor.RED, 14, rgb(1.0f, 0.3f, 0.3f)),
            TeamData.of(3, "Purple", TextColor.DARK_PURPLE, BossbarColor.PURPLE, DyeColor.PURPLE, 10, rgb(0.7f, 0.0f, 0.7f)),
            TeamData.of(4, "Green", TextColor.DARK_GREEN, BossbarColor.GREEN, DyeColor.GREEN, 13, rgb(0.3f, 1.0f, 0.3f)),
            TeamData.of(5, "Pink", TextColor.LIGHT_PURPLE, BossbarColor.PINK, DyeColor.PINK, 6, rgb(1.0f, 0.3f, 1.0f)),
            TeamData.of(6, "Black", TextColor.BLACK, BossbarColor.WHITE, DyeColor.BLACK, 15, rgb(0.0f, 0.0f, 0.0f)),
            TeamData.of(7, "Orange", TextColor.GOLD, BossbarColor.WHITE, DyeColor.ORANGE, 1, rgb(1.0f, 0.7f, 0.0f)),
            TeamData.of(8, "Gray", TextColor.GRAY, BossbarColor.WHITE, DyeColor.GRAY, 7, rgb(0.7f, 0.7f, 0.7f)),
            TeamData.of(9, "Aqua", TextColor.AQUA, BossbarColor.WHITE, DyeColor.CYAN, 9, rgb(0.3f, 1.0f, 1.0f)),
            TeamData.of(10, "Dark Red", TextColor.DARK_RED, BossbarColor.WHITE, DyeColor.RED, 2, rgb(0.7f, 0.0f, 0.0f)),
            TeamData.of(11, "Dark Blue", TextColor.DARK_BLUE, BossbarColor.WHITE, DyeColor.BLUE, 11, rgb(0.0f, 0.0f, 0.7f)),
            TeamData.of(12, "Dark Aqua", TextColor.DARK_AQUA, BossbarColor.WHITE, DyeColor.BLUE, 9, rgb(0.0f, 0.7f, 0.7f)));

    private static float[] rgb(float red, float green, float blue) {
        return new float[]{red, green, blue};
    }
}
