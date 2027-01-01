package com.rosegold.ui.screen;

import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;

public final class HexColorScreen extends Screen {
    private final Screen parent;
    private final Consumer<String> onApply;
    private final AnimationEngine anim = new AnimationEngine();
    private int r = 255, gCol = 255, b = 255;
    private int draggingChannel = -1;

    public HexColorScreen(Screen parent, String title, String hex, Consumer<String> onApply) {
        super(Component.literal(title));
        this.parent = parent;
        this.onApply = onApply;
        try {
            int rgb = Integer.parseInt(hex.replace("#", ""), 16);
            this.r = (rgb >> 16) & 0xFF;
            this.gCol = (rgb >> 8) & 0xFF;
            this.b = rgb & 0xFF;
        } catch (Exception ignored) {}
    }

    private String toHex() { return String.format("#%02X%02X%02X", r, gCol, b); }

    @Override
    protected void init() {
        int cx = width / 2;
        addRenderableWidget(new RoseButton(anim, "ok", cx - 95, height / 2 + 54, 90, 20,
            Component.translatable("rosegold.sim.apply"), true, btn -> { onApply.accept(toHex()); onClose(); }));
        addRenderableWidget(new RoseButton(anim, "cancel", cx + 5, height / 2 + 54, 90, 20,
            Component.translatable("rosegold.config.back"), false, btn -> onClose()));
    }

    private void updateDrag(double mx) {
        int x = width / 2 - 95;
        int val = (int) Math.round(Math.max(0, Math.min(1, (mx - x) / 190.0)) * 255);
        if (draggingChannel == 0) r = val;
        else if (draggingChannel == 1) gCol = val;
        else if (draggingChannel == 2) b = val;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        int x = width / 2 - 95;
        int startY = height / 2 - 22;
        if (btn == 0 && mx >= x && mx <= x + 190) {
            for (int c = 0; c < 3; c++) {
                if (my >= startY + c * 24 && my <= startY + c * 24 + 16) {
                    draggingChannel = c;
                    updateDrag(mx);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (draggingChannel >= 0) { updateDrag(mx); return true; }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) { draggingChannel = -1; return super.mouseReleased(mx, my, btn); }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame();
        RoseGoldTheme.drawBackdrop(g, width, height, 0, 0);
        int cx = width / 2, cy = height / 2;
        RoseGoldTheme.drawCard(g, cx - 110, cy - 75, 220, 158, 0f, false);
        g.drawCenteredString(font, title.getString() + " (" + toHex() + ")", cx, cy - 64, RoseGoldTheme.ACCENT_GOLD);

        int preview = 0xFF000000 | (r << 16) | (gCol << 8) | b;
        g.fill(cx - 95, cy - 48, cx + 95, cy - 30, preview);

        int[] vals = {r, gCol, b};
        int[] cols = {0xFFE06C75, 0xFF98C379, 0xFF61AFEF};
        for (int c = 0; c < 3; c++) {
            int y = cy - 22 + c * 24;
            RoseGoldTheme.drawCard(g, cx - 95, y, 190, 16, 0f, false);
            int fillW = (int) (186 * (vals[c] / 255.0));
            g.fill(cx - 93, y + 2, cx - 93 + fillW, y + 14, cols[c]);
            g.drawCenteredString(font, String.valueOf(vals[c]), cx, y + 4, RoseGoldTheme.TEXT_PRIMARY);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void removed() { anim.clear(); super.removed(); }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}