package me.aleksilassila.litematica.printer.guide.guides;

import me.aleksilassila.litematica.printer.utils.minecraft.FluidContainment;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class FluidContainmentTest {
    private static final BlockPos SOURCE = new BlockPos(0, 64, 0);
    private final Map<BlockPos, BlockState> planned = new HashMap<>();
    private final Map<BlockPos, BlockState> actual = new HashMap<>();

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private boolean ready(BlockState source, Predicate<BlockPos> readable, Predicate<BlockPos> pending) {
        planned.put(SOURCE, source);
        return FluidContainment.isReady(SOURCE, source,
                pos -> planned.getOrDefault(pos, Blocks.AIR.defaultBlockState()),
                pos -> actual.getOrDefault(pos, Blocks.AIR.defaultBlockState()), readable, pending);
    }

    @Test
    void waterWaitsForFloorAndWallAndConfirmation() {
        var water = Blocks.WATER.defaultBlockState();
        var stone = Blocks.STONE.defaultBlockState();
        planned.put(SOURCE.below(), stone);
        planned.put(SOURCE.east(), stone);
        assertFalse(ready(water, p -> true, p -> false));
        actual.put(SOURCE.below(), stone);
        assertFalse(ready(water, p -> true, p -> false));
        actual.put(SOURCE.east(), stone);
        assertFalse(ready(water, p -> true, SOURCE.east()::equals));
        assertTrue(ready(water, p -> true, p -> false));
    }

    @Test
    void lavaWaitsForRemoteBoundaryAlongIntendedFlow() {
        var lava = Blocks.LAVA.defaultBlockState();
        var wall = SOURCE.east().east();
        planned.put(SOURCE.east(), lava.setValue(LiquidBlock.LEVEL, 1));
        planned.put(wall, Blocks.STONE.defaultBlockState());
        assertFalse(ready(lava, p -> true, p -> false));
        actual.put(wall, Blocks.STONE.defaultBlockState());
        assertTrue(ready(lava, p -> true, p -> false));
        actual.remove(wall);
        assertFalse(ready(lava, p -> true, p -> false));
    }

    @Test
    void openWaterfallDoesNotRequireUnplannedWalls() {
        var water = Blocks.WATER.defaultBlockState();
        planned.put(SOURCE.below(), water.setValue(LiquidBlock.LEVEL, 8));
        assertTrue(ready(water, p -> true, p -> false));
        assertFalse(ready(water, p -> !p.equals(SOURCE.below()), p -> false));
    }

    @Test
    void oppositeFluidAndWrongBoundaryBlockPouring() {
        var lava = Blocks.LAVA.defaultBlockState();
        actual.put(SOURCE.east(), Blocks.WATER.defaultBlockState());
        assertFalse(ready(lava, p -> true, p -> false));
        actual.clear();
        planned.put(SOURCE.east(), Blocks.STONE.defaultBlockState());
        actual.put(SOURCE.east(), Blocks.DIRT.defaultBlockState());
        assertFalse(ready(lava, p -> true, p -> false));
    }
}
