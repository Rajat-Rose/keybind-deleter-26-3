package com.example.keybinddeleter;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ChoosingStatePayload(boolean choosing) implements CustomPacketPayload {

    public static final Type<ChoosingStatePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(KeybindDeleterMod.MOD_ID, "choosing_state"));

    public static final StreamCodec<FriendlyByteBuf, ChoosingStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL,
                    ChoosingStatePayload::choosing,
                    ChoosingStatePayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
