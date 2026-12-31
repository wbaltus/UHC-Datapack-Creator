package uhc.functions.support;

import uhc.arguments.item.ItemStack;
import uhc.data.nbt.item.components.CustomDataComponent;
import uhc.data.nbt.item.components.EnchantmentsComponent;
import uhc.data.nbt.item.components.InstrumentComponent;
import uhc.data.nbt.item.components.UseCooldownComponent;
import uhc.data.nbt.tags.ByteTag;
import uhc.game.team.TeamData;
import uhc.resource.enchantment.EnchantmentId;
import uhc.resource.item.ColorableItem;
import uhc.resource.item.DynamicItem;
import uhc.resource.item.ItemId;
import uhc.resource.sound.InstrumentId;

/**
 * Items that players get in more than one function.
 */
public final class Items {

    private Items() {}

    /** The name in the custom data of a bundle that points to a teammate. */
    public static final String LOCATE_TEAMMATE = "locateTeammate";

    /** @return the bundle of a team, which points to a teammate when a player holds it. */
    public static ItemStack teamBundle(TeamData team) {
        return ItemStack.create(DynamicItem.color(team.getDyeColor(), ColorableItem.BUNDLE))
                .with(EnchantmentsComponent.create().add(EnchantmentId.VANISHING_CURSE, 1))
                .with(locateTeammate());
    }

    /** @return the custom data with which a bundle is recognized. */
    public static CustomDataComponent locateTeammate() {
        return CustomDataComponent.create().put(new ByteTag(LOCATE_TEAMMATE, (byte) 1));
    }

    /** @return the horn with which players look for a teammate during the game. */
    public static ItemStack teamHorn() {
        return ItemStack.create(ItemId.GOAT_HORN)
                .with(InstrumentComponent.create().registryId(InstrumentId.PONDER_GOAT_HORN))
                .with(UseCooldownComponent.create().seconds(30))
                .with(EnchantmentsComponent.create().add(EnchantmentId.VANISHING_CURSE, 1));
    }
}
