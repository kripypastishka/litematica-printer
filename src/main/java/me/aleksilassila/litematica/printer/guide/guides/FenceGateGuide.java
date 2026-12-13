package me.aleksilassila.litematica.printer.guide.guides;

import me.aleksilassila.litematica.printer.enums.BlockMatchResult;
import me.aleksilassila.litematica.printer.guide.Guide;
import me.aleksilassila.litematica.printer.guide.Result;
import me.aleksilassila.litematica.printer.printer.SchematicBlockContext;
import me.aleksilassila.litematica.printer.printer.action.Action;
import me.aleksilassila.litematica.printer.printer.action.ClickAction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 栅栏门
 */
public class FenceGateGuide extends Guide {

    public FenceGateGuide(SchematicBlockContext context) {
        super(context);
    }

    @Override
    protected Result onBuildActionMissingBlock(BlockMatchResult state) {
        Direction facing = getProperty(requiredState, net.minecraft.world.level.block.FenceGateBlock.FACING).orElse(null);
        return Result.success(new Action().setLookDirection(facing));
    }

    @Override
    protected Result onBuildActionWrongState(BlockMatchResult state) {
        Direction facing = getProperty(requiredState, FenceGateBlock.FACING).orElseThrow();

        Direction currentFacing = getProperty(currentState, BlockStateProperties.HORIZONTAL_FACING).orElse(null);
        if (currentState.getValue(BlockStateProperties.POWERED)) return Result.SKIP;
        if (GuidePlacementRules.gateCanAdjust(facing, currentFacing,
                requiredState.getValue(BlockStateProperties.OPEN),
                currentState.getValue(BlockStateProperties.OPEN))) {
            return Result.success(new ClickAction()
                    .setSides(facing.getOpposite())
                    .setLookDirection(facing).setNeedWaitModifyLook());
        }
        return currentFacing != facing ? Result.PASS : Result.SKIP;
    }
}
