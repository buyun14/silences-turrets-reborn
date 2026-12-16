package com.silenceturrets.client.ui;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/**
 * Sleek vector-drawn tactical button replacing vanilla stone widgets in TurretScreen
 * and WorkstationTerminalScreen.
 */
public class TacticalButton extends AbstractButton {
    private final Runnable onClick;
    private final IntSupplier accentSupplier;
    private final BooleanSupplier dangerSupplier;

    public TacticalButton(int x, int y, int w, int h, Component message,
                          IntSupplier accentSupplier, BooleanSupplier dangerSupplier, Runnable onClick) {
        super(x, y, w, h, message);
        this.onClick = onClick;
        this.accentSupplier = accentSupplier;
        this.dangerSupplier = dangerSupplier;
    }

    public TacticalButton(int x, int y, int w, int h, Component message, int accent, Runnable onClick) {
        this(x, y, w, h, message, () -> accent, () -> false, onClick);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        if (this.active) {
            this.onClick.run();
        }
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        TurretUiPrimitives.drawTacticalButton(
                graphics,
                Minecraft.getInstance().font,
                this.getX(),
                this.getY(),
                this.getWidth(),
                this.getHeight(),
                this.getMessage(),
                this.accentSupplier.getAsInt(),
                this.isHovered(),
                this.active,
                this.dangerSupplier.getAsBoolean()
        );
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
