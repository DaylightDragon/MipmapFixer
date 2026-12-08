package org.daylight.mipmapfixer.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.daylight.mipmapfixer.mixininterfaces.IResizer;
import org.spongepowered.asm.mixin.*;

@Mixin(SpriteContents.class)
public abstract class SpriteContentsResizeMixin implements IResizer {
    @Shadow @Final @Mutable
    private int width;

    @Shadow @Final @Mutable
    private int height;

    @Shadow @Final @Mutable
    private NativeImage originalImage;

    @Shadow
    public NativeImage[] byMipLevel;

    @Unique
    @Override
    public void mod$resizeToPowerOfTwo(int newWidth, int newHeight) {
        if (this.width == newWidth && this.height == newHeight) {
            return;
        }

        NativeImage oldImage = this.originalImage;
        NativeImage resized = new NativeImage(oldImage.format(), newWidth, newHeight, false);

        // Растягиваем исходное изображение на новый размер.
        // Проверь точное имя/параметры метода масштабирования в твоём NativeImage
        // (например, resizeSubRectTo или аналог в Blaze3D).
        oldImage.resizeSubRectTo(0, 0, oldImage.getWidth(), oldImage.getHeight(), resized);

        this.width = newWidth;
        this.height = newHeight;
        this.originalImage = resized;
        this.byMipLevel = new NativeImage[]{this.originalImage};

        // Закрываем старый буфер, чтобы не текла нативная память при F3+T
        oldImage.close();
    }
}
