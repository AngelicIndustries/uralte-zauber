package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class SnareEffects {

    public static final SnareEffects INSTANCE = new SnareEffects();

    private static final IIcon[] LEAF_ICONS = new IIcon[16];
    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) {
            return;
        }
        for (int frame = 0; frame < LEAF_ICONS.length; frame++) {
            LEAF_ICONS[frame] = event.map.registerIcon(UralteZauber.MODID + ":particle/leaf_" + frame);
        }
    }

    static void spawn(Vec3 origin, Vec3 direction, double distance) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || LEAF_ICONS[0] == null || MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            float brightness = world.rand.nextFloat() * 0.25F;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    20 + world.rand.nextInt(8),
                    MagicMissileEffects.sparkleIcons(),
                    brightness,
                    brightness + 0.1F,
                    0,
                    brightness,
                    brightness + 0.1F,
                    0));
            minecraft.effectRenderer
                .addEffect(new EntityMagicLeafFX(world, x, y, z, 40 + world.rand.nextInt(10), LEAF_ICONS));
        }
    }

    public static void spawnDartLeaf(double x, double y, double z, int lifetime) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world != null && LEAF_ICONS[0] != null) {
            IIcon icon = LEAF_ICONS[world.rand.nextInt(LEAF_ICONS.length)];
            minecraft.effectRenderer.addEffect(new EntityDartLeafFX(world, x, y, z, lifetime, icon));
        }
    }

    private SnareEffects() {}
}
