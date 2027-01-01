package com.rosegold.ui.theme;

import net.minecraft.client.gui.GuiGraphics;

public final class RoseGoldTheme {
    public static final int BG_TOP = 0xEE140E10;
    public static final int BG_BOTTOM = 0xF21E1417;
    public static final int PANEL_BG = 0xDC1C1518;
    public static final int PANEL_HOVER = 0xE6261C20;
    public static final int BORDER_SUBTLE = 0xFF4A353B;
    public static final int ACCENT_ROSE = 0xFFE5A49B;
    public static final int ACCENT_GOLD = 0xFFF3C6B8;
    public static final int TEXT_PRIMARY = 0xFFF5EFEF;
    public static final int TEXT_MUTED = 0xFFA89699;

    public static String named(String raw) {
        if (raw == null) return "";
        String key = "rosegold.value." + raw.toLowerCase(java.util.Locale.ROOT);
        return net.minecraft.client.resources.language.I18n.exists(key) ? net.minecraft.client.resources.language.I18n.get(key) : raw;
    }

    public static void drawFittedString(GuiGraphics g, net.minecraft.client.gui.Font font, String text, int x, int y, int maxW, int color) {
        int w = font.width(text);
        if (w <= maxW || w <= 0) { g.drawString(font, text, x, y, color); return; }
        float s = Math.max(0.34f, (float) maxW / (float) w);
        g.pose().pushPose();
        g.pose().translate(x, y + (9f * (1f - s)) * 0.5f, 0f);
        g.pose().scale(s, s, 1f);
        g.drawString(font, font.plainSubstrByWidth(text, (int) (maxW / s)), 0, 0, color);
        g.pose().popPose();
    }

    public static void drawFittedCentered(GuiGraphics g, net.minecraft.client.gui.Font font, String text, int centerX, int y, int maxW, int color) {
        int w = font.width(text);
        if (w <= maxW || w <= 0) { g.drawCenteredString(font, text, centerX, y, color); return; }
        float s = Math.max(0.34f, (float) maxW / (float) w);
        String cut = font.plainSubstrByWidth(text, (int) (maxW / s));
        g.pose().pushPose();
        g.pose().translate(centerX, y + (9f * (1f - s)) * 0.5f, 0f);
        g.pose().scale(s, s, 1f);
        g.drawString(font, cut, -font.width(cut) / 2, 0, color);
        g.pose().popPose();
    }

    private static final java.util.Map<net.minecraft.resources.ResourceLocation, Boolean> TEX_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean hasResourceCached(net.minecraft.resources.ResourceLocation rl) {
        if (rl == null) return false;
        if (TEX_CACHE.size() > 128) TEX_CACHE.clear();
        return TEX_CACHE.computeIfAbsent(rl, k -> net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(k).isPresent());
    }

    public static void drawBackdrop(GuiGraphics g, int w, int h, float shiftX, float shiftY) {
        g.fillGradient(0, 0, w, h, BG_TOP, BG_BOTTOM);
        int glowCx = (int) (w * 0.5f + shiftX * 1.4f);
        int glowCy = (int) (h * 0.35f + shiftY * 1.4f);
        double guiScale = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
        float exactX = w * 0.5f + shiftX * 1.4f;
        float exactY = h * 0.35f + shiftY * 1.4f;
        g.pose().pushPose();
        g.pose().translate((float) (Math.round(exactX * guiScale) / guiScale) - glowCx, (float) (Math.round(exactY * guiScale) / guiScale) - glowCy, 0.0f);
        g.fill(glowCx - 180, glowCy - 120, glowCx + 180, glowCy + 120, 0x14E5A49B);
        g.pose().popPose();
    }

    public static void drawCard(GuiGraphics g, int x, int y, int w, int h, float hoverProgress, boolean active) {
        int bg = lerpColor(PANEL_BG, PANEL_HOVER, hoverProgress);
        int border = active ? ACCENT_GOLD : lerpColor(BORDER_SUBTLE, ACCENT_ROSE, hoverProgress);
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
        if (active) g.fill(x + 1, y + 3, x + 3, y + h - 3, ACCENT_ROSE);
    }

    public static int lerpColor(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        return ((int) (a1 + (a2 - a1) * t) << 24)
             | ((int) (r1 + (r2 - r1) * t) << 16)
             | ((int) (g1 + (g2 - g1) * t) << 8)
             | (int) (b1 + (b2 - b1) * t);
    }
}