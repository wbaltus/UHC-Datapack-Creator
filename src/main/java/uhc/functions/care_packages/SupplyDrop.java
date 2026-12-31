package uhc.functions.care_packages;

import uhc.components.loot_tables.LootEntry;
import uhc.components.loot_tables.LootTable;
import uhc.resource.block.BlockId;
import uhc.resource.effect.EffectId;
import uhc.resource.enchantment.EnchantmentId;
import uhc.resource.item.DynamicItem;
import uhc.resource.item.ItemId;
import uhc.resource.item.ToolMaterial;
import uhc.resource.item.ToolPiece;
import uhc.resource.loot_table.LootTableId;

import java.util.List;

import static uhc.components.loot_tables.LootEntry.of;

/**
 * The items in the care packages.
 */
public final class SupplyDrop {

    private SupplyDrop() {}

    public static LootTable create() {
        return new LootTable(LootTableId.SUPPLY_DROP, 3, 5, 2, List.of(
                of(17, ItemId.EGG),
                of(17, BlockId.LADDER).count(10),
                of(15, ItemId.STICK).count(8),
                of(15, BlockId.DIORITE).count(16),
                of(15, BlockId.AMETHYST_BLOCK).count(16),
                of(15, ItemId.IRON_INGOT).count(8),
                of(14, ItemId.ARROW).count(10),
                of(11, ItemId.BONE).count(3, 0.4),
                of(10, BlockId.COPPER_BLOCK).count(16),
                of(10, ItemId.BREAD).count(5),
                of(10, BlockId.COBWEB).count(2, 0.4),
                of(8, ItemId.FISHING_ROD).enchantment(EnchantmentId.LURE, 3),
                of(8, BlockId.OBSIDIAN).count(4),
                of(7, BlockId.GLASS).count(3),
                of(7, ItemId.MELON_SLICE).count(3, 0.4),
                of(5, BlockId.TNT).count(4),
                of(5, ItemId.EXPERIENCE_BOTTLE).count(3, 0.2),
                of(5, ItemId.BOOK),
                of(5, ItemId.REDSTONE).count(16),
                of(5, ItemId.GUNPOWDER).count(16),
                of(5, ItemId.GOLD_INGOT).count(4, 0.3),
                of(5, ItemId.LAPIS_LAZULI).count(10),
                of(4, ItemId.LAVA_BUCKET),
                of(4, ItemId.APPLE).count(2, 0.3),
                of(2, ItemId.DIAMOND).count(2, 0.3),
                of(10, ItemId.SADDLE),
                of(3, ItemId.SPECTRAL_ARROW).count(10),
                of(1, ItemId.HORSE_SPAWN_EGG).name("Driftwood's return").horse("Driftwood", 60, 5, 1.0, 0.2),
                of(3, ItemId.GLOWSTONE_DUST).count(6),
                of(3, ItemId.ENDER_PEARL).count(2, 0.5),
                of(2, ItemId.NETHER_WART).count(5),
                of(2, ItemId.BLAZE_ROD).count(2, 0.1),
                of(2, ItemId.GOLDEN_APPLE),
                of(2, BlockId.ANVIL),
                of(4, ItemId.SPYGLASS),
                of(2, ItemId.WOLF_SPAWN_EGG).count(2, 0.01),
                of(1, ItemId.DIAMOND_HORSE_ARMOR),
                of(1, DynamicItem.tool(ToolMaterial.NETHERITE, ToolPiece.HOE)),
                of(1, ItemId.TRIDENT).enchantment(EnchantmentId.LOYALTY, 3),
                of(1, ItemId.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                of(1, ItemId.NETHERITE_SCRAP).count(4, 0.001),
                of(2, ItemId.SPLASH_POTION).name("Potion of Care Package luck")
                        .potion(EffectId.LUCK, 0, 600, "59C106", true, false),
                of(2, ItemId.SPLASH_POTION).name("Potion of Poison")
                        .potion(EffectId.POISON, 0, 5, "4E9331", false, true),
                of(2, ItemId.SPLASH_POTION).name("Potion of Blindness").count(5, 0.3).maxStackSize(64)
                        .potion(EffectId.BLINDNESS, 0, 10, "1F1F23", false, true),
                of(12, ItemId.HORSE_SPAWN_EGG).name("Grazie Ragazzi").horse("Scuderia", 5, 4, 0.7, 0.34),
                terraria(),
                firstSeason(),
                of(2, ItemId.WIND_CHARGE).count(5)));
    }

    private static LootEntry terraria() {
        return of(1, ItemId.WRITTEN_BOOK)
                .book("Terraria [Ep1]", "Mr9Madness",
                    "Alright, guys, welcome to a new Let's Play!\n\n"
                            + "We're starting a new Terraria playthrough with a fresh character—of course, blue hair and blue eyes, because why not? Naming him *Mr9Madness.*",
                    "Creating a new large world... let’s call it *YouTube*. The game is generating everything—placing dirt, caves, dungeons, and, yes, a big jungle.",
                    "And we’re in!\n\n"
                            + "Terraria is all about surviving, like Minecraft, but 2D. First things first: gathering resources. I see a bunny... well, first blood goes to the bunny, as always.",
                    "Snodog627, I'm not saying your name!\n\n"
                            + "Yeah, someone I know doesn’t want me to play this game because he hates it. Too bad, I love it.",
                    "Exploring underground...\n\n"
                            + "Found silver, platinum—wait, normally platinum replaces silver? Whatever, I’ll take it. Died over here earlier, but let’s just jump down again, probably a smart move, right?\n",
                    "Oh, a hook!\n\n"
                            + "That’s rare! And a cloud in a bottle? First episode luck! Now I can double-jump. Also got a Suspicious Looking Eye—first boss summon ready.\n",
                    "Building my first house.\n\n"
                            + "It's going underground, don't ask why. Also, fireflies are in the game now—no idea what they do, but cool. Need more wood for a hammer, so time to chop trees.\n",
                    "Exploring further…\n\n"
                            + "Found a boomerang! Oh, and... *corruption*. Yeah, nope. *Get banned!* Not dealing with that right now.\n\n"
                            + "That’s it for the first episode! See you next time!");
    }

    private static LootEntry firstSeason() {
        return of(1, ItemId.WRITTEN_BOOK)
                .book("The Diorite Experts UHC S01", "Snodog627",
                    "Alright, welcome everyone to The Diorite Experts UltraHardCore (UHC) Season 1!\n\n"
                            + "We’ve got random teams of three competing in this season.",
                    "Here are the teams:\n"
                            + "Team Red: Snodog627 and PR0BA.\n"
                            + "Team Lime: Tiba101 and WarriorJeroen (a.k.a. SGT_Prostidude).\n"
                            + "Team Blue: BananaKid99 (a.k.a. Mr9Madness) and S3R91.",
                    "Now, let’s go over the rules as usual:\n"
                            + "Regeneration potions are banned.\n"
                            + "No strip mining allowed.\n"
                            + "If you’re near (0,0), you have to stay there—escape is only allowed through the Nether.",
                    "Everyone clear on that? Good.\n\n"
                            + "Alright, let's talk predictions for this UHC! Who do you think is going to win?\n\n"
                            + "Oh, we’re making predictions already? Okay!",
                    "Wait, does everyone have their starting positions? Is everyone set?\n\n"
                            + "Yeah, I think we're good to go!\n\n"
                            + "Alright then—let’s get started! Good luck, everyone!");
    }
}
