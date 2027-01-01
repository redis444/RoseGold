package com.rosegold.ui.screen;

import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.render.ParallaxCanvas;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.Consumer;

public final class ListEditorScreen extends Screen {
    private final Screen parent;
    private final List<String> items;
    private final Consumer<List<String>> onApply;
    private final AnimationEngine anim = new AnimationEngine();
    private final ParallaxCanvas parallax = new ParallaxCanvas(anim);
    private EditBox inputBox;
    private int selectedIdx = -1;
    private float targetScroll = 0f;

    public ListEditorScreen(Screen parent, String title, List<String> initial, Consumer<List<String>> onApply) {
        super(Component.literal(title));
        this.parent = parent;
        this.items = new ArrayList<>(initial);
        this.onApply = onApply;
    }

    @Override
    protected void init() {
        int w = Math.min(460, width - 40);
        int x = (width - w) / 2;
        inputBox = new EditBox(font, x + 6, 44, w - 88, 12, Component.literal("Item"));
        inputBox.setBordered(false);
        inputBox.setTextColor(RoseGoldTheme.TEXT_PRIMARY);
        inputBox.setMaxLength(512);
        addRenderableWidget(inputBox);

        addRenderableWidget(new RoseButton(anim, "add", x + w - 70, 38, 70, 20,
            Component.translatable("rosegold.list.add"), true, b -> {
                String txt = inputBox.getValue().trim();
                if (!txt.isEmpty()) {
                    if (selectedIdx >= 0 && selectedIdx < items.size()) items.set(selectedIdx, txt);
                    else items.add(txt);
                    inputBox.setValue("");
                    selectedIdx = -1;
                }
            }));

        addRenderableWidget(new RoseButton(anim, "done", x, height - 30, 96, 20,
            Component.translatable("rosegold.sim.apply"), true, b -> { onApply.accept(new ArrayList<>(items)); onClose(); }));
        addRenderableWidget(new RoseButton(anim, "cancel", x + w - 80, height - 30, 80, 20,
            Component.translatable("rosegold.config.back"), false, b -> onClose()));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double delta) {
        int max = Math.max(0, items.size() * 26 - (height - 106));
        targetScroll = Math.max(0f, Math.min(max, targetScroll - (float) delta * 24f));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        int w = Math.min(460, width - 40);
        int x = (width - w) / 2;
        if (btn == 0 && my >= 66 && my <= height - 38 && mx >= x && mx <= x + w) {
            int idx = (int) ((my - 66 + anim.get("list_scroll", 0f)) / 26);
            if (idx >= 0 && idx < items.size()) {
                if (mx >= x + w - 24) {
                    items.remove(idx);
                    if (selectedIdx == idx) { selectedIdx = -1; inputBox.setValue(""); }
                    return true;
                }
                selectedIdx = idx;
                inputBox.setValue(items.get(idx));
                return true;
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame();
        parallax.updateCursor(mouseX, mouseY, width, height);
        RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(6f), parallax.offsetY(6f));
        int w = Math.min(460, width - 40);
        int x = (width - w) / 2;
        RoseGoldTheme.drawCard(g, x, 38, w - 76, 20, inputBox.isFocused() ? 1f : 0f, inputBox.isFocused());
        g.drawString(font, title.getString() + " (" + items.size() + ")", x, 18, RoseGoldTheme.ACCENT_GOLD);

        float scroll = anim.smooth("list_scroll", targetScroll, 14f);
        g.enableScissor(x - 2, 66, x + w + 2, height - 38);
        for (int i = 0; i < items.size(); i++) {
            int y = (int) (66 + i * 26 - scroll);
            if (y + 22 < 66 || y > height - 38) continue;
            RoseGoldTheme.drawCard(g, x, y, w, 22, i == selectedIdx ? 1f : 0f, i == selectedIdx);
            RoseGoldTheme.drawFittedString(g, font, items.get(i), x + 8, y + 7, w - 34, RoseGoldTheme.TEXT_PRIMARY);
            g.drawCenteredString(font, "x", x + w - 12, y + 7, RoseGoldTheme.ACCENT_ROSE);
        }
        g.disableScissor();
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void removed() { anim.clear(); super.removed(); }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}