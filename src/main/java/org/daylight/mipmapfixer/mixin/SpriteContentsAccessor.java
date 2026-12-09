package org.daylight.mipmapfixer.mixin;

import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SpriteContents.class)
public interface SpriteContentsAccessor {
    //? if <=1.21.8 {
    /*@Accessor("animatedTexture")
    SpriteContents.AnimatedTexture mipmapfixer$animatedTexture();
    *///? }
}
