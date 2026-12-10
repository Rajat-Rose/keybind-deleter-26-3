package com.example.keybinddeleter;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class KeybindChoiceScreen extends Screen {

    private final KeyMapping optionA;
    private final KeyMapping optionB;

    public KeybindChoiceScreen(KeyMapping optionA, KeyMapping optionB) {
        super(Component.literal("Choose a keybind to lose"));
        this.optionA = optionA;
        this.optionB = optionB;
    }

    @Override
    protected void init() {
        int buttonWidth = 220;
        int buttonHeight = 24;
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        this.addRenderableWidget(
                Button.builder(formatOptionLabel(optionA), btn ->
                                KeybindDeleterClient.confirmKeybindDeletion(Minecraft.getInstance(), optionA))
                        .bounds(centerX - buttonWidth / 2, centerY - 28, buttonWidth, buttonHeight)
                        .build()
        );

        this.addRenderableWidget(
                Button.builder(formatOptionLabel(optionB), btn ->
                                KeybindDeleterClient.confirmKeybindDeletion(Minecraft.getInstance(), optionB))
                        .bounds(centerX - buttonWidth / 2, centerY + 6, buttonWidth, buttonHeight)
                        .build()
        );
    }

    private Component formatOptionLabel(KeyMapping mapping) {
        return Component.translatable(mapping.getName())
                .append(Component.literal(" §7("))
                .append(mapping.getTranslatedKeyMessage())
                .append(Component.literal(")"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);

        Component header = Component.literal("§c§lCHOOSE A KEYBIND TO LOSE");
        Component subHeader = Component.literal("§7Game speed slowed to 10 TPS while deciding");

        graphics.drawCenteredString(this.font, header, this.width / 2, this.height / 2 - 58, 0xFFFFFF);
        graphics.drawCenteredString(this.font, subHeader, this.width / 2, this.height / 2 - 45, 0xAAAAAA);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
