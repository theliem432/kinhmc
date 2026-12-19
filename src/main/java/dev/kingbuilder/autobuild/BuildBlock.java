package dev.kingbuilder.autobuild;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public record BuildBlock(BlockPos pos, BlockState wanted) {}
