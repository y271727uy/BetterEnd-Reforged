package org.betterx.bclib.client.gui.screens;

import org.betterx.bclib.client.gui.layout.components.Checkbox;
import org.betterx.bclib.client.gui.layout.components.HorizontalStack;
import org.betterx.bclib.client.gui.layout.components.LayoutComponent;
import org.betterx.bclib.client.gui.layout.components.VerticalStack;

import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class SyncFilesScreen extends BCLibLayoutScreen {
    private final Component description;
    private final SyncFilesScreen.Listener listener;
    private final boolean hasConfigFiles;
    private final boolean hasFiles;
    private final boolean shouldDelete;

    public SyncFilesScreen(
            int configFiles,
            int singleFiles,
            int folderFiles,
            int deleteFiles,
            Listener listener
    ) {
        super(Component.translatable("title.bclib.syncfiles"));

        this.description = Component.translatable("message.bclib.syncfiles");
        this.listener = listener;

        this.hasConfigFiles = configFiles > 0;
        this.hasFiles = singleFiles + folderFiles > 0;
        this.shouldDelete = deleteFiles > 0;
    }


    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected LayoutComponent<?, ?> initContent() {
        VerticalStack grid = new VerticalStack(fill(), fill());
        final int BUTTON_HEIGHT = 20;

        grid.addMultilineText(fill(), fit(), this.description).centerHorizontal();

        grid.addSpacer(10);

        HorizontalStack row;

        final Checkbox configs;
        row = grid.addRow();
        configs = row.addCheckbox(
                fit(), fit(),
                Component.translatable("message.bclib.syncfiles.configs"),
                hasConfigFiles
        );
        configs.setEnabled(hasConfigFiles);

        grid.addSpacer(4);

        row = grid.addRow();

        final Checkbox folder;
        folder = row.addCheckbox(
                fit(), fit(),
                Component.translatable("message.bclib.syncfiles.folders"),
                hasFiles
        );
        folder.setEnabled(hasFiles);
        row.addSpacer(4);

        Checkbox delete;
        delete = row.addCheckbox(
                fit(), fit(),
                Component.translatable("message.bclib.syncfiles.delete"),
                shouldDelete
        );
        delete.setEnabled(shouldDelete);


        grid.addSpacer(30);
        row = grid.addRow().centerHorizontal();
        row.addButton(fit(), fit(), CommonComponents.GUI_NO).onPress((button) -> {
            listener.proceed(false, false, false);
        });
        row.addSpacer(4);
        row.addButton(fit(), fit(), CommonComponents.GUI_YES).onPress((button) -> {
            listener.proceed(
                    configs.isChecked(),
                    folder.isChecked(),
                    delete.isChecked()
            );
        });

        return grid;
    }

    @OnlyIn(Dist.CLIENT)
    public interface Listener {
        void proceed(boolean downloadConfigs, boolean downloadFiles, boolean removeFiles);
    }
}
