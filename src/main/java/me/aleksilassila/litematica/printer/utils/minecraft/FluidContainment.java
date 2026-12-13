package me.aleksilassila.litematica.printer.utils.minecraft;

import fi.dy.masa.litematica.world.ChunkSchematicState;
import me.aleksilassila.litematica.printer.printer.SchematicBlockContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Wait for the planned floor and walls of the downstream fluid footprint.
 * This is a conservative construction dependency check, not a fluid simulator.
 */
public final class FluidContainment {
    static final int MAX_FLUID_CELLS = 4096;
    private static final Direction[] FLOW_DIRECTIONS = {
            Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private FluidContainment() {}

    public static boolean requiresCheck(BlockState goal) {
        return BucketPlacement.bucketFor(goal) != null || BlockStateUtils.isWaterBlock(goal);
    }

    public static boolean isReady(SchematicBlockContext context, Predicate<BlockPos> pending) {
        return isReady(context.blockPos, context.requiredState,
                context.schematic::getBlockState, context.level::getBlockState, pos -> {
                    int x = pos.getX() >> 4;
                    int z = pos.getZ() >> 4;
                    if (!context.level.hasChunk(x, z)) return false;
                    var chunk = context.schematic.getChunk(x, z);
                    return chunk == null || chunk.getState().atLeast(ChunkSchematicState.FILLED);
                }, pending);
    }

    public static boolean isReady(BlockPos origin, BlockState goal,
                                  Function<BlockPos, BlockState> planned,
                                  Function<BlockPos, BlockState> actual,
                                  Predicate<BlockPos> readable,
                                  Predicate<BlockPos> pending) {
        if (!requiresCheck(goal) || goal.getFluidState().isEmpty()) return true;
        Fluid fluid = goal.getFluidState().getType();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(origin.immutable());
        seen.add(origin.immutable());
        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            if (!readable.test(pos)) return false;
            for (Direction side : FLOW_DIRECTIONS) {
                BlockPos neighbor = pos.relative(side);
                if (!readable.test(neighbor)) return false;
                BlockState expected = planned.apply(neighbor);
                BlockState current = actual.apply(neighbor);
                var existingFluid = current.getFluidState();
                if (!existingFluid.isEmpty() && !fluid.isSame(existingFluid.getType())) return false;

                var plannedFluid = expected.getFluidState();
                if (!plannedFluid.isEmpty() && fluid.isSame(plannedFluid.getType())) {
                    // Follow intentional flow to its downstream walls and floor, not just
                    // the immediate source neighbors. Other sources are part of the footprint.
                    if (seen.add(neighbor)) {
                        if (seen.size() > MAX_FLUID_CELLS) return false;
                        queue.addLast(neighbor);
                    }
                } else if (!expected.isAir()) {
                    // A planned boundary must already exist, with the right state, and
                    // must not be a client-predicted placement still awaiting confirmation.
                    if (!plannedFluid.isEmpty() || !expected.equals(current) || pending.test(neighbor)) {
                        return false;
                    }
                }
            }
        }
        // Planned air is not a wall: open waterfalls and other exposed designs are allowed.
        return true;
    }
}
