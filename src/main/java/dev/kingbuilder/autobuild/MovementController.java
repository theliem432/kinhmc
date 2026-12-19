package dev.kingbuilder.autobuild;

import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;

/** Drives vanilla movement key mappings; it never creates raw network packets. */
public final class MovementController {
    private final Minecraft mc = Minecraft.getInstance();

    public void stop() {
        if (mc.options == null) return;
        set(mc.options.keyUp, false);
        set(mc.options.keyDown, false);
        set(mc.options.keyLeft, false);
        set(mc.options.keyRight, false);
        set(mc.options.keyJump, false);
        set(mc.options.keySprint, false);
    }

    public void moveToward(BlockPos next) {
        if (mc.player == null || mc.options == null) return;
        double dx = next.getX() + .5 - mc.player.getX();
        double dz = next.getZ() + .5 - mc.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < .18) { stop(); return; }

        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        mc.player.setYRot(yaw);
        mc.player.setYHeadRot(yaw);

        double rad = Math.toRadians(yaw);
        double forward = -(Math.sin(rad) * dx + Math.cos(rad) * dz);
        double strafe = Math.cos(rad) * dx - Math.sin(rad) * dz;
        boolean f = forward > 0.10;
        boolean b = forward < -0.10;
        boolean l = strafe > 0.10;
        boolean r = strafe < -0.10;

        set(mc.options.keyUp, f);
        set(mc.options.keyDown, b);
        set(mc.options.keyLeft, l);
        set(mc.options.keyRight, r);
        set(mc.options.keySprint, dist > 3.0);

        if (next.getY() > mc.player.blockPosition().getY() && mc.player.onGround()) {
            set(mc.options.keyJump, true);
        } else {
            set(mc.options.keyJump, false);
        }
    }

    private static void set(KeyMapping key, boolean down) {
        if (key != null) key.setDown(down);
    }
}
