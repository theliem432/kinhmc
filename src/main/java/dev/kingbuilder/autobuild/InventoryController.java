package dev.kingbuilder.autobuild;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Inventory helper. It never mutates the player's inventory directly. */
public final class InventoryController {
    private final Minecraft mc = Minecraft.getInstance();

    public boolean selectFor(BlockState wanted) {
        if (mc.player == null) return false;
        Item wantedItem = wanted.getBlock().asItem();
        if (wantedItem == null) return false;
        Inventory inv = mc.player.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (!stack.isEmpty() && stack.getItem() == wantedItem) {
                inv.setSelectedSlot(slot);
                return true;
            }
        }
        return false;
    }

    public int findAnySlot(Item item) {
        if (mc.player == null || item == null) return -1;
        Inventory inv = mc.player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            if (!inv.getItem(slot).isEmpty() && inv.getItem(slot).getItem() == item) return slot;
        }
        return -1;
    }

    public boolean hasInInventory(BlockState wanted) {
        if (mc.player == null) return false;
        Item item = wanted.getBlock().asItem();
        return item != null && findAnySlot(item) >= 0;
    }

    /** Finds a usable full block in the hotbar for temporary support. */
    public Block findSupportBlock(BlockState avoid) {
        if (mc.player == null) return null;
        Inventory inv = mc.player.getInventory();
        Block avoidBlock = avoid == null ? null : avoid.getBlock();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) continue;
            Block block = blockItem.getBlock();
            if (block == avoidBlock) continue;
            if (block.defaultBlockState().isAir()) continue;
            return block;
        }
        return null;
    }

    public boolean selectBlock(Block block) {
        if (block == null || mc.player == null) return false;
        Item item = block.asItem();
        if (item == null) return false;
        return selectItem(item);
    }

    private boolean selectItem(Item item) {
        Inventory inv = mc.player.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (!stack.isEmpty() && stack.getItem() == item) {
                inv.setSelectedSlot(slot);
                return true;
            }
        }
        return false;
    }
}
