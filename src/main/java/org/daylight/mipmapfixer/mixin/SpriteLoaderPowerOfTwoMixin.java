package org.daylight.mipmapfixer.mixin;

import org.daylight.mipmapfixer.mixininterfaces.IResizer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.Executor;

@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderPowerOfTwoMixin {
    @Shadow
    @Final
    private Identifier location;

    @Inject(method = "stitch", at = @At("HEAD"))
    private void mipmapfixer$upscaleOnlyMipLimiters(
            List<SpriteContents> sprites,
            int maxMipmapLevels,
            Executor executor,
            CallbackInfoReturnable<?> cir
    ) {
        if (maxMipmapLevels <= 0) {
            return;
        }

        String atlasPath = this.location.getPath();
        if (atlasPath.contains("gui") || atlasPath.contains("hud")) {
            return;
        }

        int targetMinSize = 1 << maxMipmapLevels;

        // 1. Находим минимальный размер и lowestOneBit среди спрайтов, которые уже укладываются в targetMinSize
        int minTexel = Integer.MAX_VALUE;
        int lowestBit = targetMinSize;

        for (SpriteContents sprite : sprites) {
            int w = sprite.width();
            int h = sprite.height();
            int bit = Math.min(Integer.lowestOneBit(w), Integer.lowestOneBit(h));
            int side = Math.min(w, h);

            if (bit >= targetMinSize && side >= targetMinSize) {
                minTexel = Math.min(minTexel, side);
                lowestBit = Math.min(lowestBit, bit);
            }
        }

        // Если даже «хороших» спрайтов нет или их минимум ниже targetMinSize — тянуть всё до targetMinSize бессмысленно
        int baselineMip = (minTexel == Integer.MAX_VALUE)
                ? 0
                : Math.min(maxMipmapLevels, Mth.log2(Math.min(minTexel, lowestBit)));

        if (baselineMip <= 0) {
            return;
        }

        int requiredBit = 1 << baselineMip;

        // 2. Растягиваем только тех, кто тянет mipLevel ниже baselineMip
        for (SpriteContents sprite : sprites) {
            String path = sprite.name().getPath();
            if (path.startsWith("gui/") || path.startsWith("hud/")) {
                continue;
            }

            int w = sprite.width();
            int h = sprite.height();
            int bit = Math.min(Integer.lowestOneBit(w), Integer.lowestOneBit(h));

            if (bit < requiredBit) {
                int targetW = Math.max(Mth.smallestEncompassingPowerOfTwo(w), requiredBit);
                int targetH = Math.max(Mth.smallestEncompassingPowerOfTwo(h), requiredBit);
                if (targetW != w || targetH != h) {
                    ((IResizer) sprite).mipmapfixer$resizeToPowerOfTwo(targetW, targetH);
                }
            }
        }
    }
}
