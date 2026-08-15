package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official cyan flash and outward-flying ice fragments for shard impacts. */
@SideOnly(Side.CLIENT)
public final class IceShardEffects {

    public static final IceShardEffects INSTANCE = new IceShardEffects();

    private static final int ICE_VARIANTS = 8;
    private static final int FRAGMENT_COUNT = 10;
    private static final double SPREAD = 0.5;
    private static final IIcon[] ICE_ICONS = new IIcon[ICE_VARIANTS];

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) {
            return;
        }
        for (int variant = 0; variant < ICE_VARIANTS; variant++) {
            ICE_ICONS[variant] = event.map.registerIcon(UralteZauber.MODID + ":particle/ice_" + variant);
        }
    }

    public static void spawnImpact(World world, double x, double y, double z) {
        if (world == null || ICE_ICONS[0] == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.effectRenderer.addEffect(new EntityMagicFlashFX(world, x, y, z, 0.75F, 1, 1, 0.75F, 1, 1));
        for (int index = 0; index < FRAGMENT_COUNT; index++) {
            double offsetX = (world.rand.nextDouble() * 2 - 1) * SPREAD;
            double offsetY = (world.rand.nextDouble() * 2 - 1) * SPREAD;
            double offsetZ = (world.rand.nextDouble() * 2 - 1) * SPREAD;
            minecraft.effectRenderer.addEffect(
                new EntityMagicIceFX(
                    world,
                    x + offsetX,
                    y + offsetY,
                    z + offsetZ,
                    offsetX,
                    offsetY,
                    offsetZ,
                    20 + world.rand.nextInt(10),
                    randomIceIcon(world)));
        }
    }

    static IIcon randomIceIcon(World world) {
        return ICE_ICONS[world.rand.nextInt(ICE_VARIANTS)];
    }

    static boolean iceIconsReady() {
        return ICE_ICONS[0] != null;
    }

    private IceShardEffects() {}
}
