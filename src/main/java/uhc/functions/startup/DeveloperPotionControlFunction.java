package uhc.functions.startup;

import uhc.arguments.entity.Entity;
import uhc.arguments.entity.TargetSelector;
import uhc.command.commands.EffectCommand;
import uhc.command.commands.ExecuteCommand;
import uhc.components.functions.Function;
import uhc.components.functions.FunctionPath;
import uhc.data.nbt.BuildableNBT;
import uhc.data.nbt.entity.mobs.PlayerNBT;
import uhc.data.nbt.tags.CompoundTag;
import uhc.data.nbt.tags.StringTag;
import uhc.functions.GeneratedFunction;
import uhc.resource.effect.EffectId;
import uhc.resource.gameplay.GameModeId;

import java.util.List;

import static uhc.functions.support.Entities.args;
import static uhc.functions.support.Entities.everyone;

/**
 * Runs the function that belongs to the control potion that has been thrown.
 */
public class DeveloperPotionControlFunction extends GeneratedFunction {

    public DeveloperPotionControlFunction() {
        super(FunctionPath.DEVELOPER_POTION_CONTROL, "Startup: Control Potion Effects");
    }

    @Override
    protected void build(Function function) {
        for (ControlPotion potion : ControlPotion.values()) {
            function.addLine(ExecuteCommand.create()
                    .ifEntity(everyone(args().gamemode(GameModeId.CREATIVE).nbt(hasEffect(potion.getEffect()))))
                    .run(call(potion.getFunction())));
            function.addLine(ExecuteCommand.create()
                    .ifEntity(everyone(args().nbt(hasEffect(potion.getEffect()))))
                    .run(EffectCommand.clear(Entity.ofSelector(TargetSelector.ALL_ENTITIES), potion.getEffect())));
        }
    }

    private BuildableNBT hasEffect(EffectId effect) {
        return PlayerNBT.create().activeEffects(List.of(
                CompoundTag.create().put(new StringTag("id", effect.getResourceLocation()))));
    }
}
