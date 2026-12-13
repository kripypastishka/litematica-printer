package me.aleksilassila.litematica.printer.guide.guides;

import me.aleksilassila.litematica.printer.enums.BlockMatchResult;
import me.aleksilassila.litematica.printer.guide.Guide;
import me.aleksilassila.litematica.printer.guide.Result;
import me.aleksilassila.litematica.printer.printer.SchematicBlockContext;
import me.aleksilassila.litematica.printer.printer.action.Action;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * 楼梯
 */
public class StairGuide extends Guide {

    public StairGuide(SchematicBlockContext context) {
        super(context);
    }

    @Override
    protected Result onBuildActionMissingBlock(BlockMatchResult state) {
        Direction facing = getProperty(requiredState, StairBlock.FACING).orElse(null);
        Half half = getProperty(requiredState, StairBlock.HALF).orElse(null);
        if (facing == null || half == null) return Result.PASS;

        return Result.success(new Action().setSides(GuidePlacementRules.stairSides(half))
                .setLookDirection(facing).setRequiresSupport());
    }

    @Override
    protected Result onBuildActionWrongState(BlockMatchResult state) {
        // Stair shape is derived from neighbors. Do not repeatedly break a correctly oriented stair.
        return requiredState.getValue(StairBlock.FACING) == currentState.getValue(StairBlock.FACING)
                && requiredState.getValue(StairBlock.HALF) == currentState.getValue(StairBlock.HALF)
                ? Result.SKIP : Result.PASS;
    }
}
