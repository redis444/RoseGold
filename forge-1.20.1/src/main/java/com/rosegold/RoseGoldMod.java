package com.rosegold;

import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.screen.RoseGoldModsScreen;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(RoseGoldMod.MOD_ID)
public final class RoseGoldMod {
    public static final String MOD_ID = "rosegold";
    private final AnimationEngine menuAnim = new AnimationEngine();

    public RoseGoldMod() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MinecraftForge.EVENT_BUS.register(this);
        }
    }

    @SubscribeEvent
    public void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof TitleScreen) && !(screen instanceof PauseScreen)) return;

        int btnW = 84;
        int btnH = 20;
        int x = screen.width - btnW - 10;
        int y = 10;

        RoseButton hubBtn = new RoseButton(menuAnim, "hub_open", x, y, btnW, btnH,
            Component.literal("RoseGold"), true,
            b -> Minecraft.getInstance().setScreen(new RoseGoldModsScreen(screen))
        );
        event.addListener(hubBtn);
    }

    @SubscribeEvent
    public void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof TitleScreen || event.getScreen() instanceof PauseScreen) {
            menuAnim.beginFrame();
        }
    }
}