package org.daylight.mipmapfixer.neoforge;

import net.neoforged.fml.common.Mod;

import org.daylight.mipmapfixer.ExampleMod;

@Mod(ExampleMod.MOD_ID)
public final class ExampleModNeoForge {
    public ExampleModNeoForge() {
        // Run our common setup.
        ExampleMod.init();
    }
}
