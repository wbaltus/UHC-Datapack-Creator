package uhc.functions.util;

import uhc.arguments.item.ItemStack;
import uhc.arguments.item.slot.ItemSlot;
import uhc.command.commands.ItemCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.core.MinecraftConstants;
import uhc.functions.GeneratedFunction;
import uhc.resource.item.ItemId;

import static uhc.functions.support.Entities.everyone;

/**
 * Removes everything from the ender chests of all players.
 */
public class ClearEnderChestFunction extends GeneratedFunction {

    public ClearEnderChestFunction() {
        super(FunctionPath.CLEAR_ENDERCHEST, "Utility: Clear Ender Chests");
    }

    @Override
    protected void build(Function function) {
        for (int slot = 0; slot < MinecraftConstants.CHEST_SLOTS; slot++) {
            function.addLine(ItemCommand.replaceEntityWith(everyone(), ItemSlot.ENDERCHEST.withSlotNumber(slot), ItemStack.create(ItemId.AIR), 1));
        }
    }
}
