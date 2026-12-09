package org.daylight.mipmapfixer.mixin;

import org.daylight.mipmapfixer.mixininterfaces.IResizer;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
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
    public void mipmapfixer$resizeToPowerOfTwo(int targetFrameW, int targetFrameH) {
        int oldFrameW = this.width;
        int oldFrameH = this.height;
        if (oldFrameW == targetFrameW && oldFrameH == targetFrameH) {
            return;
        }

        NativeImage oldImage = this.originalImage;
        if (oldImage.format() != NativeImage.Format.RGBA) {
            return;
        }

        int cols = Math.max(1, oldImage.getWidth() / oldFrameW);
        int rows = Math.max(1, oldImage.getHeight() / oldFrameH);

        NativeImage newImage = new NativeImage(
                oldImage.format(),
                targetFrameW * cols,
                targetFrameH * rows,
                false
        );

        for (int cy = 0; cy < rows; cy++) {
            for (int cx = 0; cx < cols; cx++) {
                int srcX = cx * oldFrameW;
                int srcY = cy * oldFrameH;
                int dstX = cx * targetFrameW;
                int dstY = cy * targetFrameH;

                this.mipmapfixer$copyResizedRect(
                        oldImage, srcX, srcY, oldFrameW, oldFrameH,
                        newImage, dstX, dstY, targetFrameW, targetFrameH
                );
            }
        }

        this.width = targetFrameW;
        this.height = targetFrameH;
        this.originalImage = newImage;
        this.byMipLevel = new NativeImage[]{this.originalImage};

        oldImage.close();
    }

    @Unique
    private void mipmapfixer$copyResizedRect(
            NativeImage src, int srcX, int srcY, int srcW, int srcH,
            NativeImage dst, int dstX, int dstY, int dstW, int dstH
    ) {
        if (srcW == dstW && srcH == dstH) {
            src.copyRect(dst, srcX, srcY, dstX, dstY, srcW, srcH, false, false);
            return;
        }

        NativeImage srcFrame = new NativeImage(src.format(), srcW, srcH, false);
        NativeImage dstFrame = new NativeImage(dst.format(), dstW, dstH, false);
        try {
            src.copyRect(srcFrame, srcX, srcY, 0, 0, srcW, srcH, false, false);
            srcFrame.resizeSubRectTo(0, 0, srcW, srcH, dstFrame);
            dstFrame.copyRect(dst, 0, 0, dstX, dstY, dstW, dstH, false, false);
        } finally {
            dstFrame.close();
            srcFrame.close();
        }
    }
}
