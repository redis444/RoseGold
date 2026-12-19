package com.rosegold.ui.screen;

import com.rosegold.config.ConfigEntryData;
import com.rosegold.config.ConfigSession;
import com.rosegold.config.ForgeSpecScanner;
import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.render.ParallaxCanvas;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import java.util.*;

public final class RoseGoldConfigScreen extends Screen {
    private final Screen parent;
    private final String modTitle;
    private final List<ConfigSession> sessions = new ArrayList<>();
    private int activeTab = 0;
    private final AnimationEngine anim = new AnimationEngine();
    private final ParallaxCanvas parallax = new ParallaxCanvas(anim);
    private RoseButton saveBtn;
    private float targetScroll = 0f;

    public RoseGoldConfigScreen(Screen parent, String modTitle, List<ModConfig> configs) {
        super(Component.literal(modTitle));
        this.parent = parent;
        this.modTitle = modTitle;
        for (ModConfig mc : configs) {
            if (mc.getSpec() instanceof ForgeConfigSpec fcs) {
                sessions.add(new ConfigSession(mc, ForgeSpecScanner.scan(fcs)));
            }
        }
    }

    @Override
    protected void init() {
        clearWidgets();
        int tabX = 16;
        for (int i = 0; i < sessions.size(); i++) {
            final int idx = i;
            String label = sessions.get(i).modConfig().getType().name();
            addRenderableWidget(new RoseButton(anim, "tab_" + i, tabX, 34, 72, 18,
                Component.literal(label), i == activeTab, b -> { activeTab = idx; targetScroll = 0f; init(); }));
            tabX += 76;
        }
        saveBtn = new RoseButton(anim, "save", 16, height - 30, 96, 20,
            Component.translatable("rosegold.config.save"), true, b -> { if (!sessions.isEmpty()) sessions.get(activeTab).save(); });
        addRenderableWidget(saveBtn);
        addRenderableWidget(new RoseButton(anim, "reset", 118, height - 30, 96, 20,
            Component.translatable("rosegold.config.reset_all"), false, b -> { if (!sessions.isEmpty()) sessions.get(activeTab).resetAll(); }));
        addRenderableWidget(new RoseButton(anim, "back", width - 96, height - 30, 80, 20,
            Component.translatable("rosegold.config.back"), false, b -> onClose()));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (sessions.isEmpty()) return false;
        int max = Math.max(0, sessions.get(activeTab).entries().size() * 32 - (height - 96));
        targetScroll = Math.max(0f, Math.min(max, targetScroll - (float) delta * 26f));
        return true;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public boolean mouseClicked(double mx, double my, int btn) {
        if (!sessions.isEmpty() && btn == 0 && my >= 58 && my <= height - 38) {
            ConfigSession session = sessions.get(activeTab);
            float scroll = anim.get("cfg_scroll", 0f);
            List<ConfigEntryData> list = session.entries();
            for (int i = 0; i < list.size(); i++) {
                int y = (int) (58 + i * 32 - scroll);
                if (my >= y && my <= y + 28) {
                    ConfigEntryData e = list.get(i);
                    Object cur = session.get(e.path());
                    if (mx >= width - 38 && mx <= width - 18) { session.resetEntry(e); return true; }
                    if (mx >= width - 168 && mx <= width - 44) {
                        if (cur instanceof Boolean b) { session.set(e.path(), !b); return true; }
                        else if (cur instanceof Enum<?> en) {
                            Object[] constants = en.getDeclaringClass().getEnumConstants();
                            session.set(e.path(), constants[(en.ordinal() + 1) % constants.length]);
                            return true;
                        } else if (cur instanceof Number num) {
                            double next = num.doubleValue() + (cur instanceof Integer ? 1 : 0.1);
                            if (!e.valueSpec().test(next)) next = ((Number) e.getDefault()).doubleValue();
                            session.set(e.path(), (cur instanceof Integer) ? (int) Math.round(next) : Math.round(next * 100.0) / 100.0);
                            return true;
                        }
                    }
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame();
        parallax.updateCursor(mouseX, mouseY, width, height);
        RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(8f), parallax.offsetY(8f));
        g.drawString(font, modTitle + " // Config", 16, 14, RoseGoldTheme.ACCENT_GOLD);

        if (!sessions.isEmpty()) {
            ConfigSession session = sessions.get(activeTab);
            saveBtn.active = session.isDirty();
            float scroll = anim.smooth("cfg_scroll", targetScroll, 14f);
            g.enableScissor(14, 58, width - 14, height - 38);
            List<ConfigEntryData> list = session.entries();
            for (int i = 0; i < list.size(); i++) {
                ConfigEntryData e = list.get(i);
                int y = (int) (58 + i * 32 - scroll);
                if (y + 28 < 58 || y > height - 38) continue;
                boolean hovered = mouseY >= y && mouseY <= y + 28 && mouseX >= 16 && mouseX <= width - 16;
                boolean mod = session.isModified(e);
                RoseGoldTheme.drawCard(g, 16, y, width - 32, 28, anim.smooth("cfg_h_" + i, hovered ? 1f : 0f, 12f), mod);
                String group = e.path().size() > 1 ? e.path().get(0) + " > " : "";
                g.drawString(font, group + e.key(), 24, y + 10, mod ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_PRIMARY);
                String valStr = String.valueOf(session.get(e.path()));
                if (valStr.length() > 18) valStr = valStr.substring(0, 15) + "...";
                RoseGoldTheme.drawCard(g, width - 168, y + 4, 124, 20, 0f, false);
                g.drawCenteredString(font, valStr, width - 106, y + 10, RoseGoldTheme.ACCENT_ROSE);
                RoseGoldTheme.drawCard(g, width - 38, y + 4, 20, 20, 0f, false);
                g.drawCenteredString(font, "R", width - 28, y + 10, mod ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
            }
            g.disableScissor();
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}