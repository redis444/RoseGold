package com.rosegold;

import com.rosegold.ui.screen.RoseGoldModsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(RoseGoldMod.MOD_ID)
public final class RoseGoldMod {
    public static final String MOD_ID = "rosegold";

    public RoseGoldMod() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            MinecraftForge.EVENT_BUS.register(this);
        }
    }

    @SubscribeEvent
    public void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen) && !(event.getScreen() instanceof PauseScreen)) return;
        for (GuiEventListener listener : event.getListenersList()) {
            if (listener instanceof Button btn && isModsButton(btn.getMessage())) {
                Button replacement = Button.builder(btn.getMessage(), b ->
                    Minecraft.getInstance().setScreen(new RoseGoldModsScreen(event.getScreen()))
                ).bounds(btn.getX(), btn.getY(), btn.getWidth(), btn.getHeight()).build();
                event.removeListener(btn);
                event.addListener(replacement);
                break;
            }
        }
    }

    private static boolean isModsButton(Component msg) {
        return msg.getContents() instanceof TranslatableContents tc && "fml.menu.mods".equals(tc.getKey());
    }
}