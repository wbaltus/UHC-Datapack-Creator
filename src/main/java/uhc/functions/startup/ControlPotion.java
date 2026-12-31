package uhc.functions.startup;

import uhc.components.functions.FunctionPath;
import uhc.game.GameOptions;
import uhc.resource.effect.EffectId;

import java.util.Arrays;
import java.util.List;

/**
 * The potions with which the admin starts every step of the preparation.
 * <p>{@link DeveloperPotionControlFunction} runs the function when a player has the effect of the potion.</p>
 */
public enum ControlPotion {
    DEVELOPER_MODE("Developer Mode", "Set operational mode to Developer Mode.",
            "808080", EffectId.SPEED, FunctionPath.DEVELOPER_MODE),
    ASSIGN_TEAMS("Assign Teams", "Assign players to teams.",
            "FF9933", EffectId.WEAKNESS, FunctionPath.RANDOM_TEAMS), // This function does not exist without a number, see issue 132.
    PREDICTIONS("Predictions", "Who will win this season?",
            "6633CC", EffectId.SLOW_FALLING, FunctionPath.PREDICTIONS),
    INTO_CALLS("Into Calls", "Allow players to gather in their Discord channel.",
            "3399FF", EffectId.INVISIBILITY, FunctionPath.INTO_CALLS),
    SPREAD_PLAYERS("Spread players", "Spread players across the map.",
            "00CC66", EffectId.POISON, FunctionPath.SPREAD_PLAYERS),
    SURVIVAL_MODE("Survival Mode", "Set operational mode to Ready to Play.",
            "CC3333", EffectId.STRENGTH, FunctionPath.SURVIVAL_MODE),
    START_GAME("Start Game", "Start the game. Good luck!",
            "00FF7F", EffectId.SLOWNESS, FunctionPath.START_GAME);

    private final String title;
    private final String description;
    private final String hexColor;
    private final EffectId effect;
    private final FunctionPath function;

    ControlPotion(String title, String description, String hexColor, EffectId effect, FunctionPath function) {
        this.title = title;
        this.description = description;
        this.hexColor = hexColor;
        this.effect = effect;
        this.function = function;
    }

    /** @return the potions that are needed for the active game options, in the order of the hotbar. */
    public static List<ControlPotion> getActive() {
        return Arrays.stream(values())
                .filter(potion -> potion != ASSIGN_TEAMS || !GameOptions.TEAM_CREATION_IN_GAME)
                .toList();
    }

    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getHexColor() { return hexColor; }
    public EffectId getEffect() { return effect; }
    public FunctionPath getFunction() { return function; }
}
