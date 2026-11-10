package org.betterx.bclib.networking;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.client.gui.screens.UpdatesScreen;
import org.betterx.bclib.client.gui.screens.WelcomeScreen;
import org.betterx.bclib.config.Configs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = BCLib.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class VersionCheckerClient extends VersionChecker {
    private static boolean handledStartupScreen;

    public static void presentUpdateScreen(Screen parent) {
        Screen screen = getStartupScreen(parent);
        if (screen != parent) {
            Minecraft.getInstance().setScreen(screen);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!handledStartupScreen && event.getNewScreen() instanceof TitleScreen title) {
            handledStartupScreen = true;
            event.setNewScreen(getStartupScreen(title));
        }
    }

    private static Screen getStartupScreen(Screen parent) {
        if (!Configs.CLIENT_CONFIG.didShowWelcomeScreen()) {
            return new WelcomeScreen(parent);
        }
        if (Configs.CLIENT_CONFIG.showUpdateInfo() && !VersionChecker.isEmpty()) {
            return new UpdatesScreen(parent);
        }
        return parent;
    }
}
