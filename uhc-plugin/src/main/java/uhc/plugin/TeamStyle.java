package uhc.plugin;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import uhc.core.rules.Team;

import java.util.Locale;

/** How a team looks in the game. */
public enum TeamStyle {
    YELLOW(NamedTextColor.YELLOW, BossBar.Color.YELLOW, DyeColor.YELLOW, DyeColor.YELLOW, 1, 1, 0.3),
    BLUE(NamedTextColor.BLUE, BossBar.Color.BLUE, DyeColor.LIGHT_BLUE, DyeColor.LIGHT_BLUE, 0.3, 0.3, 1),
    RED(NamedTextColor.RED, BossBar.Color.RED, DyeColor.RED, DyeColor.RED, 1, 0.3, 0.3),
    PURPLE(NamedTextColor.DARK_PURPLE, BossBar.Color.PURPLE, DyeColor.PURPLE, DyeColor.PURPLE, 0.7, 0, 0.7),
    GREEN(NamedTextColor.DARK_GREEN, BossBar.Color.GREEN, DyeColor.GREEN, DyeColor.GREEN, 0.3, 1, 0.3),
    PINK(NamedTextColor.LIGHT_PURPLE, BossBar.Color.PINK, DyeColor.PINK, DyeColor.PINK, 1, 0.3, 1),
    BLACK(NamedTextColor.BLACK, BossBar.Color.WHITE, DyeColor.BLACK, DyeColor.BLACK, 0, 0, 0),
    ORANGE(NamedTextColor.GOLD, BossBar.Color.WHITE, DyeColor.ORANGE, DyeColor.ORANGE, 1, 0.7, 0),
    GRAY(NamedTextColor.GRAY, BossBar.Color.WHITE, DyeColor.GRAY, DyeColor.GRAY, 0.7, 0.7, 0.7),
    AQUA(NamedTextColor.AQUA, BossBar.Color.WHITE, DyeColor.CYAN, DyeColor.CYAN, 0.3, 1, 1),
    DARK_RED(NamedTextColor.DARK_RED, BossBar.Color.WHITE, DyeColor.RED, DyeColor.MAGENTA, 0.7, 0, 0),
    DARK_BLUE(NamedTextColor.DARK_BLUE, BossBar.Color.WHITE, DyeColor.BLUE, DyeColor.BLUE, 0, 0, 0.7),
    DARK_AQUA(NamedTextColor.DARK_AQUA, BossBar.Color.WHITE, DyeColor.BLUE, DyeColor.CYAN, 0, 0.7, 0.7);

    private final NamedTextColor text;
    private final BossBar.Color bar;
    private final DyeColor dye;
    private final DyeColor collar;
    private final Color particle;

    TeamStyle(NamedTextColor text, BossBar.Color bar, DyeColor dye, DyeColor collar, double red, double green, double blue) {
        this.text = text;
        this.bar = bar;
        this.dye = dye;
        this.collar = collar;
        this.particle = Color.fromRGB((int) Math.round(red * 255), (int) Math.round(green * 255), (int) Math.round(blue * 255));
    }

    public static TeamStyle of(Team team) {
        return valueOf(team.name());
    }

    public NamedTextColor text() {
        return text;
    }

    public BossBar.Color bar() {
        return bar;
    }

    public DyeColor collar() {
        return collar;
    }

    public Color particle() {
        return particle;
    }

    public Material glass() {
        return Material.valueOf(dye.name() + "_STAINED_GLASS");
    }

    public Material bundle() {
        return Material.valueOf(dye.name() + "_BUNDLE");
    }

    /** @return the name of a team in capitals and its own color. */
    public static Component name(Team team) {
        return Component.text(team.title().toUpperCase(Locale.ROOT), of(team).text);
    }
}
