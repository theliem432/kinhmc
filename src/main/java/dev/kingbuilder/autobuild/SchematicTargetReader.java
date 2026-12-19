package dev.kingbuilder.autobuild;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Reads the selected Litematica placement, including per-region mirror/rotation. */
public final class SchematicTargetReader {
    public List<BuildBlock> readSelected() {
        SchematicPlacement placement = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
        if (placement == null || !placement.isEnabled()) return List.of();

        LitematicaSchematic schematic = placement.getSchematic();
        List<BuildBlock> result = new ArrayList<>();

        for (SubRegionPlacement region : placement.getAllSubRegionsPlacements()) {
            if (!region.isEnabled()) continue;
            LitematicaBlockStateContainer container = schematic.getSubRegionContainer(region.getName());
            BlockPos size = new BlockPos(container.getSize().getX(), container.getSize().getY(), container.getSize().getZ());
            BlockPos origin = region.getPos();
            Rotation rotation = region.getRotation();
            Mirror mirror = region.getMirror();

            for (int y = 0; y < size.getY(); y++) {
                for (int z = 0; z < size.getZ(); z++) {
                    for (int x = 0; x < size.getX(); x++) {
                        BlockState wanted = container.get(x, y, z);
                        if (wanted.isAir() || wanted.is(Blocks.STRUCTURE_VOID)) continue;

                        int mx = x;
                        int mz = z;
                        if (mirror == Mirror.FRONT_BACK) mx = size.getX() - 1 - mx;
                        else if (mirror == Mirror.LEFT_RIGHT) mz = size.getZ() - 1 - mz;

                        int tx;
                        int tz;
                        switch (rotation) {
                            case CLOCKWISE_90 -> {
                                tx = size.getZ() - 1 - mz;
                                tz = mx;
                            }
                            case CLOCKWISE_180 -> {
                                tx = size.getX() - 1 - mx;
                                tz = size.getZ() - 1 - mz;
                            }
                            case COUNTERCLOCKWISE_90 -> {
                                tx = mz;
                                tz = size.getX() - 1 - mx;
                            }
                            default -> {
                                tx = mx;
                                tz = mz;
                            }
                        }

                        BlockState transformed = wanted.mirror(mirror).rotate(rotation);
                        result.add(new BuildBlock(origin.offset(tx, y, tz), transformed));
                    }
                }
            }
        }
        return result;
    }
}
