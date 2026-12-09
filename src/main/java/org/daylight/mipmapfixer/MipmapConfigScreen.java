package org.daylight.mipmapfixer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.daylight.mipmapfixer.data.MipmapConfigStorage;
import org.jspecify.annotations.NonNull;

public class MipmapConfigScreen extends Screen {
    private static final int ROW_WIDTH = 310;
    private static final int LABEL_WIDTH = 200;
    private static final int WIDGET_WIDTH = 100;
    private static final int WIDGET_HEIGHT = 20;
    private static final int GAP = 10;

    private final Screen parent;
    private final boolean initialFixActive;
    private boolean fixActive;

    public MipmapConfigScreen(Screen parent) {
        super(Component.translatable("mipmapfixer.configuration.title"));
        this.parent = parent;
        this.initialFixActive = MipmapConfigStorage.isFixActive();
        this.fixActive = this.initialFixActive;
    }

    @Override
    protected void init() {
        int leftX = (this.width - ROW_WIDTH) / 2;
        int widgetX = leftX + LABEL_WIDTH + GAP;
        int rowY = 48;

        CycleButton<Boolean> fixActiveButton = CycleButton.booleanBuilder(
                        Component.translatable("options.on"),
                        Component.translatable("options.off"),
                        this.fixActive
                )
                .displayOnlyValue()
                .create(
                        widgetX,
                        rowY,
                        WIDGET_WIDTH,
                        WIDGET_HEIGHT,
                        Component.empty(),
                        (button, value) -> this.fixActive = value
                );

        this.addRenderableWidget(fixActiveButton);

        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                        .bounds(this.width / 2 - 100, this.height - 28, 200, WIDGET_HEIGHT)
                        .build()
        );
    }


    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //? if <1.21.6 {
        /*this.extractBackground(graphics, mouseX, mouseY, partialTick);
        *///? }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int leftX = (this.width - ROW_WIDTH) / 2;
        int textX = leftX + 4;
        int textY = 48 + (WIDGET_HEIGHT - this.font.lineHeight) / 2;

        //? if >=1.21.11 {
        graphics.text(
                this.font,
                Component.translatable("mipmapfixer.configuration.fixActive"),
                textX,
                textY,
                0xFFFFFFFF,
                false
        );
        graphics.centeredText(this.font, this.title, this.width / 2, 16, 0xFFFFFFFF);
        //? } else {
        /*graphics.text(
                this.font,
                Component.translatable("mipmapfixer.configuration.fixActive"),
                textX,
                textY,
                0xFFFFFF,
                false
        );
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        *///? }
    }

    @Override
    public void onClose() {
        boolean changed = this.fixActive != this.initialFixActive;
        if (changed) {
            MipmapConfigStorage.saveFixActive(this.fixActive);
            reloadResourcePacks();
        }

        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        } else {
            super.onClose();
        }
    }

    private static void reloadResourcePacks() {
        Minecraft.getInstance().reloadResourcePacks();
    }
}
