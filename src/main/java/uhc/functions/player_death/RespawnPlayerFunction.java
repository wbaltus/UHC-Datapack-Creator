package uhc.functions.player_death;

import uhc.arguments.entity.Entity;
import uhc.arguments.item.ItemPredicate;
import uhc.command.commands.AttributeCommand;
import uhc.command.commands.ClearCommand;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.command.commands.GameModeCommand;
import uhc.command.commands.GiveCommand;
import uhc.command.commands.KillCommand;
import uhc.command.commands.SpreadPlayersCommand;
import uhc.command.commands.TagCommand;
import uhc.command.commands.TeleportCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.entity.items.ItemEntityNBT;
import uhc.data.nbt.entity.mobs.PlayerNBT;
import uhc.data.nbt.item.ItemNBT;
import uhc.data.nbt.tags.CompoundTag;
import uhc.data.nbt.tags.ListTag;
import uhc.data.nbt.tags.StringTag;
import uhc.functions.GeneratedFunction;
import uhc.functions.support.Items;
import uhc.game.GameOptions;
import uhc.game.team.TeamData;
import uhc.game.team.TeamRegistry;
import uhc.game.world.WorldData;
import uhc.resource.attribute.AttributeId;
import uhc.resource.block.BlockId;
import uhc.resource.effect.EffectId;
import uhc.resource.entity.EntityId;
import uhc.resource.gameplay.GameModeId;
import uhc.resource.tag.EntityTag;
import uhc.score.Range;
import uhc.score.ScoreboardObjectiveId;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.entities;
import static uhc.functions.support.Entities.everyone;
import static uhc.functions.support.Entities.player;
import static uhc.functions.support.Entities.randomPlayer;
import static uhc.functions.support.Entities.self;

/**
 * Brings a player that died early in the game back, near a teammate if there is one.
 */
public class RespawnPlayerFunction extends GeneratedFunction {

    private final Entity respawning = everyone(args().tag(EntityTag.RESPAWN));

    public RespawnPlayerFunction() {
        super(FunctionPath.RESPAWN_PLAYER, "Player Death: Respawn");
    }

    @Override
    protected void build(Function function) {
        returnToTeam(function);
        if (GameOptions.TEAM_CREATION_IN_GAME) {
            final Entity withoutTeam = self(args().team(false));
            function.addLine(ExecuteCommand.create().as(respawning)
                    .run(SpreadPlayersCommand.create(WorldData.CENTER, WorldData.getSpreadDistance(), WorldData.getRespawnRange(), false, withoutTeam)));
            function.addLine(ExecuteCommand.create().as(respawning).run(GiveCommand.create(withoutTeam, Items.teamHorn())));
        }

        function.addComment("Remove the head, which only drops when somebody is out of the game");
        function.addLine(ExecuteCommand.create()
                .as(everyone(args().nbt(PlayerNBT.create().inventory(createHeadInventory()))))
                .run(ClearCommand.create().targets(self()).item(ItemPredicate.create(BlockId.PLAYER_HEAD))));
        function.addLine(ExecuteCommand.create()
                .as(entities(args().type(EntityId.ITEM).nbt(ItemEntityNBT.create().item(ItemNBT.matching(BlockId.PLAYER_HEAD)))))
                .run(KillCommand.targets(self())));

        for (TeamData team : TeamRegistry.ALL) {
            function.addLine(ExecuteCommand.create().as(respawning)
                    .run(GiveCommand.create(self(args().team(team.name())), Items.teamBundle(team))));
        }
        restoreHealth(function);
        function.addLine(ExecuteCommand.create().as(respawning).run(GameModeCommand.of(GameModeId.SURVIVAL, self())));
        function.addLine(TagCommand.remove(respawning, EntityTag.RESPAWN));
    }

    private void returnToTeam(Function function) {
        function.addComment("Teleport to a teammate, or to a random place if there is none");
        for (TeamData team : TeamRegistry.ALL) {
            final Entity member = self(args().team(team.name()));
            function.addLine(ExecuteCommand.create().as(respawning)
                    .run(TeleportCommand.create()
                            .targets(member)
                            .destination(randomPlayer(args().gamemode(GameModeId.SPECTATOR, true).team(team.name())))));
            function.addLine(ExecuteCommand.create().at(respawning).as(respawning)
                    .unlessEntity(player(args().team(team.name()).tag(EntityTag.RESPAWN, true)))
                    .run(SpreadPlayersCommand.create(WorldData.CENTER, WorldData.getSpreadDistance(), WorldData.getRespawnRange(), false, member)));
        }
    }

    /** The player gets half of the lowest health of all players. A boost of one second applies it. */
    private void restoreHealth(Function function) {
        function.addComment("Give the player half of the lowest health in the game");
        for (int health = 1; health <= 10; health++) {
            function.addLine(ExecuteCommand.create().as(respawning)
                    .ifEntity(entities(args().score(ScoreboardObjectiveId.MIN_HEALTH, Range.between(2 * health - 1, 2 * health))))
                    .run(AttributeCommand.setBase(self(), AttributeId.MAX_HEALTH, health)));
        }
        function.addLine(EffectCommand.give(respawning, EffectId.HEALTH_BOOST, 1));
        function.addLine(EffectCommand.clear(respawning, EffectId.HEALTH_BOOST));
        function.addLine(ExecuteCommand.create().as(respawning)
                .run(AttributeCommand.setBase(self(), AttributeId.MAX_HEALTH, 20)));
    }

    private ListTag createHeadInventory() {
        final ListTag inventory = new ListTag("Inventory");
        inventory.add(CompoundTag.create().put(new StringTag("id", BlockId.PLAYER_HEAD.getResourceLocation())));
        return inventory;
    }
}
