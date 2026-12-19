package dev.kingbuilder;

import dev.kingbuilder.autobuild.SmartBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class KingBuilderClient implements ClientModInitializer {
    public static final SmartBuilder BUILDER = new SmartBuilder();
    private static boolean rShiftWasDown;

    @Override
    public void onInitializeClient() {
        // RShift is intentionally polled directly so the GUI hotkey has no extra dependency.
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() != null) {
            boolean down = GLFW.glfwGetKey(mc.getWindow().handle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (down && !rShiftWasDown) {
                if (mc.screen == null) mc.setScreen(new KingBuilderScreen());
                else if (mc.screen instanceof KingBuilderScreen) mc.setScreen(null);
            }
            rShiftWasDown = down;
        }
        BUILDER.tick();
    }
}
