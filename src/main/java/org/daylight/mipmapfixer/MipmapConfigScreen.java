package org.daylight.mipmapfixer;

import net.minecraft.client.Minecraft;
//? if >=26.1
//import net.minecraft.client.gui.GuiGraphicsExtractor;
//? else
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.daylight.mipmapfixer.data.MipmapConfigStorage;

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

        CycleButton<Boolean> fixActiveButton = CycleButton
                //? if >= 1.21.11 {
                /*.booleanBuilder(
                        Component.translatable("options.on"),
                        Component.translatable("options.off"),
                        this.fixActive
                )
                *///? else {
                .booleanBuilder(
                        Component.translatable("options.on"),
                        Component.translatable("options.off"))
                .withInitialValue(this.fixActive)
                //?}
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

    // no NonNull because it sometimes breaks as a dependency

    @Override
    //? if >= 26.1
    //public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    //? else
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        //? if <1.21.6 {
        //? if >= 1.20.2
        //this.renderBackground(graphics, mouseX, mouseY, partialTick);
        //? else
        this.renderBackground(graphics);
        //? }

        //? if >= 26.1
        //super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        //? else
        super.render(graphics, mouseX, mouseY, partialTick);

        int leftX = (this.width - ROW_WIDTH) / 2;
        int textX = leftX + 4;
        int textY = 48 + (WIDGET_HEIGHT - this.font.lineHeight) / 2;

        graphics.
            /*? if >=26.1 *//*text*//*? else */drawString
        (
                this.font,
                Component.translatable("mipmapfixer.configuration.fixActive"),
                textX,
                textY,
                0xFFFFFFFF,
                false
        );
        graphics.
            /*? if >=26.1 *//*centeredText*//*? else */drawCenteredString
                (this.font, this.title, this.width / 2, 16, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        boolean changed = this.fixActive != this.initialFixActive;
        if (changed) {
            MipmapConfigStorage.saveFixActive(this.fixActive);
            reloadResourcePacks();
        }

        if (this.minecraft != null) {
            this.minecraft.
                    /*? if >=1.21.9 *//*setScreenAndShow*//*? else */setScreen
                    (this.parent);
        } else {
            super.onClose();
        }
    }

    private static void reloadResourcePacks() {
        Minecraft.getInstance().reloadResourcePacks();
    }
}
