package org.betterx.bclib.worlds.together.mixin.common;

import org.betterx.bclib.registry.PresetsRegistry;
import org.betterx.bclib.worlds.together.WorldsTogether;

import net.minecraft.server.dedicated.DedicatedServerProperties;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Properties;

@Mixin(DedicatedServerProperties.class)
public class DedicatedServerPropertiesMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/dedicated/Settings;<init>(Ljava/util/Properties;)V"))
    private static Properties wt_defaultPreset(Properties property) {
        if (WorldsTogether.FORCE_SERVER_TO_BETTERX_PRESET) {
            property.putIfAbsent("level-type", PresetsRegistry.BCL_WORLD.location().toString());
        }
        return property;
    }
}
