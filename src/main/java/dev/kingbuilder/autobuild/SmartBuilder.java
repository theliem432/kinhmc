package dev.kingbuilder.autobuild;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Clean-room Smart AutoBuild controller. */
public final class SmartBuilder {
    public enum State { IDLE, PLAN, NAVIGATE, SUPPORT, CORRECT, PLACE, VERIFY, CLEANUP, DONE, ERROR }

    private final Minecraft mc = Minecraft.getInstance();
    private final BuildPlanner planner = new BuildPlanner();
    private final PathPlanner pathPlanner = new PathPlanner();
    private final SchematicTargetReader reader = new SchematicTargetReader();
    private final InteractionController interaction = new InteractionController();
    private final InventoryController inventory = new InventoryController();
    private final MovementController movement = new MovementController();
    private final List<TemporaryBlock> temporary = new ArrayList<>();
    private final Set<BlockPos> tempPositions = new HashSet<>();
    private List<BuildBlock> plan = List.of();
    private int index;
    private int retryTicks;
    private State state = State.IDLE;

    public void startFromSelectedSchematic() {
        if (mc.level == null || mc.player == null) return;
        plan = planner.plan(mc.level, reader.readSelected());
        index = 0;
        retryTicks = 0;
        state = plan.isEmpty() ? State.DONE : State.NAVIGATE;
    }

    public void toggle() {
        if (state == State.IDLE || state == State.DONE || state == State.ERROR) {
            startFromSelectedSchematic();
        } else {
            state = State.IDLE;
            movement.stop();
        }
    }

    public void stop() {
        state = State.CLEANUP;
        movement.stop();
        cleanupTemporary();
        plan = List.of();
        index = 0;
        retryTicks = 0;
        state = State.IDLE;
    }

    public void tick() {
        if (mc.level == null || mc.player == null || state == State.IDLE || state == State.DONE || state == State.ERROR) {
            movement.stop();
            return;
        }
        if (index >= plan.size()) {
            state = State.CLEANUP;
            movement.stop();
            cleanupTemporary();
            state = State.DONE;
            return;
        }

        BuildBlock target = plan.get(index);
        Level level = mc.level;
        BlockState current = level.getBlockState(target.pos());

        if (!planner.isWrong(level, target)) {
            index++;
            retryTicks = 0;
            return;
        }

        // If a schematic target was replaced by foliage or another wrong block, correct it first.
        if (!current.isAir() && planner.isLeafObstacle(current) && !current.equals(target.wanted())) {
            if (withinInteractionRange(target.pos())) interaction.breakBlock(target.pos());
            else navigateTo(target.pos());
            return;
        }

        if (!inventory.selectFor(target.wanted())) {
            // We deliberately do not mutate the player's inventory or fake a slot swap.
            // The build pauses cleanly if the required item exists only outside the hotbar.
            state = State.ERROR;
            movement.stop();
            return;
        }

        if (planner.needsTemporarySupport(level, target.pos()) && !isTargetInRemainingPlan(target.pos())) {
            if (buildTemporarySupport(target)) return;
        }

        BlockPos stand = findStandPosition(level, target.pos());
        if (stand == null) {
            state = State.SUPPORT;
            if (tryClearNearbyLeaf(target.pos())) return;
            if (++retryTicks > 100) state = State.ERROR;
            return;
        }

        if (mc.player.blockPosition().distManhattan(stand) > 1) {
            state = State.NAVIGATE;
            List<BlockPos> path = pathPlanner.findPath(level, mc.player.blockPosition(), stand, 18, 8);
            if (path.isEmpty()) {
                if (tryClearNearbyLeaf(target.pos())) return;
                if (++retryTicks > 100) state = State.ERROR;
                return;
            }
            retryTicks = 0;
            BlockPos next = path.size() > 1 ? path.get(1) : stand;
            movement.moveToward(next);
            return;
        }

        movement.stop();
        state = State.CORRECT;
        current = level.getBlockState(target.pos());
        if (!current.isAir() && !current.equals(target.wanted())) {
            interaction.breakBlock(target.pos());
            return;
        }

        state = State.PLACE;
        interaction.aimAtBlock(target.pos());
        if (!interaction.placeAt(target.pos())) {
            if (++retryTicks > 60) state = State.ERROR;
            return;
        }

        state = State.VERIFY;
        if (!planner.isWrong(level, target)) {
            index++;
            retryTicks = 0;
        } else if (++retryTicks > 60) {
            state = State.ERROR;
        }
    }

    private boolean buildTemporarySupport(BuildBlock target) {
        Level level = mc.level;
        BlockPos supportPos = target.pos().below();
        if (tempPositions.contains(supportPos)) return false;
        if (!level.getBlockState(supportPos).isAir()) return false;

        Block supportBlock = inventory.findSupportBlock(target.wanted());
        if (supportBlock == null || !inventory.selectBlock(supportBlock)) {
            state = State.ERROR;
            return false;
        }

        BlockPos stand = findStandPosition(level, supportPos);
        if (stand == null) {
            if (++retryTicks > 80) state = State.ERROR;
            return false;
        }
        if (mc.player.blockPosition().distManhattan(stand) > 1) {
            state = State.SUPPORT;
            List<BlockPos> path = pathPlanner.findPath(level, mc.player.blockPosition(), stand, 18, 8);
            if (path.isEmpty()) return false;
            movement.moveToward(path.size() > 1 ? path.get(1) : stand);
            return true;
        }

        movement.stop();
        interaction.aimAtBlock(supportPos);
        if (interaction.placeAt(supportPos)) {
            temporary.add(new TemporaryBlock(supportPos, level.getBlockState(supportPos)));
            tempPositions.add(supportPos.immutable());
            retryTicks = 0;
        }
        return true;
    }

    private boolean tryClearNearbyLeaf(BlockPos around) {
        if (mc.level == null || mc.player == null) return false;
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-1, -1, -1), around.offset(1, 2, 1))) {
            BlockPos immutable = p.immutable();
            BlockState state = mc.level.getBlockState(immutable);
            if (!planner.isLeafObstacle(state) || isTargetInRemainingPlan(immutable)) continue;
            if (withinInteractionRange(immutable)) {
                interaction.breakBlock(immutable);
                return true;
            }
        }
        return false;
    }

    private boolean isTargetInRemainingPlan(BlockPos pos) {
        for (int i = index; i < plan.size(); i++) {
            if (plan.get(i).pos().equals(pos)) return true;
        }
        return false;
    }

    private BlockPos findStandPosition(Level level, BlockPos target) {
        BlockPos[] candidates = {
            target.offset(1, 0, 0), target.offset(-1, 0, 0),
            target.offset(0, 0, 1), target.offset(0, 0, -1),
            target.below()
        };
        for (BlockPos p : candidates) {
            BlockState feet = level.getBlockState(p);
            BlockState head = level.getBlockState(p.above());
            if (!feet.getCollisionShape(level, p).isEmpty()) continue;
            if (!head.getCollisionShape(level, p.above()).isEmpty()) continue;
            if (!level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()) return p;
        }
        return null;
    }

    private void navigateTo(BlockPos target) {
        if (mc.player == null || mc.level == null) return;
        BlockPos stand = findStandPosition(mc.level, target);
        if (stand == null) return;
        List<BlockPos> path = pathPlanner.findPath(mc.level, mc.player.blockPosition(), stand, 18, 8);
        if (!path.isEmpty()) movement.moveToward(path.size() > 1 ? path.get(1) : stand);
    }

    private boolean withinInteractionRange(BlockPos pos) {
        return mc.player != null && mc.player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 20.25;
    }

    private void cleanupTemporary() {
        if (mc.level == null) return;
        for (TemporaryBlock t : temporary) {
            BlockPos pos = t.pos();
            if (mc.level.getBlockState(pos).equals(t.placed())) interaction.breakBlock(pos);
        }
        temporary.clear();
        tempPositions.clear();
    }

    public State state() { return state; }
    public int remaining() { return Math.max(0, plan.size() - index); }
    public int temporaryCount() { return temporary.size(); }
}
