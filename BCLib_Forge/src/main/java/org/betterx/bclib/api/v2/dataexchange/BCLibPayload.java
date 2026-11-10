package org.betterx.bclib.api.v2.dataexchange;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;

final class BCLibPayload {
    private final ResourceLocation id;
    private final byte[] data;

    private BCLibPayload(ResourceLocation id, byte[] data) {
        this.id = id;
        this.data = data;
    }

    static BCLibPayload from(ResourceLocation id, FriendlyByteBuf buf) {
        int size = buf.readableBytes();
        byte[] payload = new byte[size];
        buf.getBytes(buf.readerIndex(), payload);
        return new BCLibPayload(id, payload);
    }

    static BCLibPayload decode(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        int size = buf.readVarInt();
        if (size < 0 || size > buf.readableBytes()) {
            throw new DecoderException("Invalid BCLib payload length " + size + " for " + id);
        }
        byte[] payload = new byte[size];
        buf.readBytes(payload);
        return new BCLibPayload(id, payload);
    }

    void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(id);
        buf.writeVarInt(data.length);
        buf.writeBytes(data);
    }

    ResourceLocation id() {
        return id;
    }

    FriendlyByteBuf toBuffer() {
        return new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
    }
}
