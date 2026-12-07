package org.betterx.bclib.api.v2.dataexchange.handler.autosync;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.api.v2.dataexchange.DataHandler;
import org.betterx.bclib.api.v2.dataexchange.DataHandlerDescriptor;
import org.betterx.bclib.api.v2.dataexchange.PacketSender;
import org.betterx.bclib.client.gui.screens.ConfirmRestartScreen;
import org.betterx.bclib.config.Configs;
import org.betterx.bclib.util.Pair;
import org.betterx.bclib.util.Triple;
import org.betterx.bclib.worlds.together.util.PathUtil;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class SendFiles extends DataHandler.FromServer {
    public static final DataHandlerDescriptor DESCRIPTOR = new DataHandlerDescriptor(
            new ResourceLocation(
                    BCLib.MOD_ID,
                    "send_files"
            ),
            SendFiles::new,
            false,
            false
    );

    protected List<AutoFileSyncEntry> files;
    private String token;

    public SendFiles() {
        this(null, "");
    }

    public SendFiles(List<AutoFileSyncEntry> files, String token) {
        super(DESCRIPTOR.IDENTIFIER);
        this.files = files;
        this.token = token;
    }

    @Override
    protected boolean prepareDataOnServer() {
        if (!Configs.SERVER_CONFIG.isAllowingAutoSync()) {
            BCLib.LOGGER.info("Auto-Sync was disabled on the server.");
            return false;
        }

        return true;
    }

    @Override
    protected void serializeDataOnServer(FriendlyByteBuf buf) {
        List<AutoFileSyncEntry> existingFiles = files.stream()
                                                     .filter(e -> e != null && e.fileName != null && e.fileName.exists())
                                                     .collect(Collectors.toList());
		/*
		//this will try to send a file that was not registered or requested by the client
		existingFiles.add(new AutoFileSyncEntry("none", new File("D:\\MinecraftPlugins\\BetterNether\\run\\server.properties"),true,(a, b, content) -> {
			System.out.println("Got Content:" + content.length);
			return true;
		}));*/
		
		/*//this will try to send a folder-file that was not registered or requested by the client
		existingFiles.add(new AutoFileSyncEntry.ForDirectFileRequest(DataExchange.SYNC_FOLDER.folderID, new File("test.json"), DataExchange.SYNC_FOLDER.mapAbsolute("test.json").toFile()));*/
		
		/*//this will try to send a folder-file that was not registered or requested by the client and is outside the base-folder
		existingFiles.add(new AutoFileSyncEntry.ForDirectFileRequest(DataExchange.SYNC_FOLDER.folderID, new File("../breakout.json"), DataExchange.SYNC_FOLDER.mapAbsolute("../breakout.json").toFile()));*/


        writeString(buf, token);
        buf.writeInt(existingFiles.size());

        if (Configs.MAIN_CONFIG.verboseLogging())
            BCLib.LOGGER.info("Sending " + existingFiles.size() + " Files to Client:");
        for (AutoFileSyncEntry entry : existingFiles) {
            int length = entry.serializeContent(buf);
            if (Configs.MAIN_CONFIG.verboseLogging())
                BCLib.LOGGER.info("	- " + entry + " (" + PathUtil.humanReadableFileSize(length) + ")");
        }
    }

    private List<Pair<AutoFileSyncEntry, byte[]>> receivedFiles;

    @OnlyIn(Dist.CLIENT)
    @Override
    protected void deserializeIncomingDataOnClient(FriendlyByteBuf buf, PacketSender responseSender) {
        if (Configs.CLIENT_CONFIG.isAcceptingConfigs() || Configs.CLIENT_CONFIG.isAcceptingFiles()) {
            token = readString(buf);
            if (!token.equals(RequestFiles.currentToken)) {
                RequestFiles.newToken();
                BCLib.LOGGER.error("Unrequested File Transfer!");
                receivedFiles = new ArrayList<>(0);
                return;
            }
            RequestFiles.newToken();

            int size = buf.readInt();
            receivedFiles = new ArrayList<>(size);
            if (Configs.MAIN_CONFIG.verboseLogging())
                BCLib.LOGGER.info("Server sent " + size + " Files:");
            for (int i = 0; i < size; i++) {
                Triple<AutoFileSyncEntry, byte[], AutoSyncID> p = AutoFileSyncEntry.deserializeContent(buf);
                if (p.first != null) {
                    final String type;
                    if (p.first.isConfigFile() && Configs.CLIENT_CONFIG.isAcceptingConfigs()) {
                        receivedFiles.add(p);
                        type = "Accepted Config ";
                    } else if (Configs.CLIENT_CONFIG.isAcceptingFiles()) {
                        receivedFiles.add(p);
                        type = "Accepted File ";
                    } else {
                        type = "Ignoring ";
                    }
                    if (Configs.MAIN_CONFIG.verboseLogging())
                        BCLib.LOGGER.info("	- " + type + p.first + " (" + PathUtil.humanReadableFileSize(p.second.length) + ")");
                } else {
                    if (Configs.MAIN_CONFIG.verboseLogging())
                        BCLib.LOGGER.error("   - Failed to receive File " + p.third + ", possibly sent from a Mod that is not installed on the client.");
                }
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    protected void runOnClientGameThread(Minecraft client) {
        if (Configs.CLIENT_CONFIG.isAcceptingConfigs() || Configs.CLIENT_CONFIG.isAcceptingFiles()) {
            BCLib.LOGGER.info("Writing Files:");

            for (Pair<AutoFileSyncEntry, byte[]> entry : receivedFiles) {
                final AutoFileSyncEntry e = entry.first;
                final byte[] data = entry.second;

                writeSyncedFile(e, data, e.fileName);
            }

            showConfirmRestart(client);
        }
    }


    @OnlyIn(Dist.CLIENT)
    static void writeSyncedFile(AutoSyncID e, byte[] data, File fileName) {
        if (fileName != null && !PathUtil.isChildOf(PathUtil.GAME_FOLDER, fileName.toPath())) {
            BCLib.LOGGER.error(fileName + " is not within game folder " + PathUtil.GAME_FOLDER);
            return;
        }

        if (fileName == null) {
            return;
        }
        final Path path = fileName.toPath();

        BCLib.LOGGER.info("	- Writing " + path + " (" + PathUtil.humanReadableFileSize(data.length) + ")");
        try {
            final File parentFile = path.getParent()
                                        .toFile();
            if (!parentFile.exists()) {
                parentFile.mkdirs();
            }
            Files.write(path, data);
            AutoSync.didReceiveFile(e, fileName);
        } catch (IOException ioException) {
            BCLib.LOGGER.error("	--> Writing " + fileName + " failed: " + ioException);
        }
    }

    @OnlyIn(Dist.CLIENT)
    protected void showConfirmRestart(Minecraft client) {
        client.setScreen(new ConfirmRestartScreen(() -> {
            Minecraft.getInstance()
                     .setScreen(null);
            client.stop();
        }));

    }
}
