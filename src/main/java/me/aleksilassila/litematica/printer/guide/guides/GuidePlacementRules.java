package me.aleksilassila.litematica.printer.guide.guides;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/** Pure placement rules shared by guides and regression tests. */
final class GuidePlacementRules {
    private GuidePlacementRules() {}

    static Map<Direction, Vec3> stairSides(Half half) {
        Map<Direction, Vec3> sides = new EnumMap<>(Direction.class);
        sides.put(half == Half.TOP ? Direction.UP : Direction.DOWN, Vec3.ZERO);
        // ActionManager scales the offset by 0.5. For horizontal faces the hit
        // must be strictly above/below the midpoint; vertical faces use the center.
        Vec3 lateralHit = new Vec3(0, half == Half.TOP ? 0.75 : -0.75, 0);
        for (Direction side : Direction.Plane.HORIZONTAL) sides.put(side, lateralHit);
        return sides;
    }

    static Map<Direction, Vec3> trapdoorSides(Direction facing, Half half) {
        Map<Direction, Vec3> sides = new EnumMap<>(Direction.class);
        sides.put(half == Half.TOP ? Direction.UP : Direction.DOWN, Vec3.ZERO);
        // On a side click a trapdoor faces the clicked face, i.e. opposite the support.
        sides.put(facing.getOpposite(), new Vec3(0, half == Half.TOP ? 0.75 : -0.75, 0));
        return sides;
    }

    static boolean bedHeadReady(BlockState foot, BlockState plannedHead, BlockState actualHead) {
        return foot.getBlock() instanceof BedBlock
                && foot.getValue(BedBlock.PART) == BedPart.FOOT
                && plannedHead.getBlock() == foot.getBlock()
                && plannedHead.getValue(BedBlock.PART) == BedPart.HEAD
                && plannedHead.getValue(BedBlock.FACING) == foot.getValue(BedBlock.FACING)
                && actualHead.canBeReplaced() && actualHead.getFluidState().isEmpty();
    }

    static boolean plantUpperReady(BlockState lower, BlockState plannedUpper, BlockState actualUpper) {
        return lower.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && lower.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
                && plannedUpper.equals(lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER))
                && actualUpper.isAir();
    }

    static boolean gateCanAdjust(Direction goal, Direction actual, boolean goalOpen, boolean actualOpen) {
        // A perpendicular gate cannot be rotated by use. An opposite gate can
        // rotate while opening; an open opposite gate needs to close first.
        return actual == goal.getOpposite() || actual == goal && goalOpen != actualOpen;
    }

    static boolean wireCanToggle(BlockState goal, BlockState actual) {
        return isWireShape(goal, RedstoneSide.NONE) && isWireShape(actual, RedstoneSide.SIDE)
                || isWireShape(goal, RedstoneSide.SIDE) && isWireShape(actual, RedstoneSide.NONE);
    }

    static boolean railConnectionReady(BlockState planned, BlockState actual) {
        return !BaseRailBlock.isRail(planned) || planned.getBlock() == actual.getBlock();
    }

    private static boolean isWireShape(BlockState state, RedstoneSide side) {
        return state.getValue(BlockStateProperties.NORTH_REDSTONE) == side
                && state.getValue(BlockStateProperties.SOUTH_REDSTONE) == side
                && state.getValue(BlockStateProperties.EAST_REDSTONE) == side
                && state.getValue(BlockStateProperties.WEST_REDSTONE) == side;
    }
}
