package me.aleksilassila.litematica.printer.guide.guides;

import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GuidePlacementRulesTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void stairsUseAllLateralSupportsWithCorrectHitHeight() {
        for (Half half : Half.values()) {
            var sides = GuidePlacementRules.stairSides(half);
            assertEquals(5, sides.size());
            Direction vertical = half == Half.TOP ? Direction.UP : Direction.DOWN;
            assertEquals(Vec3.ZERO, sides.get(vertical));
            assertFalse(sides.containsKey(vertical.getOpposite()));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                double y = 0.5 + sides.get(side).y * 0.5;
                assertTrue(half == Half.TOP ? y > 0.5 && y < 1 : y > 0 && y < 0.5);
            }
        }
    }

    @Test
    void trapdoorsUseOnlyTheCorrectLateralSupportForAllFacings() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (Half half : Half.values()) {
                var sides = GuidePlacementRules.trapdoorSides(facing, half);
                assertEquals(2, sides.size());
                assertTrue(sides.containsKey(facing.getOpposite()));
                assertFalse(sides.containsKey(facing));
                assertEquals(Vec3.ZERO, sides.get(half == Half.TOP ? Direction.UP : Direction.DOWN));
                assertEquals(half == Half.TOP ? 0.75 : -0.75, sides.get(facing.getOpposite()).y);
            }
        }
    }

    @Test
    void bedRequiresMatchingHeadAndAvailableCell() {
        var foot = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.PART, BedPart.FOOT)
                .setValue(BedBlock.FACING, Direction.NORTH);
        var head = foot.setValue(BedBlock.PART, BedPart.HEAD);
        assertTrue(GuidePlacementRules.bedHeadReady(foot, head, Blocks.AIR.defaultBlockState()));
        assertFalse(GuidePlacementRules.bedHeadReady(foot, head, Blocks.STONE.defaultBlockState()));
        assertFalse(GuidePlacementRules.bedHeadReady(foot, head, Blocks.WATER.defaultBlockState()));
        assertFalse(GuidePlacementRules.bedHeadReady(foot, head.setValue(BedBlock.FACING, Direction.SOUTH),
                Blocks.AIR.defaultBlockState()));
        assertFalse(GuidePlacementRules.bedHeadReady(foot, foot, Blocks.AIR.defaultBlockState()));
    }

    @Test
    void tallPlantsRequirePlannedUpperHalfAndAir() {
        var lower = Blocks.TALL_GRASS.defaultBlockState()
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
        var upper = lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
        assertTrue(GuidePlacementRules.plantUpperReady(lower, upper, Blocks.AIR.defaultBlockState()));
        assertFalse(GuidePlacementRules.plantUpperReady(lower, upper, Blocks.STONE.defaultBlockState()));
        assertFalse(GuidePlacementRules.plantUpperReady(lower, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState()));
        assertFalse(GuidePlacementRules.plantUpperReady(upper, upper, Blocks.AIR.defaultBlockState()));
    }

    @Test
    void perpendicularGateMustNotKeepToggling() {
        for (boolean open : new boolean[]{true, false}) {
            assertFalse(GuidePlacementRules.gateCanAdjust(Direction.NORTH, Direction.EAST, open, !open));
            assertTrue(GuidePlacementRules.gateCanAdjust(Direction.NORTH, Direction.SOUTH, open, open));
            assertTrue(GuidePlacementRules.gateCanAdjust(Direction.NORTH, Direction.NORTH, open, !open));
            assertFalse(GuidePlacementRules.gateCanAdjust(Direction.NORTH, Direction.NORTH, open, open));
        }
    }

    private static BlockState wire(RedstoneSide side) {
        return Blocks.REDSTONE_WIRE.defaultBlockState()
                .setValue(BlockStateProperties.NORTH_REDSTONE, side)
                .setValue(BlockStateProperties.EAST_REDSTONE, side)
                .setValue(BlockStateProperties.SOUTH_REDSTONE, side)
                .setValue(BlockStateProperties.WEST_REDSTONE, side);
    }

    @Test
    void isolatedWireTogglesBothWaysButNotArbitraryConnectedShapes() {
        var dot = wire(RedstoneSide.NONE);
        var cross = wire(RedstoneSide.SIDE);
        var connected = dot.setValue(BlockStateProperties.NORTH_REDSTONE, RedstoneSide.UP);
        assertTrue(GuidePlacementRules.wireCanToggle(dot, cross));
        assertTrue(GuidePlacementRules.wireCanToggle(cross, dot));
        assertFalse(GuidePlacementRules.wireCanToggle(dot, connected));
        assertFalse(GuidePlacementRules.wireCanToggle(cross, cross));
    }

    @Test
    void railRepairWaitsForCorrectNeighborTypeNotJustAnyRail() {
        var rail = Blocks.RAIL.defaultBlockState();
        assertTrue(GuidePlacementRules.railConnectionReady(rail, rail));
        assertFalse(GuidePlacementRules.railConnectionReady(rail, Blocks.POWERED_RAIL.defaultBlockState()));
        assertFalse(GuidePlacementRules.railConnectionReady(rail, Blocks.AIR.defaultBlockState()));
        assertTrue(GuidePlacementRules.railConnectionReady(Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState()));
    }
}
