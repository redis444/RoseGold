package com.rosegold.ui.screen;

import com.rosegold.api.RoseGoldAPI;
import com.rosegold.config.ForgeSpecScanner;
import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.render.ParallaxCanvas;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.forgespi.language.IModInfo;
import java.util.*;

public final class RoseGoldModsScreen extends Screen {
    private final Screen parent;
    private final AnimationEngine anim = new AnimationEngine();
    private final ParallaxCanvas parallax = new ParallaxCanvas(anim);
    private final List<IModInfo> allMods;
    private List<IModInfo> filteredMods;
    private IModInfo selectedMod;
    private EditBox searchBox;
    private RoseButton configureBtn;
    private float targetScroll = 0f;

    public RoseGoldModsScreen(Screen parent) {
        super(Component.translatable("rosegold.mods.title"));
        this.parent = parent;
        this.allMods = ModList.get().getMods().stream()
            .sorted(Comparator.comparing(IModInfo::getDisplayName, String.CASE_INSENSITIVE_ORDER)).toList();
        this.filteredMods = new ArrayList<>(allMods);
        if (!filteredMods.isEmpty()) selectedMod = filteredMods.get(0);
    }

    @Override
    protected void init() {
        int leftW = Math.max(150, (int) (width * 0.34f));
        searchBox = new EditBox(font, 16, 36, leftW - 24, 18, Component.translatable("rosegold.mods.search"));
        searchBox.setHint(Component.translatable("rosegold.mods.search"));
        searchBox.setResponder(this::applyFilter);
        addRenderableWidget(searchBox);

        int rightX = leftW + 12;
        int rightW = width - rightX - 16;
        configureBtn = new RoseButton(anim, "cfg", rightX + 16, height - 36, 130, 20,
            Component.translatable("rosegold.mods.configure"), true, b -> openSelectedConfig());
        addRenderableWidget(configureBtn);
        addRenderableWidget(new RoseButton(anim, "back", rightX + rightW - 96, height - 36, 80, 20,
            Component.translatable("rosegold.config.back"), false, b -> onClose()));
        updateConfigureState();
    }

    private void applyFilter(String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        filteredMods = allMods.stream()
            .filter(m -> q.isEmpty() || m.getDisplayName().toLowerCase(Locale.ROOT).contains(q) || m.getModId().contains(q))
            .toList();
        targetScroll = 0f;
        if (!filteredMods.contains(selectedMod)) selectedMod = filteredMods.isEmpty() ? null : filteredMods.get(0);
        updateConfigureState();
    }

    private boolean hasConfig(IModInfo info) {
        if (info == null) return false;
        if (RoseGoldAPI.getCustomConfigScreen(info.getModId()).isPresent()) return true;
        if (!ForgeSpecScanner.getModConfigs(info.getModId()).isEmpty()) return true;
        return ModList.get().getModContainerById(info.getModId())
            .flatMap(c -> c.getCustomExtension(ConfigScreenHandler.ConfigScreenFactory.class)).isPresent();
    }

    private void updateConfigureState() {
        if (configureBtn != null) {
            boolean ok = hasConfig(selectedMod);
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
        if (!cfgs.isEmpty()) { minecraft.setScreen(new RoseGoldConfigScreen(this, selectedMod.getDisplayName(), cfgs)); return; }
        ModList.get().getModContainerById(id)
            .flatMap(c -> c.getCustomExtension(ConfigScreenHandler.ConfigScreenFactory.class))
            .ifPresent(f -> minecraft.setScreen(f.screenFunction().apply(minecraft, this)));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int maxScroll = Math.max(0, filteredMods.size() * 28 - (height - 76));
        targetScroll = Math.max(0f, Math.min(maxScroll, targetScroll - (float) delta * 24f));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        int leftW = Math.max(150, (int) (width * 0.34f));
        if (btn == 0 && mx >= 16 && mx <= leftW - 8 && my >= 60 && my <= height - 16) {
            int idx = (int) ((my - 60 + anim.get("mods_scroll", 0f)) / 28);
            if (idx >= 0 && idx < filteredMods.size()) {
                selectedMod = filteredMods.get(idx);
                updateConfigureState();
                return true;
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame();
        parallax.updateCursor(mouseX, mouseY, width, height);
        RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(10f), parallax.offsetY(10f));
        int leftW = Math.max(150, (int) (width * 0.34f));
        g.drawString(font, "RoseGold's Lib // Mods (" + filteredMods.size() + ")", 16, 16, RoseGoldTheme.ACCENT_GOLD);

        float scroll = anim.smooth("mods_scroll", targetScroll, 14f);
        g.enableScissor(14, 60, leftW - 6, height - 14);
        for (int i = 0; i < filteredMods.size(); i++) {
            IModInfo m = filteredMods.get(i);
            int y = (int) (60 + i * 28 - scroll);
            if (y + 24 < 60 || y > height - 14) continue;
            boolean hovered = mouseX >= 16 && mouseX <= leftW - 8 && mouseY >= y && mouseY <= y + 24;
            RoseGoldTheme.drawCard(g, 16, y, leftW - 24, 24, anim.smooth("mod_h_" + m.getModId(), hovered ? 1f : 0f, 12f), m == selectedMod);
            g.drawString(font, m.getDisplayName(), 24, y + 4, RoseGoldTheme.TEXT_PRIMARY);
            g.drawString(font, m.getVersion().toString(), 24, y + 14, RoseGoldTheme.TEXT_MUTED);
        }
        g.disableScissor();

        int rightX = leftW + 12;
        int rightW = width - rightX - 16;
        RoseGoldTheme.drawCard(g, rightX, 36, rightW, height - 80, 0f, false);
        if (selectedMod != null) {
            g.drawString(font, selectedMod.getDisplayName(), rightX + 16, 50, RoseGoldTheme.ACCENT_GOLD);
            g.drawString(font, "ID: " + selectedMod.getModId() + " | v" + selectedMod.getVersion(), rightX + 16, 64, RoseGoldTheme.TEXT_MUTED);
            g.drawWordWrap(font, Component.literal(selectedMod.getDescription().trim()), rightX + 16, 86, rightW - 32, RoseGoldTheme.TEXT_PRIMARY);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}