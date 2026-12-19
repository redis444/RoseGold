
    private void rebuildCache() {
        if (sessions.isEmpty()) { cachedCategories = List.of(); cachedVisible = List.of(); return; }
        ConfigSession s = sessions.get(activeTab);
        cachedCategories = computeCategories(s);
        cachedVisible = computeVisible(s);
    }

    private List<String> getCategories(ConfigSession s) { return cachedCategories.isEmpty() ? computeCategories(s) : cachedCategories; }
    private List<ConfigEntryData> getVisible(ConfigSession s) { return cachedVisible; }

    private List<String> computeCategories(ConfigSession s) {
        Set<String> c = new LinkedHashSet<>();
        for (ConfigEntryData e : s.entries()) c.add(e.category());
        return new ArrayList<>(c);
    }

    private List<ConfigEntryData> computeVisible(ConfigSession s) {
        String q = searchBox != null ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        String modId = s.modConfig().getModId();
        return s.entries().stream()
            .filter(e -> !q.isEmpty() || selectedCategory == null || e.category().equals(selectedCategory))
            .filter(e -> q.isEmpty()
                || e.key().toLowerCase(Locale.ROOT).contains(q)
                || ConfigLabelFormatter.formatKey(modId, e.path(), e.key()).toLowerCase(Locale.ROOT).contains(q)
                || e.comment().toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private void applySlider(ConfigSession s, ConfigEntryData e, double mx, int cx, int cw) {
        if (e.minVal() == null || e.maxVal() == null) return;
        double raw = e.minVal() + Math.max(0.0, Math.min(1.0, (mx - cx) / (double) cw)) * (e.maxVal() - e.minVal());
        Object cur = s.get(e.path());
        s.set(e.path(), (cur instanceof Integer) ? (int) Math.round(raw) : Math.round(raw * 100.0) / 100.0);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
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
        if (!sessions.isEmpty() && btn == 0) {
            ConfigSession s = sessions.get(activeTab);
            int leftW = Math.max(145, (int) (width * 0.26f));
            if (mx >= 16 && mx <= leftW - 6 && my >= 80 && my <= height - 38) {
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
                        if (mx >= width - 38 && mx <= width - 18) { s.resetEntry(e); return true; }
                        if (mx >= ctrlX && mx <= ctrlX + ctrlW) {
                            Object cur = s.get(e.path());
                            if (cur instanceof Boolean b) { s.set(e.path(), !b); return true; }
                            if (cur instanceof Enum<?> en) { Object[] c = en.getDeclaringClass().getEnumConstants(); s.set(e.path(), c[(en.ordinal() + 1) % c.length]); return true; }
                            if (cur instanceof Number && e.minVal() != null) { draggingSlider = e; applySlider(s, e, mx, ctrlX, ctrlW); return true; }
                            if (e.isHexColor() && minecraft != null) { minecraft.setScreen(new HexColorScreen(this, e.key(), String.valueOf(cur), h -> s.set(e.path(), h))); return true; }
                            if (cur instanceof List<?> l && minecraft != null) { minecraft.setScreen(new ListEditorScreen(this, e.key(), (List<String>) l, u -> s.set(e.path(), u))); return true; }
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame(); parallax.updateCursor(mouseX, mouseY, width, height);
        RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(8f), parallax.offsetY(8f));
        g.drawString(font, modTitle + " // Config", 16, 14, RoseGoldTheme.ACCENT_GOLD);
        List<FormattedCharSequence> tip = null;
        if (!sessions.isEmpty()) {
            ConfigSession s = sessions.get(activeTab); saveBtn.active = s.isDirty();
            String modId = s.modConfig().getModId();
            int leftW = Math.max(145, (int) (width * 0.26f));
            RoseGoldTheme.drawCard(g, 16, 56, leftW - 22, 18, searchBox != null && searchBox.isFocused() ? 1f : 0f, searchBox != null && searchBox.isFocused());
            float catScroll = anim.smooth("cat_scroll", targetCatScroll, 14f);
            g.enableScissor(14, 80, leftW - 4, height - 38);
            List<String> cats = getCategories(s);
            for (int i = 0; i < cats.size(); i++) {
                int cy = (int) (80 + i * 21 - catScroll);
                if (cy + 19 < 80 || cy > height - 38) continue;
                boolean act = cats.get(i).equals(selectedCategory);
                RoseGoldTheme.drawCard(g, 16, cy, leftW - 22, 19, act ? 1f : 0f, act);
                String catLabel = ConfigLabelFormatter.formatCategory(modId, cats.get(i));
                g.drawString(font, font.plainSubstrByWidth(catLabel, leftW - 34), 24, cy + 6, act ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_PRIMARY);
            }
            g.disableScissor();
            int rightX = leftW + 8, rightW = width - rightX - 16, ctrlW = 136, ctrlX = width - 44 - ctrlW;
            float scroll = anim.smooth("cfg_scroll", targetScroll, 14f);
            g.enableScissor(rightX - 2, 56, width - 14, height - 38);
            List<ConfigEntryData> vis = getVisible(s);
            for (int i = 0; i < vis.size(); i++) {
                ConfigEntryData e = vis.get(i); int y = (int) (56 + i * 32 - scroll);
                if (y + 28 < 56 || y > height - 38) continue;
                boolean hov = mouseY >= y && mouseY <= y + 28 && mouseX >= rightX && mouseX <= width - 16;
                boolean mod = s.isModified(e);
                RoseGoldTheme.drawCard(g, rightX, y, rightW, 28, anim.smooth("cfg_h_" + i, hov ? 1f : 0f, 12f), mod);
                String prettyKey = ConfigLabelFormatter.formatKey(modId, e.path(), e.key());
                RoseGoldTheme.drawFittedString(g, font, prettyKey, rightX + 10, y + 10, rightW - ctrlW - 44, mod ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_PRIMARY);
                ConfigRowHelper.renderControl(g, font, anim, s, e, ctrlX, y, ctrlW);
                RoseGoldTheme.drawCard(g, width - 38, y + 4, 20, 20, 0f, false);
                g.drawCenteredString(font, "R", width - 28, y + 10, mod ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
                if (hov && !e.comment().isEmpty()) tip = font.split(Component.literal(e.comment()), 240);
            }
            g.disableScissor();
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (tip != null) g.renderTooltip(font, tip, mouseX, mouseY);
    }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}
    private void rebuildCache() {
        if (sessions.isEmpty()) { cachedCategories = List.of(); cachedVisible = List.of(); return; }
        ConfigSession s = sessions.get(activeTab);
        cachedCategories = computeCategories(s);
        cachedVisible = computeVisible(s);
    }

    private List<String> getCategories(ConfigSession s) { return cachedCategories.isEmpty() ? computeCategories(s) : cachedCategories; }
    private List<ConfigEntryData> getVisible(ConfigSession s) { return cachedVisible; }

    private List<String> computeCategories(ConfigSession s) {
        Set<String> c = new LinkedHashSet<>();
        for (ConfigEntryData e : s.entries()) c.add(e.category());
        return new ArrayList<>(c);
    }

    private List<ConfigEntryData> computeVisible(ConfigSession s) {
        String q = searchBox != null ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        String modId = s.modConfig().getModId();
        return s.entries().stream()
            .filter(e -> !q.isEmpty() || selectedCategory == null || e.category().equals(selectedCategory))
            .filter(e -> q.isEmpty()
                || e.key().toLowerCase(Locale.ROOT).contains(q)
                || ConfigLabelFormatter.formatKey(modId, e.path(), e.key()).toLowerCase(Locale.ROOT).contains(q)
                || e.comment().toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private void applySlider(ConfigSession s, ConfigEntryData e, double mx, int cx, int cw) {
        if (e.minVal() == null || e.maxVal() == null) return;
        double raw = e.minVal() + Math.max(0.0, Math.min(1.0, (mx - cx) / (double) cw)) * (e.maxVal() - e.minVal());
        Object cur = s.get(e.path());
        s.set(e.path(), (cur instanceof Integer) ? (int) Math.round(raw) : Math.round(raw * 100.0) / 100.0);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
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
        if (!sessions.isEmpty() && btn == 0) {
            ConfigSession s = sessions.get(activeTab);
            int leftW = Math.max(145, (int) (width * 0.26f));
            if (mx >= 16 && mx <= leftW - 6 && my >= 80 && my <= height - 38) {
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
                        if (mx >= width - 38 && mx <= width - 18) { s.resetEntry(e); return true; }
                        if (mx >= ctrlX && mx <= ctrlX + ctrlW) {
                            Object cur = s.get(e.path());
                            if (cur instanceof Boolean b) { s.set(e.path(), !b); return true; }
                            if (cur instanceof Enum<?> en) { Object[] c = en.getDeclaringClass().getEnumConstants(); s.set(e.path(), c[(en.ordinal() + 1) % c.length]); return true; }
                            if (cur instanceof Number && e.minVal() != null) { draggingSlider = e; applySlider(s, e, mx, ctrlX, ctrlW); return true; }
                            if (e.isHexColor() && minecraft != null) { minecraft.setScreen(new HexColorScreen(this, e.key(), String.valueOf(cur), h -> s.set(e.path(), h))); return true; }
                            if (cur instanceof List<?> l && minecraft != null) { minecraft.setScreen(new ListEditorScreen(this, e.key(), (List<String>) l, u -> s.set(e.path(), u))); return true; }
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame(); parallax.updateCursor(mouseX, mouseY, width, height);
        RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(8f), parallax.offsetY(8f));
        g.drawString(font, modTitle + " // Config", 16, 14, RoseGoldTheme.ACCENT_GOLD);
        List<FormattedCharSequence> tip = null;
        if (!sessions.isEmpty()) {
            ConfigSession s = sessions.get(activeTab); saveBtn.active = s.isDirty();
            String modId = s.modConfig().getModId();
            int leftW = Math.max(145, (int) (width * 0.26f));
            RoseGoldTheme.drawCard(g, 16, 56, leftW - 22, 18, searchBox != null && searchBox.isFocused() ? 1f : 0f, searchBox != null && searchBox.isFocused());
            float catScroll = anim.smooth("cat_scroll", targetCatScroll, 14f);
            g.enableScissor(14, 80, leftW - 4, height - 38);
            List<String> cats = getCategories(s);
            for (int i = 0; i < cats.size(); i++) {
                int cy = (int) (80 + i * 21 - catScroll);
                if (cy + 19 < 80 || cy > height - 38) continue;
                boolean act = cats.get(i).equals(selectedCategory);
                RoseGoldTheme.drawCard(g, 16, cy, leftW - 22, 19, act ? 1f : 0f, act);
                String catLabel = ConfigLabelFormatter.formatCategory(modId, cats.get(i));
                g.drawString(font, font.plainSubstrByWidth(catLabel, leftW - 34), 24, cy + 6, act ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_PRIMARY);
            }
            g.disableScissor();
            int rightX = leftW + 8, rightW = width - rightX - 16, ctrlW = 136, ctrlX = width - 44 - ctrlW;
            float scroll = anim.smooth("cfg_scroll", targetScroll, 14f);
            g.enableScissor(rightX - 2, 56, width - 14, height - 38);
            List<ConfigEntryData> vis = getVisible(s);
            for (int i = 0; i < vis.size(); i++) {
                ConfigEntryData e = vis.get(i); int y = (int) (56 + i * 32 - scroll);
                if (y + 28 < 56 || y > height - 38) continue;
                boolean hov = mouseY >= y && mouseY <= y + 28 && mouseX >= rightX && mouseX <= width - 16;
                boolean mod = s.isModified(e);
                RoseGoldTheme.drawCard(g, rightX, y, rightW, 28, anim.smooth("cfg_h_" + i, hov ? 1f : 0f, 12f), mod);
                String prettyKey = ConfigLabelFormatter.formatKey(modId, e.path(), e.key());
                RoseGoldTheme.drawFittedString(g, font, prettyKey, rightX + 10, y + 10, rightW - ctrlW - 44, mod ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_PRIMARY);
                ConfigRowHelper.renderControl(g, font, anim, s, e, ctrlX, y, ctrlW);
                RoseGoldTheme.drawCard(g, width - 38, y + 4, 20, 20, 0f, false);
                g.drawCenteredString(font, "R", width - 28, y + 10, mod ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
                if (hov && !e.comment().isEmpty()) tip = font.split(Component.literal(e.comment()), 240);
            }
            g.disableScissor();
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (tip != null) g.renderTooltip(font, tip, mouseX, mouseY);
    }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}