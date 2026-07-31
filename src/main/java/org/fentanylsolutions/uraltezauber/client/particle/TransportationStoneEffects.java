package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class TransportationStoneEffects {

    public static final TransportationStoneEffects INSTANCE = new TransportationStoneEffects();

    private IIcon pathIcon;

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() == 0) {
            pathIcon = event.map.registerIcon(UralteZauber.MODID + ":particle/path");
        }
    }

    public void spawnCirclePreview(World world, int centreX, int y, int centreZ) {
        if (world == null || pathIcon == null) {
            return;
        }
        for (int xOffset = -1; xOffset <= 1; xOffset++) {
            for (int zOffset = -1; zOffset <= 1; zOffset++) {
                if (xOffset == 0 && zOffset == 0) {
                    continue;
                }
                Minecraft.getMinecraft().effectRenderer.addEffect(
                    new EntityTransportationPathFX(
                        world,
                        centreX + xOffset + 0.5,
                        y + 0.1875,
                        centreZ + zOffset + 0.5,
                        pathIcon));
            }
        }
    }

    private TransportationStoneEffects() {}
}
