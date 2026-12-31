package uhc.functions.fun;

import uhc.arguments.item.ItemStack;
import uhc.arguments.item.slot.ItemSlot;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ItemCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.item.components.AttributeModifiersComponent;
import uhc.data.nbt.item.components.CustomNameComponent;
import uhc.data.nbt.item.components.DamageComponent;
import uhc.data.nbt.item.components.EnchantmentsComponent;
import uhc.data.nbt.item.components.LoreComponent;
import uhc.data.nbt.item.components.UnbreakableComponent;
import uhc.functions.GeneratedFunction;
import uhc.resource.attribute.AttributeDisplayType;
import uhc.resource.attribute.AttributeId;
import uhc.resource.attribute.AttributeModifierId;
import uhc.resource.attribute.AttributeOperation;
import uhc.resource.color.TextColor;
import uhc.resource.effect.EffectId;
import uhc.resource.enchantment.EnchantmentId;
import uhc.resource.item.EquipmentSlot;
import uhc.resource.item.ItemId;
import uhc.text.TextComponent;
import uhc.text.color.HexColor;

import static uhc.functions.support.Entities.self;
import static uhc.functions.support.Messages.join;
import static uhc.functions.support.Messages.text;

/**
 * Makes the player that runs it almost invincible, with a very strong trident.
 */
public class GodModeFunction extends GeneratedFunction {

    public GodModeFunction() {
        super(FunctionPath.GOD_MODE, "Fun: God Mode");
    }

    @Override
    protected void build(Function function) {
        function.addLine(EffectCommand.give(self(), EffectId.RESISTANCE, 99999, 4, true));
        function.addLine(ItemCommand.replaceEntityWith(self(), ItemSlot.MAINHAND, ItemStack.create(ItemId.TRIDENT)
                .with(createName())
                .with(LoreComponent.create(TextComponent.text("This holy weapon impales anything it touches")))
                .with(DamageComponent.create(0))
                .with(createEnchantments())
                .with(AttributeModifiersComponent.create()
                        .add(createModifier(AttributeId.ARMOR, AttributeModifierId.ARMOR, EquipmentSlot.ARMOR))
                        .add(createModifier(AttributeId.ATTACK_DAMAGE, AttributeModifierId.ATTACK_DAMAGE, EquipmentSlot.MAINHAND)))
                .with(UnbreakableComponent.create())));
    }

    private CustomNameComponent createName() {
        return CustomNameComponent.create(join(
                text("aA", TextColor.WHITE).obfuscated(true),
                TextComponent.text("The").color(HexColor.create("#8C3CC1")).bold(true),
                TextComponent.text(" Impaler ").color(HexColor.create("#E280FF")).bold(true),
                text("Aa", TextColor.WHITE).obfuscated(true)));
    }

    private EnchantmentsComponent createEnchantments() {
        return EnchantmentsComponent.create()
                .add(EnchantmentId.IMPALING, 255)
                .add(EnchantmentId.FIRE_ASPECT, 255)
                .add(EnchantmentId.SHARPNESS, 255)
                .add(EnchantmentId.EFFICIENCY, 255)
                .add(EnchantmentId.LOYALTY, 255);
    }

    private AttributeModifiersComponent.Entry createModifier(AttributeId attribute, AttributeModifierId id, EquipmentSlot slot) {
        return AttributeModifiersComponent.Entry.create(attribute, id, 1000.0, AttributeOperation.ADD_VALUE)
                .slot(slot)
                .display(AttributeDisplayType.HIDDEN);
    }
}
