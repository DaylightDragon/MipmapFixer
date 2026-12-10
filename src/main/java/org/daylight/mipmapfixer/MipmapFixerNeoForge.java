package org.daylight.mipmapfixer;

//? if neoforge {
/*import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

import static org.daylight.mipmapfixer.MipmapFixerCommon.*;

@Mod(MipmapFixerCommon.MOD_ID)
public class MipmapFixerNeoForge {
    public MipmapFixerNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> new MipmapConfigScreen(parent)
        );
    }
}
*///?}