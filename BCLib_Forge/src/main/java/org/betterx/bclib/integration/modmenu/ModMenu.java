package org.betterx.bclib.integration.modmenu;

import net.minecraft.client.gui.screens.Screen;

import java.util.function.Function;

public class ModMenu {
    /**
     * @deprecated Register a configuration screen through the Forge mod loading context.
     */
    @Deprecated
    public static void addModMenuScreen(String modID, Function<Screen, Screen> scr) {
    }
}
