package com.rosegold.ui.screen;

import com.rosegold.RoseGoldMod;
import com.rosegold.api.RoseGoldAPI;
import com.rosegold.config.ForgeSpecScanner;
import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.render.ParallaxCanvas;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforgespi.language.IModInfo;
import java.util.*;

public final class RoseGoldModsScreen extends Screen {
    private final Screen parent;
    private final AnimationEngine anim = new AnimationEngine();
    private final ParallaxCanvas parallax = new ParallaxCanvas(anim);
    private final List<IModInfo> myMods;
    private IModInfo selectedMod;
    private RoseButton configureBtn;
    private float targetScroll = 0f;

    public RoseGoldModsScreen(Screen parent) {
        super(Component.translatable("rosegold.mods.hub"));
        this.parent = parent;
        this.myMods = ModList.get().getMods().stream()
            .filter(m -> !m.getModId().equals(RoseGoldMod.MOD_ID))
            .filter(m -> RoseGoldAPI.getCustomConfigScreen(m.getModId()).isPresent()
                || m.getConfig().getConfigElement("authors").map(a -> a.toString().contains("1accpermonth")).orElse(false))
            .sorted(Comparator.comparing(IModInfo::getDisplayName, String.CASE_INSENSITIVE_ORDER))
            .toList();
        if (!myMods.isEmpty()) selectedMod = myMods.get(0);
    }

    private int leftColumnWidth() {
        return Math.max(120, Math.min(240, (int) (width * 0.36f)));
    }

    @Override
    protected void init() {
        clearWidgets();
        int leftW = leftColumnWidth();
        int rightX = leftW + 8;
        int rightW = Math.max(120, width - rightX - 16);
        int gap = 8;
        int backW = Math.min(80, Math.max(54, (rightW - gap) / 3));
        int cfgW = Math.max(64, rightW - backW - gap);

        configureBtn = new RoseButton(anim, "cfg", rightX, height - 36, cfgW, 20,
            Component.translatable("rosegold.mods.configure"), true, b -> openSelectedConfig());
        addRenderableWidget(configureBtn);
        addRenderableWidget(new RoseButton(anim, "back", rightX + cfgW + gap, height - 36, backW, 20,
            Component.translatable("rosegold.config.back"), false, b -> onClose()));

        int maxScroll = Math.max(0, myMods.size() * 34 - (height - 60));
        targetScroll = Math.max(0f, Math.min(maxScroll, targetScroll));
        updateConfigureState();
    }

    private void updateConfigureState() {
        if (configureBtn != null) {
            boolean ok = selectedMod != null && (RoseGoldAPI.getCustomConfigScreen(selectedMod.getModId()).isPresent()
                || !ForgeSpecScanner.getModConfigs(selectedMod.getModId()).isEmpty());
            configureBtn.active = ok;
            configureBtn.setMessage(Component.translatable(ok ? "rosegold.mods.configure" : "rosegold.mods.no_config"));
        }
    }

    private void openSelectedConfig() {
        if (selectedMod == null || minecraft == null) return;
        String id = selectedMod.getModId();
        var custom = RoseGoldAPI.getCustomConfigScreen(id);
        if (custom.isPresent()) { minecraft.setScreen(custom.get().apply(this)); return; }
        List<ModConfig> cfgs = ForgeSpecScanner.getModConfigs(id);
        if (!cfgs.isEmpty()) minecraft.setScreen(new RoseGoldConfigScreen(this, selectedMod.getDisplayName(), cfgs));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double delta) {
        int maxScroll = Math.max(0, myMods.size() * 34 - (height - 60));
        targetScroll = Math.max(0f, Math.min(maxScroll, targetScroll - (float) delta * 24f));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        int leftW = leftColumnWidth();
        if (btn == 0 && mx >= 16 && mx <= leftW - 4 && my >= 36 && my <= height - 16) {
            int idx = (int) ((my - 36 + anim.get("mods_scroll", 0f)) / 34);
            if (idx >= 0 && idx < myMods.size()) {
                selectedMod = myMods.get(idx);
                updateConfigureState();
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
        RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(10f), parallax.offsetY(10f));
        int leftW = leftColumnWidth();
        g.drawString(font, net.minecraft.client.resources.language.I18n.get("rosegold.mods.my_mods"), 16, 16, RoseGoldTheme.ACCENT_GOLD);

        float scroll = anim.smooth("mods_scroll", targetScroll, 14f);
        g.enableScissor(14, 36, leftW - 2, height - 14);
        for (int i = 0; i < myMods.size(); i++) {
            IModInfo m = myMods.get(i);
            int y = (int) (36 + i * 34 - scroll);
            boolean hovered = mouseX >= 16 && mouseX <= leftW - 4 && mouseY >= y && mouseY <= y + 30;
            RoseGoldTheme.drawCard(g, 16, y, leftW - 20, 30, anim.smooth("mod_h_" + m.getModId(), hovered ? 1f : 0f, 12f), m == selectedMod);
            g.drawString(font, font.plainSubstrByWidth(m.getDisplayName(), leftW - 32), 24, y + 6, RoseGoldTheme.TEXT_PRIMARY);
            g.drawString(font, "v" + m.getVersion(), 24, y + 17, RoseGoldTheme.TEXT_MUTED);
        }
        g.disableScissor();

        int rightX = leftW + 8;
        int rightW = Math.max(120, width - rightX - 16);
        RoseGoldTheme.drawCard(g, rightX, 36, rightW, height - 80, 0f, false);
        if (selectedMod != null) {
            g.drawString(font, font.plainSubstrByWidth(selectedMod.getDisplayName(), rightW - 24), rightX + 12, 48, RoseGoldTheme.ACCENT_GOLD);
            g.drawString(font, "v" + selectedMod.getVersion(), rightX + 12, 62, RoseGoldTheme.TEXT_MUTED);
            int textTop = 78;
            net.minecraft.resources.ResourceLocation banner = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(selectedMod.getModId(), "textures/gui/rosegold_banner.png");
            if (RoseGoldTheme.hasResourceCached(banner)) {
                int bw = Math.min(rightW - 24, 240);
                int bh = Math.max(36, bw / 3);
                if (78 + bh + 24 < height - 48) {
                    com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                    g.blit(banner, rightX + 12, 76, 0, 0, bw, bh, bw, bh);
                    textTop = 76 + bh + 8;
                }
            }
            g.enableScissor(rightX + 8, textTop, rightX + rightW - 8, height - 48);
            g.drawWordWrap(font, Component.literal(selectedMod.getDescription().trim()), rightX + 12, textTop + 2, Math.max(40, rightW - 24), RoseGoldTheme.TEXT_PRIMARY);
            g.disableScissor();
        } else {
            g.drawString(font, net.minecraft.client.resources.language.I18n.get("rosegold.mods.none"), rightX + 12, 48, RoseGoldTheme.TEXT_MUTED);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void removed() { anim.clear(); super.removed(); }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}