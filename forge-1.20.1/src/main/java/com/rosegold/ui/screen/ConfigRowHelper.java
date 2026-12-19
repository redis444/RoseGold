package com.rosegold.ui.screen;

import com.rosegold.config.ConfigEntryData;
import com.rosegold.config.ConfigSession;
import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.theme.RoseGoldTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import java.util.List;

public final class ConfigRowHelper {
    private ConfigRowHelper() {}

    public static void renderControl(GuiGraphics g, Font font, AnimationEngine anim, ConfigSession session, ConfigEntryData e, int ctrlX, int y, int ctrlW) {
        Object cur = session.get(e.path());
        RoseGoldTheme.drawCard(g, ctrlX, y + 4, ctrlW, 20, 0f, false);
        if (cur instanceof Boolean b) {
            float tog = anim.smooth("tog_" + e.key(), b ? 1f : 0f, 14f);
            int pillX = ctrlX + 4 + (int) (tog * (ctrlW - 28));
            g.fill(pillX, y + 6, pillX + 20, y + 22, b ? RoseGoldTheme.ACCENT_ROSE : RoseGoldTheme.BORDER_SUBTLE);
            g.drawCenteredString(font, b ? "ON" : "OFF", ctrlX + ctrlW / 2, y + 10, b ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
        } else if (cur instanceof Number num && e.minVal() != null && e.maxVal() != null) {
            double ratio = Math.max(0.0, Math.min(1.0, (num.doubleValue() - e.minVal()) / (e.maxVal() - e.minVal())));
            g.fill(ctrlX + 2, y + 6, ctrlX + 2 + (int) ((ctrlW - 4) * ratio), y + 22, 0x55E5A49B);
            g.drawCenteredString(font, String.valueOf(num), ctrlX + ctrlW / 2, y + 10, RoseGoldTheme.TEXT_PRIMARY);
        } else if (e.isHexColor()) {
            int rgb = 0xFFFFFFFF;
            try { rgb = 0xFF000000 | Integer.parseInt(String.valueOf(cur).replace("#", ""), 16); } catch (Exception ignored) {}
            g.fill(ctrlX + 4, y + 7, ctrlX + 18, y + 21, rgb);
            g.drawCenteredString(font, String.valueOf(cur), ctrlX + ctrlW / 2 + 6, y + 10, RoseGoldTheme.ACCENT_ROSE);
        } else if (cur instanceof List<?> list) {
            g.drawCenteredString(font, "List (" + list.size() + ")", ctrlX + ctrlW / 2, y + 10, RoseGoldTheme.ACCENT_GOLD);
        } else {
            g.drawCenteredString(font, font.plainSubstrByWidth(String.valueOf(cur), ctrlW - 10), ctrlX + ctrlW / 2, y + 10, RoseGoldTheme.ACCENT_ROSE);
        }
    }
}