package org.betterx.bclib.networking;

import org.betterx.bclib.client.gui.layout.components.Empty;
import org.betterx.bclib.client.gui.layout.components.HorizontalStack;
import org.betterx.bclib.client.gui.layout.values.Value;
import org.betterx.bclib.config.ConfigFile;
import org.betterx.bclib.util.Version;

import com.google.gson.JsonParser;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

public final class LegacyFormatVerification {
    public static void main(String[] args) throws Exception {
        verifyConfig();
        verifyPackets();
        verifyLayout();
        System.out.println("Legacy format and layout verification passed.");
    }

    private static void verifyConfig() throws Exception {
        FMLPaths.loadAbsolutePaths(Path.of("").toAbsolutePath());
        Path folder = Files.createTempDirectory(FMLPaths.CONFIGDIR.get(), "legacy-config-");
        Path path = folder.resolve("settings.json");
        try {
            Files.writeString(path, """
                    {"create_version":"1.2.3","modify_version":"1.2.4",
                     "worldgen":{"count":9,"unrecognized":"keep"}}
                    """);
            Version.ModVersionProvider provider = new Version.ModVersionProvider() {
                @Override
                public String getModID() {
                    return folder.getFileName().toString();
                }

                @Override
                public Version getModVersion() {
                    return new Version("2.0.0");
                }
            };
            ConfigFile config = new ConfigFile(provider, "settings");
            require(config.createdVersion().toString().equals("1.2.3"), "original create version");
            require(config.lastModifiedVersion().toString().equals("1.2.4"), "original modify version");
            ConfigFile.IntValue count = config.new IntValue("worldgen", "count", 0);
            require(count.get() == 9, "original nested value");
            count.set(13);
            config.save();

            var saved = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            var worldgen = saved.getAsJsonObject("worldgen");
            require(saved.get("create_version").getAsString().equals("1.2.3"), "preserved create version");
            require(saved.get("modify_version").getAsString().equals("2.0.0"), "updated modify version");
            require(worldgen.get("count").getAsInt() == 13, "updated nested value");
            require(worldgen.get("unrecognized").getAsString().equals("keep"), "preserved unknown key");
        } finally {
            Files.deleteIfExists(path);
            Files.delete(folder);
        }
    }

    private static void verifyPackets() {
        // ResourceLocation "wunderlib:test" and the two-byte legacy payload.
        byte[] body = HexFormat.of().parseHex("0e77756e6465726c69623a746573740200ff");
        FriendlyByteBuf input = new FriendlyByteBuf(Unpooled.wrappedBuffer(body));
        FriendlyByteBuf output = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var serverbound = PacketChannel.ServerBoundMessage.decode(input);
            PacketChannel.ServerBoundMessage.encode(serverbound, output);
            require(ByteBufUtil.equals(input.readerIndex(0), output), "serverbound packet body");
            output.clear();
            var clientbound = PacketChannel.ClientBoundMessage.decode(input);
            PacketChannel.ClientBoundMessage.encode(clientbound, output);
            require(ByteBufUtil.equals(input.readerIndex(0), output), "clientbound packet body");
        } finally {
            input.release();
            output.release();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void verifyLayout() {
        Empty fixed = new Empty(Value.fixed(20), Value.fixed(10));
        Empty filler = new Empty(Value.fill(), Value.fixed(10));
        HorizontalStack row = new HorizontalStack(Value.fill(), Value.fixed(10)).add(fixed).add(filler);
        require(row.updateContainerWidth(100) == 100 && fixed.getWidth() == 20 && filler.getWidth() == 80,
                "relocated layout resolves fixed and fill widths");
    }
}
