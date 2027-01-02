package com.rosegold.ui.screen;

import com.rosegold.config.*;
import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.render.ParallaxCanvas;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import java.util.*;

public final class RoseGoldConfigScreen extends Screen {
    private final Screen parent;
    private final String modTitle;
    private final List<ConfigSession> sessions = new ArrayList<>();
    private int activeTab = 0;
    private String selectedCategory = null;
    private EditBox searchBox;
    private final AnimationEngine anim = new AnimationEngine();
    private final ParallaxCanvas parallax = new ParallaxCanvas(anim);
    private RoseButton saveBtn;
    private float targetScroll = 0f;
    private float targetCatScroll = 0f;
    private List<String> cachedCategories = List.of();
    private List<ConfigEntryData> cachedVisible = List.of();
    private ConfigEntryData draggingSlider = null;
    private static java.lang.reflect.Method pmDirtyMethod; private static boolean pmChecked = false;
    private static boolean isPhraseDraftDirty() { if (!pmChecked) { pmChecked = true; try { pmDirtyMethod = Class.forName("com.dialogues.config.PhraseManager").getMethod("hasDirtyDraft"); } catch (Throwable ignored) {} } try { return pmDirtyMethod != null && Boolean.TRUE.equals(pmDirtyMethod.invoke(null)); } catch (Throwable ignored) { return false; } }

    public RoseGoldConfigScreen(Screen parent, String modTitle, List<ModConfig> configs) {
        super(Component.literal(modTitle));
        this.parent = parent;
        this.modTitle = modTitle;
        for (ModConfig mc : configs)
            if (mc.getSpec() instanceof ModConfigSpec fcs) sessions.add(new ConfigSession(mc, ForgeSpecScanner.scan(fcs)));
        ensureValidCategory();
        rebuildCache();
    }

    private void ensureValidCategory() {
        if (sessions.isEmpty()) return;
        List<String> cats = computeCategories(sessions.get(activeTab));
        if (!cats.isEmpty() && (selectedCategory == null || !cats.contains(selectedCategory))) {
            selectedCategory = cats.get(0);
        }
    }

    @Override
    protected void init() {
        clearWidgets();
        ensureValidCategory();
        rebuildCache();
        int tabX = 16;
        for (int i = 0; i < sessions.size(); i++) {
            final int idx = i;
            addRenderableWidget(new RoseButton(anim, "tab_" + i, tabX, 32, 72, 18,
                Component.literal(RoseGoldTheme.named(sessions.get(i).modConfig().getType().name())), i == activeTab,
                b -> { activeTab = idx; selectedCategory = null; targetScroll = 0f; targetCatScroll = 0f; init(); }));
            tabX += 76;
        }
        if (!sessions.isEmpty()) {
            String mid = sessions.get(activeTab).modConfig().getModId();
            var sim = com.rosegold.api.RoseGoldAPI.getStageSimulator(mid);
            if (sim.isPresent() || "dialogues".equals(mid)) {
                addRenderableWidget(new RoseButton(anim, "open_sim", width - 146, 32, 130, 18,
                    Component.translatable("rosegold.sim.title"), true, b -> {
                        if (minecraft != null) minecraft.setScreen(sim.map(f -> f.apply(this)).orElseGet(() -> new com.rosegold.ui.scene.DialogueSimulatorScreen(this)));
                    }));
            }
        }
        int leftW = Math.max(145, (int) (width * 0.26f));
        searchBox = new EditBox(font, 22, 61, leftW - 34, 12, Component.translatable("rosegold.config.search"));
        searchBox.setBordered(false);
        searchBox.setTextColor(RoseGoldTheme.TEXT_PRIMARY);
        searchBox.setHint(Component.translatable("rosegold.config.search"));
        searchBox.setResponder(q -> { targetScroll = 0f; rebuildCache(); });
        addRenderableWidget(searchBox);
        saveBtn = new RoseButton(anim, "save", 16, height - 30, 96, 20, Component.translatable("rosegold.config.save"), true, b -> {
            if (!sessions.isEmpty()) { sessions.get(activeTab).save(); VoiceControlHelper.commitOgg(); VoiceControlHelper.notifyDialoguesSync(); try { Class.forName("com.dialogues.config.PhraseManager").getMethod("commitDraft").invoke(null); } catch (Throwable ignored) {} }
        });
        addRenderableWidget(saveBtn);
        addRenderableWidget(new RoseButton(anim, "reset", 118, height - 30, 96, 20, Component.translatable("rosegold.config.reset_all"), false, b -> { if (!sessions.isEmpty()) sessions.get(activeTab).resetAll(); }));
        addRenderableWidget(new RoseButton(anim, "back", width - 96, height - 30, 80, 20, Component.translatable("rosegold.config.back"), false, b -> onClose()));
    }
    private void rebuildCache() {
        if (sessions.isEmpty()) { cachedCategories = List.of(); cachedVisible = List.of(); return; }
        ConfigSession s = sessions.get(activeTab);
        cachedCategories = computeCategories(s);
        cachedVisible = computeVisible(s);
    }

    private List<String> getCategories(ConfigSession s) { return cachedCategories.isEmpty() ? computeCategories(s) : cachedCategories; }
    private List<ConfigEntryData> getVisible(ConfigSession s) { return cachedVisible; }

    private static boolean isMissingIntegration(String cat) {
        String low = cat.toLowerCase(Locale.ROOT).trim();
        var ml = ModList.get();
        if (low.startsWith("integration")) {
            String sub = low.contains(" > ") ? low.substring(low.lastIndexOf(" > ") + 3).trim() : low;
            String flat = sub.replaceAll("[^a-z0-9]", "");
            String snake = sub.replaceAll("[^a-z0-9]+", "_");
            if (!flat.isEmpty() && !ml.isLoaded(flat) && !ml.isLoaded(snake)) return true;
        }
        if (low.contains("scuba") && !ml.isLoaded("scubagear") && !ml.isLoaded("scuba_gear")) return true;
        if ((low.contains("text_animator") || low.contains("text animator")) && !ml.isLoaded("textanimator")) return true;
        if (low.contains("voice_chat") || low.contains("voice chat")) return !ml.isLoaded("voicechat") && !ml.isLoaded("simplevoicechat");
        if (low.contains("sound_physics") || low.contains("sound physics")) return !ml.isLoaded("sound_physics_remastered") && !ml.isLoaded("soundphysics");
        return false;
    }

    private List<String> computeCategories(ConfigSession s) {
        Set<String> c = new LinkedHashSet<>();
        String mid = s.modConfig().getModId();
        for (ConfigEntryData e : s.entries()) {
            if (VoiceControlHelper.isHiddenCompanion(mid, e) || isMissingIntegration(e.category())) continue;
            c.add(e.category());
        }
        return new ArrayList<>(c);
    }

    private List<ConfigEntryData> computeVisible(ConfigSession s) {
        String q = searchBox != null ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        String modId = s.modConfig().getModId();
        return s.entries().stream()
            .filter(e -> !VoiceControlHelper.isHiddenCompanion(modId, e) && !isMissingIntegration(e.category()))
            .filter(e -> !q.isEmpty() || selectedCategory == null || e.category().equals(selectedCategory))
            .filter(e -> q.isEmpty()
                || e.key().toLowerCase(Locale.ROOT).contains(q)
                || ConfigLabelFormatter.formatKey(modId, e.path(), e.key()).toLowerCase(Locale.ROOT).contains(q)
                || e.comment().toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private static String readableRange(ConfigEntryData e, String tip) {
        if (String.join(".", e.path()).contains("trigger_chances") || e.key().equals("voiceVolume")) return java.util.regex.Pattern.compile("Range:[^\\n]*").matcher(tip).replaceAll(line -> java.util.regex.Pattern.compile("\\d+(\\.\\d+)?").matcher(line.group()).replaceAll(r -> Math.round(Double.parseDouble(r.group()) * 100) + "%"));
        boolean seconds = String.join(".", e.path()).contains("trigger_cooldowns") || e.key().endsWith("CooldownMs");
        final int divisor = seconds ? 1 : e.key().endsWith("Ms") ? 1000 : e.key().endsWith("Ticks") ? 20 : 0;
        if (divisor == 0) return tip;
        java.util.regex.Matcher range = java.util.regex.Pattern.compile("Range:[^\\n]*").matcher(tip);
        if (!range.find()) return tip;
        String converted = java.util.regex.Pattern.compile("\\d+").matcher(range.group()).replaceAll(r -> java.math.BigDecimal.valueOf(Long.parseLong(r.group())).divide(java.math.BigDecimal.valueOf(divisor)).stripTrailingZeros().toPlainString() + "s");
        return tip.substring(0, range.start()) + converted + tip.substring(range.end());
    }

    private void applySlider(ConfigSession s, ConfigEntryData e, double mx, int cx, int cw) {
        if (e.minVal() == null || e.maxVal() == null) return;
        double raw = e.minVal() + Math.max(0.0, Math.min(1.0, (mx - cx) / (double) cw)) * (e.maxVal() - e.minVal());
        Object cur = s.get(e.path());
        boolean isInt = (e.getDefault() instanceof Integer) || (cur instanceof Integer);
        int step = e.key().endsWith("Ms") && !e.key().endsWith("CooldownMs") ? 100 : (e.key().equals("stayDurationTicks") ? 2 : 1);
        double snapped = Math.max(e.minVal(), Math.min(e.maxVal(), Math.round(raw / step) * (double) step));
        if (isInt) s.set(e.path(), (int) Math.round(snapped));
        else s.set(e.path(), Math.round(raw * 100.0) / 100.0);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double delta) {
        if (sessions.isEmpty()) return false;
        int leftW = Math.max(145, (int) (width * 0.26f));
        if (mx <= leftW) {
            int maxCat = Math.max(0, getCategories(sessions.get(activeTab)).size() * 21 - (height - 118));
            targetCatScroll = Math.max(0f, Math.min(maxCat, targetCatScroll - (float) delta * 21f));
            return true;
        }
        int max = Math.max(0, getVisible(sessions.get(activeTab)).size() * 32 - (height - 96));
        targetScroll = Math.max(0f, Math.min(max, targetScroll - (float) delta * 26f));
        return true;
    }
    @Override
    @SuppressWarnings("unchecked")
    public boolean mouseClicked(double mx, double my, int btn) {
        if (!sessions.isEmpty() && (btn == 0 || btn == 1)) {
            ConfigSession s = sessions.get(activeTab);
            String modId = s.modConfig().getModId();
            int leftW = Math.max(145, (int) (width * 0.26f));
            if (btn == 0 && mx >= 16 && mx <= leftW - 6 && my >= 80 && my <= height - 38) {
                List<String> cats = getCategories(s);
                int idx = (int) ((my - 80 + anim.get("cat_scroll", 0f)) / 21);
                if (idx >= 0 && idx < cats.size()) { selectedCategory = cats.get(idx); if (searchBox != null) searchBox.setValue(""); targetScroll = 0f; rebuildCache(); return true; }
            }
            int rightX = leftW + 8, ctrlW = 136, ctrlX = width - 44 - ctrlW;
            if (my >= 56 && my <= height - 38 && mx >= rightX) {
                List<ConfigEntryData> vis = getVisible(s);
                for (int i = 0; i < vis.size(); i++) {
                    int y = (int) (56 + i * 32 - anim.get("cfg_scroll", 0f));
                    if (my >= y && my <= y + 28) {
                        ConfigEntryData e = vis.get(i);
                        if (btn == 0 && mx >= width - 38 && mx <= width - 18) { s.resetEntry(e); return true; }
                        if (mx >= ctrlX && mx <= ctrlX + ctrlW) {
                            if (VoiceControlHelper.isVoiceSelector(modId, e)) {
                                int subW = ctrlW - 44;
                                if (mx < ctrlX + subW) VoiceControlHelper.cycleVoice(s, e, btn == 1 ? -1 : 1);
                                else if (btn == 0 && mx < ctrlX + subW + 22) VoiceControlHelper.playPreview(s, e);
                                else if (btn == 0) Util.getPlatform().openFile(VoiceControlHelper.getSoundsDir(modId));
                                return true;
                            }
                            if (btn != 0) return false;
                            Object cur = s.get(e.path());
                            if (cur instanceof Boolean b) { s.set(e.path(), !b); return true; }
                            if (cur instanceof Enum<?> en) { Object[] c = en.getDeclaringClass().getEnumConstants(); s.set(e.path(), c[(en.ordinal() + 1) % c.length]); return true; }
                            if (cur instanceof Number && e.minVal() != null) { draggingSlider = e; applySlider(s, e, mx, ctrlX, ctrlW); return true; }
                            if (e.isHexColor() && minecraft != null) { minecraft.setScreen(new HexColorScreen(this, e.key(), String.valueOf(cur), h -> s.set(e.path(), h))); return true; }
                            if (cur instanceof List<?> l && minecraft != null) { minecraft.setScreen(new ListEditorScreen(this, com.rosegold.config.ConfigLabelFormatter.formatKey(s.modConfig().getModId(), e.path(), e.key()), (List<String>) l, u -> s.set(e.path(), u))); return true; }
                        }
                    }
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (draggingSlider != null && !sessions.isEmpty()) { applySlider(sessions.get(activeTab), draggingSlider, mx, width - 180, 136); return true; }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) { draggingSlider = null; return super.mouseReleased(mx, my, btn); }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame(); VoiceControlHelper.tickAudio(); parallax.updateCursor(mouseX, mouseY, width, height);
        RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(8f), parallax.offsetY(8f));
        g.drawString(font, modTitle + " // " + net.minecraft.client.resources.language.I18n.get("rosegold.config.title"), 16, 14, RoseGoldTheme.ACCENT_GOLD);
        List<FormattedCharSequence> tip = null;
        if (!sessions.isEmpty()) {
            ConfigSession s = sessions.get(activeTab); saveBtn.active = s.isDirty() || isPhraseDraftDirty() || VoiceControlHelper.isOggDirty();
            String modId = s.modConfig().getModId();
            int leftW = Math.max(145, (int) (width * 0.26f));
            RoseGoldTheme.drawCard(g, 16, 56, leftW - 22, 18, searchBox != null && searchBox.isFocused() ? 1f : 0f, searchBox != null && searchBox.isFocused());
            float catScroll = anim.smooth("cat_scroll", targetCatScroll, 14f);
            g.enableScissor(14, 80, leftW - 4, height - 38);
            List<String> cats = getCategories(s);
            double guiScale = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
            g.pose().pushPose();
            g.pose().translate(0.0f, (float) (-Math.round((catScroll - Math.floor(catScroll)) * guiScale) / guiScale), 0.0f);
            for (int i = 0; i < cats.size(); i++) {
                int cy = 80 + i * 21 - (int) Math.floor(catScroll);
                if (cy + 19 < 80 || cy > height - 38) continue;
                boolean act = cats.get(i).equals(selectedCategory);
                RoseGoldTheme.drawCard(g, 16, cy, leftW - 22, 19, act ? 1f : 0f, act);
                String catLabel = ConfigLabelFormatter.formatCategory(modId, cats.get(i));
                RoseGoldTheme.drawFittedString(g, font, catLabel, 24, cy + 6, leftW - 34, act ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_PRIMARY);
            }
            g.pose().popPose();
            g.disableScissor();
            int rightX = leftW + 8, rightW = width - rightX - 16, ctrlW = 136, ctrlX = width - 44 - ctrlW;
            float scroll = anim.smooth("cfg_scroll", targetScroll, 14f);
            g.enableScissor(rightX - 2, 56, width - 14, height - 38);
            List<ConfigEntryData> vis = getVisible(s);
            g.pose().pushPose();
            g.pose().translate(0.0f, (float) (-Math.round((scroll - Math.floor(scroll)) * guiScale) / guiScale), 0.0f);
            for (int i = 0; i < vis.size(); i++) {
                ConfigEntryData e = vis.get(i); int y = 56 + i * 32 - (int) Math.floor(scroll);
                if (y + 28 < 56 || y > height - 38) continue;
                boolean hov = mouseY >= y && mouseY <= y + 28 && mouseX >= rightX && mouseX <= width - 16;
                boolean mod = s.isModified(e);
                RoseGoldTheme.drawCard(g, rightX, y, rightW, 28, anim.smooth("cfg_h_" + i, hov ? 1f : 0f, 12f), mod);
                String prettyKey = ConfigLabelFormatter.formatKey(modId, e.path(), e.key());
                RoseGoldTheme.drawFittedString(g, font, prettyKey, rightX + 10, y + 10, rightW - ctrlW - 44, mod ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_PRIMARY);
                ConfigRowHelper.renderControl(g, font, anim, s, e, ctrlX, y, ctrlW);
                RoseGoldTheme.drawCard(g, width - 38, y + 4, 20, 20, 0f, false);
                g.drawCenteredString(font, "R", width - 28, y + 10, mod ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
                if (hov && !e.comment().isEmpty() && !VoiceControlHelper.isVoiceSelector(modId, e)) {
                    String cleanTip = e.comment().replaceAll("(?i)\\s*Allowed Values:.*", "").replaceAll("(?m)^\\s*Default:.*\\R?", "").trim();
                    if (!cleanTip.isEmpty()) tip = font.split(Component.literal(readableRange(e, cleanTip)), 240);
                }
            }
            g.pose().popPose();
            g.disableScissor();
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (tip != null) g.renderTooltip(font, tip, mouseX, mouseY);
    }

    @Override
    public void removed() { anim.clear(); VoiceControlHelper.resetDraft(); super.removed(); }

    @Override
    public void onClose() { try { Class.forName("com.dialogues.config.PhraseManager").getMethod("discardDraft").invoke(null); } catch (Throwable ignored) {} if (minecraft != null) minecraft.setScreen(parent); }
}