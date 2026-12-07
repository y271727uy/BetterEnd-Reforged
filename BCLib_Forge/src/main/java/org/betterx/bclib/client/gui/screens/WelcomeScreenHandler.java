package org.betterx.bclib.client.gui.screens;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.config.Configs;

import net.minecraft.client.gui.screens.TitleScreen;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BCLib.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class WelcomeScreenHandler {
    private static boolean handledStartupScreen;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!handledStartupScreen && event.getNewScreen() instanceof TitleScreen title) {
            handledStartupScreen = true;
            if (!Configs.CLIENT_CONFIG.didShowWelcomeScreen()) {
                event.setNewScreen(new WelcomeScreen(title));
            }
        }
    }
}
