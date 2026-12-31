package uhc.plugin;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;

import static net.kyori.adventure.text.Component.text;

/** The texts and sounds that everybody gets in the same style. */
public final class Messages {

    private static final Component LINE = text(" | ", NamedTextColor.DARK_GRAY, TextDecoration.BOLD);
    private static final Title.Times NORMAL = Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3500), Duration.ofSeconds(1));
    private static final Title.Times LONG = Title.Times.times(Duration.ofSeconds(1), Duration.ofSeconds(5), Duration.ofSeconds(2));

    private Messages() {}

    /** Shows an important message to everybody, after the name of the community. */
    public static void banner(Community community, Component message) {
        lines(text(community.settings().communityName() + " UHC", NamedTextColor.GOLD), message.colorIfAbsent(NamedTextColor.LIGHT_PURPLE));
    }

    public static void banner(Community community, String message) {
        banner(community, text(message));
    }

    /** Shows two parts in bold, between gray lines. */
    public static void lines(Component first, Component second) {
        everybody().sendMessage(LINE.append(first).append(LINE).append(second).append(LINE));
    }

    public static void title(String title, String subtitle) {
        title(title, subtitle, NORMAL);
    }

    public static void longTitle(String title, Component subtitle) {
        everybody().showTitle(Title.title(golden(title), subtitle, LONG));
    }

    private static void title(String title, String subtitle, Title.Times times) {
        final Component below = text(subtitle, NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD, TextDecoration.ITALIC);
        everybody().showTitle(Title.title(golden(title), below, times));
    }

    private static Component golden(String title) {
        return text(title, NamedTextColor.GOLD, TextDecoration.BOLD, TextDecoration.ITALIC);
    }

    /** Plays a sound that everybody hears, wherever they are. */
    public static void sound(String key) {
        final Sound sound = Sound.sound(Key.key(key), Sound.Source.MASTER, 100, 1);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(sound, player.getX(), player.getY() + 50, player.getZ());
        }
    }

    public static Audience everybody() {
        return Bukkit.getServer();
    }
}
