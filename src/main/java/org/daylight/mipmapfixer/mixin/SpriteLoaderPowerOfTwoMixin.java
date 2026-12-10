package org.daylight.mipmapfixer.mixin;

import org.daylight.mipmapfixer.data.MipmapConfigStorage;
import org.daylight.mipmapfixer.mixininterfaces.IResizer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.Executor;

@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderPowerOfTwoMixin {
    @Final
    @Shadow
    private net.minecraft.resources.ResourceLocation location;

    @Inject(method = "stitch", at = @At("HEAD"))
    private void mipmapfixer$rescueMipmapLevel(
            List<SpriteContents> sprites,
            int maxMipmapLevels,
            Executor executor,
            CallbackInfoReturnable<?> cir
    ) {
        if (maxMipmapLevels <= 0 || sprites.isEmpty() || !MipmapConfigStorage.isFixActive()) {
            return;
        }

        String atlasPath = this.location.getPath();
        if (atlasPath.contains("gui") || atlasPath.contains("hud")) {
            return;
        }

        int desiredBit = 1 << maxMipmapLevels;
        int minSide = Integer.MAX_VALUE;
        int minBit = desiredBit;

        for (SpriteContents sprite : sprites) {
            if (mipmapfixer$isUiSprite(sprite)) {
                continue;
            }
            int w = sprite.width();
            int h = sprite.height();
            minSide = Math.min(minSide, Math.min(w, h));
            minBit = Math.min(minBit, Math.min(Integer.lowestOneBit(w), Integer.lowestOneBit(h)));
        }

        if (minSide == Integer.MAX_VALUE) {
            return;
        }

        // Какой mipLevel ванила реально даст, если ничего не менять
        int naturalMip = Math.min(maxMipmapLevels, Mth.log2(Math.min(minSide, minBit)));

        // Если ваниль и так даёт maxMipmapLevels — ничего не трогаем вообще
        if (naturalMip >= maxMipmapLevels) {
            return;
        }

        // Растягиваем спрайты, у которых степень двойки меньше desiredBit (например 1x24, 15x15, 12x12)
        for (SpriteContents sprite : sprites) {
            if (mipmapfixer$isUiSprite(sprite)) {
                continue;
            }

            int w = sprite.width();
            int h = sprite.height();
            int bit = Math.min(Integer.lowestOneBit(w), Integer.lowestOneBit(h));

            if (bit < desiredBit) {
                int targetW = Mth.smallestEncompassingPowerOfTwo(w);
                int targetH = Mth.smallestEncompassingPowerOfTwo(h);

                // Защита от вырожденных сторон (например 1 -> 2, чтобы не оставалось 1px)
                if (targetW < 2) targetW = 2;
                if (targetH < 2) targetH = 2;

                if (targetW != w || targetH != h) {
                    ((IResizer) sprite).mipmapfixer$resizeToPowerOfTwo(targetW, targetH);
                }
            }
        }
    }

    @Unique
    private static boolean mipmapfixer$isUiSprite(SpriteContents sprite) {
        String path = sprite.name().getPath();
        return path.startsWith("gui/") || path.startsWith("hud/");
    }
}
