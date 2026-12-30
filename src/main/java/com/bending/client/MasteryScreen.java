package com.bending.client;

import com.bending.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Arbol de maestria: cada nodo se desbloquea con la XP total del elemento. */
public class MasteryScreen extends Screen {
    public MasteryScreen() { super(Component.translatable("screen.bending.mastery")); }

    private int top() { return Math.max(30, height / 2 - 80); }

    @Override
    protected void init() {
        if (ClientState.element == null) return;
        for (int i = 0; i < Ability.of(ClientState.element).size(); i++) {
            int index = i;
            addRenderableWidget(Button.builder(Component.translatable("screen.bending.select"), b -> {
                Network.send(2, index);
                onClose();
            }).bounds(width / 2 + 75, top() + i * 40 + 4, 70, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        Element el = ClientState.element;
        if (el == null) return;
        List<Ability> list = Ability.of(el);
        int total = 0;
        for (int v : ClientState.xp) total += v;
        g.drawCenteredString(font, title.copy().append(" (" + total + " XP)"), width / 2, top() - 18, el.color);
        for (int i = 0; i < list.size(); i++) {
            Ability a = list.get(i);
            int x = width / 2 - 145, y = top() + i * 40;
            boolean open = total >= a.unlock;
            int xp = i < ClientState.xp.length ? ClientState.xp[i] : 0;
            if (i > 0) g.fill(x + 12, y - 8, x + 16, y, open ? el.color : 0xFF555555);
            g.fill(x, y, x + 210, y + 32, 0xA0000000);
            g.fill(x, y, x + 28, y + 32, open ? el.color : 0xFF555555);
            g.drawString(font, Component.translatable(a.key()), x + 34, y + 5, open ? 0xFFFFFFFF : 0xFF888888);
            Component info = open
                    ? Component.translatable("screen.bending.level", Ability.level(xp), xp, a.cost)
                    : Component.translatable("screen.bending.requires", a.unlock);
            g.drawString(font, info, x + 34, y + 19, 0xFFBBBBBB);
        }
        super.render(g, mx, my, partial);
    }

    @Override public boolean isPauseScreen() { return false; }
}
