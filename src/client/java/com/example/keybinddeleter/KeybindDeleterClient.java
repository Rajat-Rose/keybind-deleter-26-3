package com.example.keybinddeleter;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class KeybindDeleterClient implements ClientModInitializer {

    public static final int INTERVAL_TICKS = 30 * 20;
    private static final Set<String> DELETED_KEYS = new HashSet<>();

    private static int ticksRemaining = INTERVAL_TICKS;
    private static boolean choiceActive = false;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(KeybindDeleterClient::onClientTick);
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath(KeybindDeleterMod.MOD_ID, "countdown_bar"),
                KeybindDeleterClient::renderCountdownHud
        );

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ticksRemaining = INTERVAL_TICKS;
            choiceActive = false;
            sendChoosingState(false);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            choiceActive = false;
            ticksRemaining = INTERVAL_TICKS;
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("resetkeybinds")
                        .executes(ctx -> {
                            resetAllDeletedKeybinds(Minecraft.getInstance());
                            ctx.getSource().sendFeedback(Component.literal("§aAll deleted keybinds have been restored to defaults!"));
                            return Command.SINGLE_SUCCESS;
                        })
                )
        );
    }

    private static void onClientTick(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }

        enforceDeletedKeybinds(client);

        if (choiceActive) {
            if (!(client.gui.screen() instanceof KeybindChoiceScreen)) {
                openChoiceScreen(client);
            }
            return;
        }

        if (client.isPaused()) {
            return;
        }

        ticksRemaining--;
        if (ticksRemaining <= 0) {
            openChoiceScreen(client);
        }
    }

    private static void openChoiceScreen(Minecraft client) {
        List<KeyMapping> available = getAvailableKeyMappings(client);
        if (available.size() < 2) {
            ticksRemaining = INTERVAL_TICKS;
            return;
        }

        RandomSource random = client.player != null ? client.player.getRandom() : RandomSource.create();
        int firstIdx = random.nextInt(available.size());
        int secondIdx = random.nextInt(available.size() - 1);
        if (secondIdx >= firstIdx) {
            secondIdx++;
        }

        KeyMapping optionA = available.get(firstIdx);
        KeyMapping optionB = available.get(secondIdx);

        choiceActive = true;
        sendChoosingState(true);
        client.gui.setScreen(new KeybindChoiceScreen(optionA, optionB));
    }

    public static void confirmKeybindDeletion(Minecraft client, KeyMapping chosen) {
        DELETED_KEYS.add(chosen.getName());
        chosen.setKey(InputConstants.UNKNOWN);
        KeyMapping.resetMapping();
        client.options.save();

        if (client.player != null) {
            client.player.displayClientMessage(
                    Component.literal("§cDeleted Keybind: §f")
                            .append(Component.translatable(chosen.getName())),
                    false
            );
        }

        choiceActive = false;
        ticksRemaining = INTERVAL_TICKS;
        sendChoosingState(false);
        client.gui.setScreen(null);
    }

    private static void enforceDeletedKeybinds(Minecraft client) {
        if (DELETED_KEYS.isEmpty()) return;
        boolean changed = false;
        for (KeyMapping mapping : client.options.keyMappings) {
            if (DELETED_KEYS.contains(mapping.getName()) && !mapping.isUnbound()) {
                mapping.setKey(InputConstants.UNKNOWN);
                changed = true;
            }
        }
        if (changed) {
            KeyMapping.resetMapping();
        }
    }

    public static void resetAllDeletedKeybinds(Minecraft client) {
        DELETED_KEYS.clear();
        for (KeyMapping mapping : client.options.keyMappings) {
            mapping.setKey(mapping.getDefaultKey());
        }
        KeyMapping.resetMapping();
        client.options.save();
        ticksRemaining = INTERVAL_TICKS;
        choiceActive = false;
        sendChoosingState(false);
    }

    private static List<KeyMapping> getAvailableKeyMappings(Minecraft client) {
        List<KeyMapping> pool = new ArrayList<>();
        for (KeyMapping mapping : client.options.keyMappings) {
            if (!DELETED_KEYS.contains(mapping.getName())) {
                pool.add(mapping);
            }
        }
        return pool;
    }

    private static void sendChoosingState(boolean choosing) {
        if (ClientPlayNetworking.canSend(ChoosingStatePayload.TYPE)) {
            ClientPlayNetworking.send(new ChoosingStatePayload(choosing));
        }
    }

    private static void renderCountdownHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) {
            return;
        }

        int screenWidth = graphics.guiWidth();
        int barWidth = 182;
        int barHeight = 5;
        int x = (screenWidth - barWidth) / 2;
        int y = 12;

        float progress = Math.max(0.0f, Math.min(1.0f, (float) ticksRemaining / INTERVAL_TICKS));
        int filled = (int) (barWidth * progress);

        graphics.fill(x, y, x + barWidth, y + barHeight, 0xAA222222);
        graphics.fill(x, y, x + filled, y + barHeight, 0xFFBB33FF);

        int secondsLeft = (int) Math.ceil(ticksRemaining / 20.0);
        Component label = choiceActive
                ? Component.literal("§dChoose a keybind to lose!")
                : Component.literal("§fNext Choice: §d" + secondsLeft + "s §7(Lost: " + DELETED_KEYS.size() + ")");

        graphics.centeredText(client.font, label, screenWidth / 2, y - 10, 0xFFFFFFFF);
    }
}
