package com.rosegold.ui.screen;

import com.rosegold.config.*;
import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.theme.RoseGoldTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import java.util.List;

public final class ConfigRowHelper {
    private ConfigRowHelper() {}

    public static void renderControl(GuiGraphics g, Font font, AnimationEngine anim, ConfigSession s, ConfigEntryData e, int cx, int y, int cw) {
        Object cur = s.get(e.path());
        if (VoiceControlHelper.isVoiceSelector(s.modConfig().getModId(), e)) {
            int subW = cw - 44;
            RoseGoldTheme.drawCard(g, cx, y + 4, subW, 20, 0f, false);
            RoseGoldTheme.drawFittedCentered(g, font, RoseGoldTheme.named(VoiceControlHelper.getDisplayLabel(s, e)), cx + subW / 2, y + 10, subW - 8, RoseGoldTheme.TEXT_PRIMARY);
            boolean busy = VoiceControlHelper.isPreviewBusy();
            RoseGoldTheme.drawCard(g, cx + subW + 2, y + 4, 20, 20, 0f, !busy);
            g.drawCenteredString(font, ">", cx + subW + 12, y + 10, busy ? RoseGoldTheme.TEXT_MUTED : RoseGoldTheme.ACCENT_GOLD);
            RoseGoldTheme.drawCard(g, cx + subW + 24, y + 4, 20, 20, 0f, false);
            g.drawCenteredString(font, "...", cx + subW + 34, y + 10, RoseGoldTheme.TEXT_PRIMARY);
            return;
        }
        if (cur instanceof Boolean b) {
            RoseGoldTheme.drawCard(g, cx, y + 4, cw, 20, 0f, false);
            float t = anim.smooth("tog_" + e.key(), b ? 1f : 0f, 14f);
            int knobX = (int) (cx + 3 + t * (cw - 24));
            g.fill(knobX, y + 6, knobX + 18, y + 22, b ? RoseGoldTheme.ACCENT_ROSE : 0xFF4B373E);
            g.drawCenteredString(font, net.minecraft.client.resources.language.I18n.get(b ? "rosegold.config.on" : "rosegold.config.off"), cx + cw / 2, y + 10, b ? RoseGoldTheme.TEXT_PRIMARY : RoseGoldTheme.TEXT_MUTED);
        } else if (cur instanceof Enum<?> en) {
            RoseGoldTheme.drawCard(g, cx, y + 4, cw, 20, 0f, false);
            RoseGoldTheme.drawFittedCentered(g, font, RoseGoldTheme.named(en.name()), cx + cw / 2, y + 10, cw - 8, RoseGoldTheme.TEXT_PRIMARY);
        } else if (cur instanceof Number num && e.minVal() != null && e.maxVal() != null) {
            RoseGoldTheme.drawCard(g, cx, y + 4, cw, 20, 0f, false);
            double norm = Math.max(0.0, Math.min(1.0, (num.doubleValue() - e.minVal()) / (e.maxVal() - e.minVal())));
            g.fill(cx + 2, y + 6, cx + 2 + (int) ((cw - 4) * norm), y + 22, 0x779E6B74);
            boolean isInt = (e.getDefault() instanceof Integer) || (cur instanceof Integer);
            String txt = isInt ? String.valueOf((int) Math.round(num.doubleValue())) : String.format("%.2f", num.doubleValue());
            if (String.join(".", e.path()).contains("trigger_cooldowns") || e.key().endsWith("CooldownMs")) txt += "s";
            else if (e.key().endsWith("Ms") || e.key().endsWith("Ticks")) txt = java.math.BigDecimal.valueOf(Math.round(num.doubleValue())).divide(java.math.BigDecimal.valueOf(e.key().endsWith("Ms") ? 1000 : 20)).stripTrailingZeros().toPlainString() + "s";
            if (String.join(".", e.path()).contains("trigger_chances") || e.key().equals("voiceVolume")) txt = Math.round(num.doubleValue() * 100) + "%";
            g.drawCenteredString(font, txt, cx + cw / 2, y + 10, RoseGoldTheme.TEXT_PRIMARY);
        } else if (e.isHexColor()) {
            RoseGoldTheme.drawCard(g, cx, y + 4, cw, 20, 0f, false);
            int rgb = 0xFFFFFF;
            try { rgb = Integer.parseInt(String.valueOf(cur).replace("#", "").trim(), 16) & 0xFFFFFF; } catch (Exception ignored) {}
            g.fill(cx + 4, y + 7, cx + 18, y + 21, 0xFF000000 | rgb);
            g.drawCenteredString(font, String.valueOf(cur), cx + cw / 2 + 8, y + 10, RoseGoldTheme.TEXT_PRIMARY);
        } else if (cur instanceof List<?> list) {
            RoseGoldTheme.drawCard(g, cx, y + 4, cw, 20, 0f, false);
            g.drawCenteredString(font, net.minecraft.client.resources.language.I18n.get("rosegold.config.edit", list.size()), cx + cw / 2, y + 10, RoseGoldTheme.ACCENT_GOLD);
        }
    }
}