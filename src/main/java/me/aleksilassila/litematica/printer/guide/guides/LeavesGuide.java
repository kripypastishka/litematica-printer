package me.aleksilassila.litematica.printer.guide.guides;

import me.aleksilassila.litematica.printer.config.Configs;
import me.aleksilassila.litematica.printer.enums.BlockMatchResult;
import me.aleksilassila.litematica.printer.guide.Guide;
import me.aleksilassila.litematica.printer.guide.Result;
import me.aleksilassila.litematica.printer.printer.SchematicBlockContext;
import me.aleksilassila.litematica.printer.printer.action.Action;
import me.aleksilassila.litematica.printer.runtime.RuntimeAccess;
import me.aleksilassila.litematica.printer.utils.InteractionUtils;
import me.aleksilassila.litematica.printer.utils.ConfigUtils;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/** Leaves have server-derived distance and a separate persistence flag. */
public final class LeavesGuide extends Guide {
    private static final int MAX_REPAIRS = 4096;
    private static final Map<ClientLevel, LinkedHashMap<BlockPos, BlockState>> repaired = new WeakHashMap<>();

    public LeavesGuide(SchematicBlockContext context) { super(context); }

    private boolean notRepaired() {
        var world = repaired.get(level);
        return world == null || !requiredState.equals(world.get(blockPos));
    }

    private void markRepair() {
        var world = repaired.computeIfAbsent(level, ignored -> new LinkedHashMap<>());
        world.remove(blockPos);
        world.put(blockPos.immutable(), requiredState);
        if (world.size() > MAX_REPAIRS) world.remove(world.keySet().iterator().next());
    }

    static int neighborDistance(Function<Direction, BlockState> neighbor) {
        int distance = 7;
        for (Direction side : Direction.values()) {
            BlockState state = neighbor.apply(side);
            //#if MC >= 260300
            //$$ if (state.is(BlockTags.PREVENTS_NEARBY_LEAF_DECAY)) return 1;
            //#else
            if (state.is(BlockTags.LOGS)) return 1;
            //#endif
            if (state.getBlock() instanceof LeavesBlock && state.hasProperty(LeavesBlock.DISTANCE)) {
                distance = Math.min(distance, state.getValue(LeavesBlock.DISTANCE) + 1);
            }
        }
        return distance;
    }

    static boolean persistenceMismatch(BlockState goal, BlockState actual) {
        return goal.getBlock() instanceof LeavesBlock && goal.getBlock() == actual.getBlock()
                && goal.getValue(LeavesBlock.PERSISTENT) != actual.getValue(LeavesBlock.PERSISTENT);
    }

    static boolean naturalReady(BlockState goal, int distance) {
        return goal.getBlock() instanceof LeavesBlock && !goal.getValue(LeavesBlock.PERSISTENT)
                && distance < 7 && distance == goal.getValue(LeavesBlock.DISTANCE);
    }

    static ItemStack naturalStack(BlockState goal) {
        ItemStack stack = new ItemStack(goal.getBlock().asItem());
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY
                .with(LeavesBlock.PERSISTENT, false));
        return stack;
    }

    static boolean matchesNaturalStack(ItemStack stack, BlockState goal) {
        if (!stack.is(goal.getBlock().asItem())) return false;
        var props = stack.get(DataComponents.BLOCK_STATE);
        // Only the persistence override is needed; distance must be recalculated by the world.
        return props != null && props.equals(BlockItemStateProperties.EMPTY.with(LeavesBlock.PERSISTENT, false));
    }

    private boolean creative() {
        return client.player != null && client.player.getAbilities().instabuild;
    }

    private boolean readyForNatural() {
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = blockPos.relative(direction);
            if (!level.hasChunk(neighbor.getX() >> 4, neighbor.getZ() >> 4)
                    || RuntimeAccess.get().hudStats().isPrintPlacementPending(neighbor)) return false;
        }
        return naturalReady(requiredState, neighborDistance(direction -> level.getBlockState(blockPos.relative(direction))));
    }

    @Override protected Result onBuildActionMissingBlock(BlockMatchResult state) {
        if (!requiredState.getValue(LeavesBlock.PERSISTENT) && creative()
                && requiredState.getValue(LeavesBlock.DISTANCE) < 7) {
            // Build logs/inner leaves first; otherwise natural leaves can decay before the tree is ready.
            if (!readyForNatural()) return Result.SKIP;
            return Result.success(new Action().setItem(requiredBlock.asItem())
                    .setRequiredCreativeStack(naturalStack(requiredState))
                    .setRequiredStackPredicate(stack -> matchesNaturalStack(stack, requiredState)));
        }
        // Survival item placement makes persistent leaves. Use ordinary placement rather
        // than faking a match or making unsupported natural leaves decay.
        return Result.PASS;
    }

    @Override protected Result onBuildActionWrongState(BlockMatchResult state) {
        // Distance alone is not repaired by breaking leaves. The server updates it from neighbors.
        if (!persistenceMismatch(requiredState, currentState)) return Result.SKIP;
        // Respect the existing opt-in destructive repair setting. Do not remove wet leaves
        // or attempt a natural state that cannot survive or cannot be recreated in this mode.
        if (!creative() || !notRepaired() || !Configs.Print.BREAK_WRONG_STATE_BLOCK.getBooleanValue()
                || !currentState.getFluidState().isEmpty() || !requiredState.getFluidState().isEmpty()
                || !requiredState.getValue(LeavesBlock.PERSISTENT) && !readyForNatural()
                || !InteractionUtils.canBreakBlock(blockPos) || !InteractionUtils.breakRestriction(currentState)) {
            return Result.SKIP;
        }
        // Validate the same goal and live leaf state again if the existing break queue is delayed.
        InteractionUtils.getRuntime().add(blockPos, () -> ConfigUtils.isEnable() && ConfigUtils.isPrintMode()
                && creative() && notRepaired() && client.level == level
                && ConfigUtils.canInteracted(blockPos)
                && Configs.Print.BREAK_WRONG_STATE_BLOCK.getBooleanValue()
                && schematic.getBlockState(blockPos).equals(requiredState)
                && level.getBlockState(blockPos).equals(currentState)
                && (requiredState.getValue(LeavesBlock.PERSISTENT) || readyForNatural())
                && InteractionUtils.canBreakBlock(blockPos) && InteractionUtils.breakRestriction(currentState), this::markRepair);
        return Result.SKIP;
    }
}
