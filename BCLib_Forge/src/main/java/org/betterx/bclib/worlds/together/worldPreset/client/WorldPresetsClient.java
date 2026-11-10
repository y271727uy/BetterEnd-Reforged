package org.betterx.bclib.worlds.together.worldPreset.client;

import org.betterx.bclib.worlds.together.worldPreset.TogetherWorldPreset;

import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.PresetEditorManager;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@OnlyIn(Dist.CLIENT)
public class WorldPresetsClient {
    private static final Map<Optional<ResourceKey<WorldPreset>>, PresetEditor> EDITORS = new HashMap<>();

    public static void registerCustomizeUI(ResourceKey<WorldPreset> key, PresetEditor setupScreen) {
        if (setupScreen != null) {
            EDITORS.put(Optional.of(key), setupScreen);
        }
    }

    public static PresetEditor getSetupScreenForPreset(Holder<WorldPreset> holder) {
        if (holder != null) {
            PresetEditor editor = holder.unwrapKey().map(WorldPresetsClient::getEditor).orElse(null);

            if (editor == null
                    && holder.isBound()
                    && holder.value() instanceof TogetherWorldPreset preset
                    && preset.parentKey != null
            ) {
                editor = getEditor(preset.parentKey);
            }

            return editor;
        }
        return null;
    }

    private static PresetEditor getEditor(ResourceKey<WorldPreset> key) {
        PresetEditor editor = PresetEditorManager.get(key);
        return editor != null ? editor : EDITORS.get(Optional.of(key));
    }

    public static void setupClientside() {
    }
}
