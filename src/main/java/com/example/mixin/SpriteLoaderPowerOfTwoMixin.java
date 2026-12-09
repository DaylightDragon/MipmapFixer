package com.example.mixin;

import com.example.mixininterfaces.IResizer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.Executor;

@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderPowerOfTwoMixin {
    @Inject(method = "stitch", at = @At("HEAD"))
    private void mod$upscaleNonPowerOfTwoSprites(
            List<SpriteContents> sprites,
            int maxMipmapLevels,
            Executor executor,
            CallbackInfoReturnable<?> cir
    ) {
        int minAllowedSize = 1 << maxMipmapLevels;

        for (SpriteContents sprite : sprites) {
            // Пропускаем анимированные спрайты, чтобы не сбить сетку кадров (fullWidth / frameSize),
            // либо обрабатывай их отдельно с учётом числа кадров
            //? if >=1.21.9
            //if (sprite.isAnimated()) {
            //? if <=1.21.8
            if(((SpriteContentsAccessor) sprite).mipmapfixer$animatedTexture() != null) {
                continue;
            }

            int targetW = Math.max(Mth.smallestEncompassingPowerOfTwo(sprite.width()), minAllowedSize);
            int targetH = Math.max(Mth.smallestEncompassingPowerOfTwo(sprite.height()), minAllowedSize);

            if (targetW != sprite.width() || targetH != sprite.height()) {
                ((IResizer) sprite).mod$resizeToPowerOfTwo(targetW, targetH);
            }
        }
    }
}
