package com.bending.client;

import com.bending.Element;
import com.bending.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ElementScreen extends Screen {
    public ElementScreen() { super(Component.translatable("screen.bending.choose")); }

    @Override
    protected void init() {
        int y = height / 2 - 45;
        for (Element e : Element.values()) {
            addRenderableWidget(Button.builder(Component.translatable("element.bending." + e.id()), b -> {
                Network.send(3, e.ordinal());
                onClose();
            }).bounds(width / 2 - 80, y, 160, 20).build());
            y += 24;
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 2 - 65, 0xFFFFFF);
        super.render(g, mx, my, partial);
    }

    @Override public boolean isPauseScreen() { return false; }
}
