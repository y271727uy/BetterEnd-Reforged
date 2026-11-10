package org.betterx.bclib.registry;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.client.gui.screens.WorldSetupScreen;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterPresetEditorsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = BCLib.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class PresetsRegistryClient {
    @SubscribeEvent
    public static void onRegisterPresetEditors(RegisterPresetEditorsEvent event) {
        event.register(PresetsRegistry.BCL_WORLD, WorldSetupScreen::new);
        event.register(PresetsRegistry.BCL_WORLD_LARGE, WorldSetupScreen::new);
        event.register(PresetsRegistry.BCL_WORLD_AMPLIFIED, WorldSetupScreen::new);
    }
}
