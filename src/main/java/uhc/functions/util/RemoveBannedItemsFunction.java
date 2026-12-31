package uhc.functions.util;

import uhc.arguments.entity.Entity;
import uhc.arguments.item.ItemStack;
import uhc.arguments.item.SingleItemStack;
import uhc.arguments.item.slot.ItemSlot;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.ItemCommand;
import uhc.command.commands.TellrawCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.entity.mobs.PlayerNBT;
import uhc.data.nbt.item.components.EnchantmentsComponent;
import uhc.data.nbt.item.components.PotionContentsComponent;
import uhc.functions.GeneratedFunction;
import uhc.resource.color.TextColor;
import uhc.resource.effect.EffectId;
import uhc.resource.enchantment.EnchantmentId;
import uhc.resource.item.ArmorMaterial;
import uhc.resource.item.ArmorPiece;
import uhc.resource.item.DynamicItem;
import uhc.resource.item.ItemId;
import uhc.resource.potion.PotionId;

import java.util.List;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Messages.text;

/**
 * Replaces items that are not allowed when a player holds them.
 */
public class RemoveBannedItemsFunction extends GeneratedFunction {

    /** The highest level of an enchantment. */
    private static final int HIGHEST_LEVEL = 5;

    public RemoveBannedItemsFunction() {
        super(FunctionPath.REMOVE_BANNED_ITEMS, "Utility: Remove Banned Items");
    }

    @Override
    protected void build(Function function) {
        final ItemStack bottle = ItemStack.create(ItemId.GLASS_BOTTLE);
        for (ItemId type : List.of(ItemId.SPLASH_POTION, ItemId.POTION)) {
            ban(function, "REGENERATION POTIONS ARE", potion(type, PotionId.normal(EffectId.REGENERATION)), bottle);
            ban(function, "REGENERATION POTIONS ARE", potion(type, PotionId.strong(EffectId.REGENERATION)), bottle);
            ban(function, "REGENERATION POTIONS ARE", potion(type, PotionId.longDuration(EffectId.REGENERATION)), bottle);
        }
        for (ItemId type : List.of(ItemId.SPLASH_POTION, ItemId.POTION)) {
            ban(function, "STRENGTH II POTIONS ARE", potion(type, PotionId.strong(EffectId.STRENGTH)), strength(type));
        }

        for (int level = 1; level <= HIGHEST_LEVEL; level++) {
            ban(function, "PIERCING IS", enchanted(ItemId.CROSSBOW, EnchantmentId.PIERCING, level), ItemStack.create(ItemId.CROSSBOW));
            ban(function, "POWER IS", enchanted(ItemId.BOW, EnchantmentId.POWER, level), ItemStack.create(ItemId.BOW));
        }
        ban(function, "WOLF ARMOR IS", SingleItemStack.create(ItemId.WOLF_ARMOR), ItemStack.create(DynamicItem.armor(ArmorMaterial.LEATHER, ArmorPiece.HORSE_ARMOR)));
        ban(function, "SUSPICIOUS STEW IS", SingleItemStack.create(ItemId.SUSPICIOUS_STEW), ItemStack.create(ItemId.BOWL));
    }

    private void ban(Function function, String subject, SingleItemStack item, ItemStack replacement) {
        final Entity holder = player(args().nbt(PlayerNBT.create().selectedItem(item)));
        function.addLine(ExecuteCommand.create().ifEntity(holder).run(TellrawCommand.create(holder,
                text(subject + " NOT ALLOWED, YOU NAUGHTY BUM!", TextColor.RED).bold(true))));
        function.addLine(ItemCommand.replaceEntityWith(holder, ItemSlot.MAINHAND, replacement));
    }

    private SingleItemStack potion(ItemId type, PotionId potion) {
        return SingleItemStack.create(type).addComponent(PotionContentsComponent.create(potion));
    }

    private SingleItemStack enchanted(ItemId type, EnchantmentId enchantment, int level) {
        return SingleItemStack.create(type).addComponent(EnchantmentsComponent.create().add(enchantment, level));
    }

    private ItemStack strength(ItemId type) {
        return ItemStack.create(type).with(PotionContentsComponent.create(PotionId.normal(EffectId.STRENGTH)));
    }
}
