package com.rosegold.ui.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.rosegold.ui.anim.AnimationEngine;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class ParallaxCanvas {
    private final AnimationEngine anim;

    public ParallaxCanvas(AnimationEngine anim) {
        this.anim = anim;
    }

    public void updateCursor(int mouseX, int mouseY, int screenW, int screenH) {
        float nx = screenW > 0 ? ((mouseX / (float) screenW) - 0.5f) * 2.0f : 0f;
        float ny = screenH > 0 ? ((mouseY / (float) screenH) - 0.5f) * 2.0f : 0f;
        anim.smooth("parallax_x", Math.max(-1f, Math.min(1f, nx)), 6.5f);
        anim.smooth("parallax_y", Math.max(-1f, Math.min(1f, ny)), 6.5f);
    }

    public float offsetX(float strengthPx) {
        return -anim.get("parallax_x", 0f) * strengthPx;
    }

    public float offsetY(float strengthPx) {
        return -anim.get("parallax_y", 0f) * strengthPx;
    }

    public void renderLayer(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h, float strengthPx, float alpha) {
        g.pose().pushPose();
        g.pose().translate(offsetX(strengthPx), offsetY(strengthPx), 0f);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
        g.blit(texture, x, y, 0, 0, w, h, w, h);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        g.pose().popPose();
    }
}