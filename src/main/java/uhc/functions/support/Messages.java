package uhc.functions.support;

import uhc.arguments.time.VariableGameTime;
import uhc.command.commands.TellrawCommand;
import uhc.command.commands.TitleCommand;
import uhc.game.GameSession;
import uhc.game.team.TeamData;
import uhc.resource.color.TextColor;
import uhc.text.TextComponent;

import static uhc.core.Constants.bannerText;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Messages.announce;
import static uhc.functions.support.Messages.broadcast;
import static uhc.functions.support.Messages.subtitle;
import static uhc.functions.support.Messages.teamName;
import static uhc.functions.support.Messages.text;
import static uhc.functions.support.Messages.title;

/**
 * Messages and titles that have the same style in every function.
 */
public final class Messages {

    private Messages() {}

    /** @return a text with a color. */
    public static TextComponent text(String text, TextColor color) {
        return TextComponent.text(text).color(color);
    }

    /** @return the name of a team in its own color, for example "DARK RED". */
    public static TextComponent teamName(TeamData team) {
        return text(team.upper(), team.getTextColor());
    }

    /** Sends a line to everybody: {@code | parts | parts |}. Everything is bold. */
    public static TellrawCommand banner(TextComponent[]... sections) {
        final TextComponent message = TextComponent.load(bannerText);
        for (TextComponent[] section : sections) {
            for (TextComponent part : section) {
                message.append(part);
            }
            message.append(TextComponent.load(bannerText));
        }
        return TellrawCommand.create(everyone(), message);
    }

    /** Sends a line to everybody that starts with the name of the community. */
    public static TellrawCommand announce(TextComponent... parts) {
        final TextComponent name = text(GameSession.current().getCommunityName() + " UHC", TextColor.GOLD);
        return banner(new TextComponent[]{name}, parts);
    }

    /** Sends a purple line to everybody that starts with the name of the community. */
    public static TellrawCommand announce(String message) {
        return announce(text(message, TextColor.LIGHT_PURPLE));
    }

    /** Sends a line to everybody. */
    public static TellrawCommand broadcast(TextComponent first, TextComponent... others) {
        return TellrawCommand.create(everyone(), join(first, others));
    }

    /** @return the texts after each other. */
    public static TextComponent join(TextComponent first, TextComponent... others) {
        final TextComponent message = TextComponent.text("").append(first);
        for (TextComponent other : others) {
            message.append(other);
        }
        return message;
    }

    /** Shows a title in gold to everybody. A subtitle has to be sent before the title. */
    public static TitleCommand title(String title) {
        return title(text(title, TextColor.GOLD).bold(true).italic(true));
    }

    public static TitleCommand title(TextComponent title) {
        return TitleCommand.create(everyone()).title(title);
    }

    /** Sets the purple text below the next title. */
    public static TitleCommand subtitle(String subtitle) {
        return subtitle(text(subtitle, TextColor.LIGHT_PURPLE).bold(true).italic(true));
    }

    public static TitleCommand subtitle(TextComponent subtitle) {
        return TitleCommand.create(everyone()).subtitle(subtitle);
    }

    /** Shows the next titles for five seconds. */
    public static TitleCommand longTitles() {
        return TitleCommand.create(everyone())
                .displayTimes(VariableGameTime.second(1), VariableGameTime.second(5), VariableGameTime.second(2));
    }

    /** Shows the next titles for the normal time. */
    public static TitleCommand normalTitles() {
        return TitleCommand.create(everyone()).defaultDisplayTimes();
    }
}
