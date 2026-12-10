package com.example.keybinddeleter;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class KeybindDeleterMod implements ModInitializer {

    public static final String MOD_ID = "keybinddeleter";
    private static final float SLOW_TICK_RATE = 10.0f;
    private static final float NORMAL_TICK_RATE = 20.0f;

    private static final Set<UUID> CHOOSING_PLAYERS = new HashSet<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(ChoosingStatePayload.TYPE, ChoosingStatePayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ChoosingStatePayload.TYPE, (payload, context) -> {
            MinecraftServer server = context.server();
            UUID playerId = context.player().getUUID();

            server.execute(() -> {
                if (payload.choosing()) {
                    CHOOSING_PLAYERS.add(playerId);
                } else {
                    CHOOSING_PLAYERS.remove(playerId);
                }
                updateServerTickRate(server);
            });
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            CHOOSING_PLAYERS.remove(handler.getPlayer().getUUID());
            updateServerTickRate(server);
        });
    }

    private static void updateServerTickRate(MinecraftServer server) {
        if (server == null) return;
        float targetRate = CHOOSING_PLAYERS.isEmpty() ? NORMAL_TICK_RATE : SLOW_TICK_RATE;
        server.tickRateManager().setTickRate(targetRate);
    }
}
