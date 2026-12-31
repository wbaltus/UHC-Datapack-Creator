package uhc.functions.startup;

import uhc.arguments.item.ItemStack;
import uhc.arguments.item.slot.ItemSlot;
import uhc.command.commands.ClearCommand;
import uhc.command.commands.ItemCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.item.components.CustomNameComponent;
import uhc.data.nbt.item.components.LoreComponent;
import uhc.data.nbt.item.components.PotionContentsComponent;
import uhc.functions.GeneratedFunction;
import uhc.resource.item.ItemId;
import uhc.text.TextComponent;

import java.util.List;

import static uhc.functions.support.Entities.self;

/**
 * Gives the admin a potion for every step of the preparation.
 */
public class StartPotionsFunction extends GeneratedFunction {

    /** How long the effect lasts, in ticks. */
    private static final int DURATION = 200;

    public StartPotionsFunction() {
        super(FunctionPath.START_POTIONS, "Startup: Control Potions");
    }

    @Override
    protected void build(Function function) {
        function.addLine(ClearCommand.create().targets(self()));
        final List<ControlPotion> potions = ControlPotion.getActive();
        for (int slot = 0; slot < potions.size(); slot++) {
            function.addLine(ItemCommand.replaceEntityWith(self(), ItemSlot.HOTBAR.withSlotNumber(slot), createPotion(potions.get(slot))));
        }
    }

    private ItemStack createPotion(ControlPotion potion) {
        return ItemStack.create(ItemId.SPLASH_POTION)
                .with(PotionContentsComponent.create()
                        .customColor(potion.getHexColor())
                        .addEffect(PotionContentsComponent.CustomEffect.create(potion.getEffect(), DURATION, 0)
                                .particles(false)
                                .icon(false)
                                .ambient(false)))
                .with(LoreComponent.create(TextComponent.text(potion.getDescription())))
                .with(CustomNameComponent.create(TextComponent.text(potion.getTitle())));
    }
}
