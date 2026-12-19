package dev.kingbuilder.autobuild;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Orders targets bottom-up and provides safe obstacle/support helpers. */
public final class BuildPlanner {
    public List<BuildBlock> plan(Level level, List<BuildBlock> targets) {
        List<BuildBlock> result = new ArrayList<>();
        for (BuildBlock target : targets) {
            if (!level.getBlockState(target.pos()).equals(target.wanted())) result.add(target);
        }
        // Bottom-up first, then closest-to-player-independent deterministic order.
        result.sort(Comparator.comparingInt((BuildBlock b) -> b.pos().getY())
            .thenComparingInt(b -> b.pos().getX())
            .thenComparingInt(b -> b.pos().getZ()));
        return result;
    }

    public boolean isWrong(Level level, BuildBlock target) {
        return !level.getBlockState(target.pos()).equals(target.wanted());
    }

    public boolean needsTemporarySupport(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }

    public boolean isLeafObstacle(BlockState state) {
        return state.is(BlockTags.LEAVES);
    }
}
