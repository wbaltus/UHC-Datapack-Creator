package uhc.functions.fun;

import uhc.arguments.item.ItemStack;
import uhc.arguments.item.slot.ItemSlot;
import uhc.arguments.item.slot.SpecificItemSlot;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ItemCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.functions.GeneratedFunction;
import uhc.resource.effect.EffectId;
import uhc.resource.item.ArmorMaterial;
import uhc.resource.item.ArmorPiece;
import uhc.resource.item.DynamicItem;
import uhc.resource.item.ItemId;
import uhc.resource.item.ItemResource;
import uhc.resource.item.ToolMaterial;
import uhc.resource.item.ToolPiece;

import static uhc.functions.support.Entities.everyone;

/**
 * Gives all players iron armor and weapons.
 */
public class EquipGearFunction extends GeneratedFunction {

    public EquipGearFunction() {
        super(FunctionPath.EQUIP_GEAR, "Fun: Equip Gear");
    }

    @Override
    protected void build(Function function) {
        function.addLine(equip(ItemSlot.HEAD, DynamicItem.armor(ArmorMaterial.IRON, ArmorPiece.HELMET)));
        function.addLine(equip(ItemSlot.CHEST, DynamicItem.armor(ArmorMaterial.IRON, ArmorPiece.CHESTPLATE)));
        function.addLine(equip(ItemSlot.LEGS, DynamicItem.armor(ArmorMaterial.IRON, ArmorPiece.LEGGINGS)));
        function.addLine(equip(ItemSlot.FEET, DynamicItem.armor(ArmorMaterial.IRON, ArmorPiece.BOOTS)));
        function.addLine(equip(ItemSlot.OFFHAND, ItemId.SHIELD));
        function.addLine(equip(ItemSlot.MAINHAND, DynamicItem.tool(ToolMaterial.IRON, ToolPiece.AXE)));
        function.addLine(equip(ItemSlot.INVENTORY.withSlotNumber(0), DynamicItem.tool(ToolMaterial.IRON, ToolPiece.SWORD)));
        function.addLine(EffectCommand.give(everyone(), EffectId.REGENERATION, 1, 255, true));
    }

    private ItemCommand equip(SpecificItemSlot slot, ItemResource item) {
        return ItemCommand.replaceEntityWith(everyone(), slot, ItemStack.create(item));
    }
}
