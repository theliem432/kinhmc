package dev.kingbuilder;

import dev.kingbuilder.autobuild.SmartBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small vanilla screen: RShift opens it, no external GUI framework required. */
public final class KingBuilderScreen extends Screen {
    private final SmartBuilder builder = KingBuilderClient.BUILDER;

    public KingBuilderScreen() {
        super(Component.literal("KingBuilder"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 36;
        addRenderableWidget(Button.builder(label(), b -> builder.toggle())
            .bounds(cx - 100, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Stop + cleanup"), b -> builder.stop())
            .bounds(cx - 100, y + 26, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
            .bounds(cx - 100, y + 52, 200, 20).build());
    }

    private Component label() {
        return Component.literal(builder.state() == SmartBuilder.State.IDLE || builder.state() == SmartBuilder.State.DONE
            ? "Start AutoBuild" : "Pause/Resume AutoBuild");
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // Do not call Screen.renderBackground() here. On Minecraft 1.21.11
        // it can trigger the frame blur pass, which is already handled by
        // the screen rendering pipeline. Calling it from this custom screen
        // can result in "Can only blur once per frame".
        graphics.fill(0, 0, this.width, this.height, 0xC0101010);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 78, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.literal(
            "State: " + builder.state() + " | Remaining: " + builder.remaining() + " | Temp: " + builder.temporaryCount()),
            this.width / 2, this.height / 2 - 58, 0xD0D0D0);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }
}
