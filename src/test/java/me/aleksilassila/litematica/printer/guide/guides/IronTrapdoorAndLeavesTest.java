package me.aleksilassila.litematica.printer.guide.guides;

import me.aleksilassila.litematica.printer.printer.action.IronTrapdoorDebugAction;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IronTrapdoorAndLeavesTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void debugStickOnlyTargetsIronTrapdoorAndAllowedProperties() {
        var current = Blocks.IRON_TRAPDOOR.defaultBlockState();
        assertSame(TrapDoorBlock.FACING, IronTrapdoorDebugAction.nextProperty(
                current.setValue(TrapDoorBlock.FACING, current.getValue(TrapDoorBlock.FACING).getOpposite()), current));
        assertSame(TrapDoorBlock.HALF, IronTrapdoorDebugAction.nextProperty(
                current.setValue(TrapDoorBlock.HALF, Half.TOP), current.setValue(TrapDoorBlock.HALF, Half.BOTTOM)));
        assertSame(BlockStateProperties.OPEN, IronTrapdoorDebugAction.nextProperty(
                current.setValue(BlockStateProperties.OPEN, true), current.setValue(BlockStateProperties.OPEN, false)));
        assertNull(IronTrapdoorDebugAction.nextProperty(Blocks.OAK_TRAPDOOR.defaultBlockState(), current));
        assertNull(IronTrapdoorDebugAction.nextProperty(current.setValue(BlockStateProperties.WATERLOGGED, true), current));
        assertNull(IronTrapdoorDebugAction.nextProperty(current.setValue(BlockStateProperties.POWERED, true), current));
    }

    @Test
    void selectedPropertyMustMatchTheHeldDebugStick() {
        var stick = IronTrapdoorDebugAction.stackFor(BlockStateProperties.OPEN);
        assertTrue(IronTrapdoorDebugAction.selects(stick, BlockStateProperties.OPEN));
        assertFalse(IronTrapdoorDebugAction.selects(stick, TrapDoorBlock.HALF));
        assertFalse(IronTrapdoorDebugAction.selects(new ItemStack(Items.STICK), BlockStateProperties.OPEN));
        assertThrows(IllegalArgumentException.class, () -> IronTrapdoorDebugAction.stackFor(BlockStateProperties.POWERED));
    }

    @Test
    void naturalLeavesWaitForCorrectDistance() {
        var goal = Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, false).setValue(LeavesBlock.DISTANCE, 2);
        assertTrue(LeavesGuide.naturalReady(goal, 2));
        assertFalse(LeavesGuide.naturalReady(goal, 7));
        assertFalse(LeavesGuide.naturalReady(goal.setValue(LeavesBlock.DISTANCE, 7), 7));
        assertEquals(1, LeavesGuide.neighborDistance(side -> side == Direction.DOWN
                ? Blocks.OAK_LOG.defaultBlockState() : Blocks.AIR.defaultBlockState()));
        assertEquals(3, LeavesGuide.neighborDistance(side -> side == Direction.NORTH
                ? goal : Blocks.AIR.defaultBlockState()));
    }

    @Test
    void distinguishPersistenceFromDynamicDistance() {
        var goal = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false)
                .setValue(LeavesBlock.DISTANCE, 2);
        assertFalse(LeavesGuide.persistenceMismatch(goal, goal.setValue(LeavesBlock.DISTANCE, 7)));
        assertTrue(LeavesGuide.persistenceMismatch(goal, goal.setValue(LeavesBlock.PERSISTENT, true)));
        assertTrue(LeavesGuide.matchesNaturalStack(LeavesGuide.naturalStack(goal), goal));
        assertFalse(LeavesGuide.matchesNaturalStack(new ItemStack(Items.OAK_LEAVES), goal));
    }
}
