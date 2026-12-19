package dev.kingbuilder.autobuild;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public record TemporaryBlock(BlockPos pos, BlockState placed) {}
