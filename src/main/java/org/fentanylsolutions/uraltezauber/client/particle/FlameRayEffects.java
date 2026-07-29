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
public final class FlameRayEffects {

    public static final FlameRayEffects INSTANCE = new FlameRayEffects();

    private static final int VARIANT_COUNT = 4;
    private static final int FRAME_COUNT = 8;
    private static final double PARTICLE_SPACING = 0.5;
    private static final double PARTICLE_JITTER = 0.1;
    private static final double PARTICLE_VELOCITY = 1;
    private static final IIcon[][] FLAME_ICONS = new IIcon[VARIANT_COUNT][FRAME_COUNT];

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) {
            return;
        }
        for (int variant = 0; variant < VARIANT_COUNT; variant++) {
            for (int frame = 0; frame < FRAME_COUNT; frame++) {
                FLAME_ICONS[variant][frame] = event.map
                    .registerIcon(UralteZauber.MODID + ":particle/flame_" + variant + "_" + frame);
            }
        }
    }

    public static void spawn(Vec3 origin, Vec3 direction, double distance) {
        if (FLAME_ICONS[0][0] == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }

        double velocityX = direction.xCoord * PARTICLE_VELOCITY;
        double velocityY = direction.yCoord * PARTICLE_VELOCITY;
        double velocityZ = direction.zCoord * PARTICLE_VELOCITY;
        for (double position = PARTICLE_SPACING; position <= distance; position += PARTICLE_SPACING) {
            double x = origin.xCoord + position * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            for (int particle = 0; particle < 2; particle++) {
                IIcon[] animation = FLAME_ICONS[world.rand.nextInt(VARIANT_COUNT)];
                minecraft.effectRenderer
                    .addEffect(new EntityMagicFlameFX(world, x, y, z, velocityX, velocityY, velocityZ, animation));
            }
        }
    }

    private FlameRayEffects() {}
}
