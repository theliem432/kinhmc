package dev.kingbuilder.autobuild;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** World interaction layer. Uses normal client interaction APIs; no raw packets. */
public final class InteractionController {
    private final Minecraft mc = Minecraft.getInstance();

    public boolean breakBlock(BlockPos pos) {
        if (mc.gameMode == null || mc.player == null) return false;
        return mc.gameMode.destroyBlock(pos);
    }

    public boolean placeAt(BlockPos pos) {
        if (mc.gameMode == null || mc.player == null || mc.level == null) return false;
        LocalPlayer p = mc.player;
        for (Direction face : Direction.values()) {
            BlockPos support = pos.relative(face.getOpposite());
            if (mc.level.getBlockState(support).getCollisionShape(mc.level, support).isEmpty()) continue;
            Vec3 hit = Vec3.atCenterOf(support).add(face.getStepX() * 0.45, face.getStepY() * 0.45, face.getStepZ() * 0.45);
            aimAt(hit);
            BlockHitResult result = new BlockHitResult(hit, face, support, false);
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, result);
            if (!mc.level.getBlockState(pos).isAir()) return true;
        }
        return false;
    }

    public void aimAtBlock(BlockPos pos) {
        aimAt(Vec3.atCenterOf(pos));
    }

    public void aimAt(Vec3 point) {
        if (mc.player == null) return;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 d = point.subtract(eye);
        double horizontal = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(d.y, horizontal)));
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
    }
}
