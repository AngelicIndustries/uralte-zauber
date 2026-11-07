package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Vanilla death-screen button; the client only displays server-computed eligibility. */
public final class AmuletResurrectionGui {

    private static int remaining = -1;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new AmuletResurrectionGui());
    }

    public static void status(int entityId, int ticks) {
        var player = Minecraft.getMinecraft().thePlayer;
        remaining = player != null && !player.isEntityAlive() && player.getEntityId() == entityId ? ticks : -1;
    }

    @SubscribeEvent
    public void initScreen(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.gui instanceof GuiGameOver)) return;
        remaining = -1;
        event.buttonList.add(new ResurrectButton(event.gui.width / 2 - 100, event.gui.height / 4 + 120));
    }

    @SubscribeEvent
    public void clicked(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.gui instanceof GuiGameOver && event.button instanceof ResurrectButton && remaining == 0) {
            event.setCanceled(true);
            UralteZauberNetwork.requestSelfResurrection();
            event.button.enabled = false;
        }
    }

    private static final class ResurrectButton extends GuiButton {

        private ResurrectButton(int x, int y) {
            super(20967, x, y, "");
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY) {
            visible = remaining >= 0;
            enabled = remaining == 0;
            displayString = remaining == 0 ? I18n.format("spell.uraltezauber.resurrection.button_ready")
                : I18n.format("spell.uraltezauber.resurrection.button_wait", ((long) remaining + 19) / 20);
            super.drawButton(minecraft, mouseX, mouseY);
        }
    }
}
