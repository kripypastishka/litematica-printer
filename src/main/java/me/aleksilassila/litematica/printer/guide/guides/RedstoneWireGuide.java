package me.aleksilassila.litematica.printer.guide.guides;

import me.aleksilassila.litematica.printer.enums.BlockMatchResult;
import me.aleksilassila.litematica.printer.guide.Guide;
import me.aleksilassila.litematica.printer.guide.Result;
import me.aleksilassila.litematica.printer.printer.SchematicBlockContext;
import me.aleksilassila.litematica.printer.printer.action.ClickAction;
import net.minecraft.world.item.Items;

/**
 * 红石线
 */
public class RedstoneWireGuide extends Guide {
    public RedstoneWireGuide(SchematicBlockContext context) {
        super(context);
    }

    @Override
    protected Result onBuildActionWrongState(BlockMatchResult state) {
        if (GuidePlacementRules.wireCanToggle(requiredState, currentState)) {
            return Result.success(new ClickAction().setItem(Items.AIR));
        }
        return Result.SKIP;
    }
}
