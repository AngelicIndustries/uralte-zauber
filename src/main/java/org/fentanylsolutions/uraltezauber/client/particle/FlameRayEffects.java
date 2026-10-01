package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;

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
        spawn(origin, direction, distance, false);
    }

    public static void spawnBreath(Vec3 origin, Vec3 direction, double distance) {
        spawn(origin, direction, distance, true);
    }

    private static void spawn(Vec3 origin, Vec3 direction, double distance, boolean breath) {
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
        double spacing = breath ? 0.25 : PARTICLE_SPACING;
        double jitter = breath ? 0.3 : PARTICLE_JITTER;
        for (double position = spacing; position <= distance; position += spacing) {
            double x = origin.xCoord + position * direction.xCoord + jitter * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord + jitter * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord + jitter * (world.rand.nextDouble() * 2 - 1);
            for (int particle = 0; particle < 2; particle++) {
                IIcon[] animation = FLAME_ICONS[world.rand.nextInt(VARIANT_COUNT)];
                minecraft.effectRenderer.addEffect(
                    new EntityMagicFlameFX(
                        world,
                        x,
                        y,
                        z,
                        velocityX,
                        velocityY,
                        velocityZ,
                        animation,
                        12 + world.rand.nextInt(4),
                        breath ? 2 + world.rand.nextFloat() : 1,
                        false));
            }
        }
    }

    public static void spawnFireballTrail(EntityMagicFireball fireball) {
        if (FLAME_ICONS[0][0] == null || fireball.worldObj == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        for (int particle = 0; particle < 5; particle++) {
            spawnFireballParticle(minecraft, fireball, 0.5);
            if (fireball.ticksExisted > 1) {
                spawnFireballParticle(minecraft, fireball, 1);
            }
        }
    }

    public static void spawnFireballFluidReaction(EntityMagicFireball fireball) {
        World world = fireball.worldObj;
        if (world == null) {
            return;
        }
        int steamCount = Math.max(12, Math.round(20 * fireball.width));
        int bubbleCount = Math.max(8, Math.round(12 * fireball.width));
        double centreY = fireball.posY + fireball.height / 2;
        for (int index = 0; index < steamCount; index++) {
            double x = fireball.posX + (world.rand.nextDouble() - 0.5) * fireball.width * 1.5;
            double y = centreY + (world.rand.nextDouble() - 0.5) * fireball.height;
            double z = fireball.posZ + (world.rand.nextDouble() - 0.5) * fireball.width * 1.5;
            world.spawnParticle(
                index % 3 == 0 ? "largesmoke" : "cloud",
                x,
                y,
                z,
                (world.rand.nextDouble() - 0.5) * 0.08 - fireball.motionX * 0.05,
                0.08 + world.rand.nextDouble() * 0.12,
                (world.rand.nextDouble() - 0.5) * 0.08 - fireball.motionZ * 0.05);
        }
        for (int index = 0; index < bubbleCount; index++) {
            world.spawnParticle(
                "bubble",
                fireball.posX + (world.rand.nextDouble() - 0.5) * fireball.width,
                fireball.posY + world.rand.nextDouble() * fireball.height,
                fireball.posZ + (world.rand.nextDouble() - 0.5) * fireball.width,
                fireball.motionX * 0.15,
                0.05 + world.rand.nextDouble() * 0.08,
                fireball.motionZ * 0.15);
        }
    }

    static IIcon[] randomFlameAnimation(World world) {
        return FLAME_ICONS[0][0] == null ? null : FLAME_ICONS[world.rand.nextInt(VARIANT_COUNT)];
    }

    static int flameVariantCount() {
        return VARIANT_COUNT;
    }

    static int flameFrameCount() {
        return FRAME_COUNT;
    }

    static IIcon flameIcon(int variant, int frame) {
        return FLAME_ICONS[Math.floorMod(variant, VARIANT_COUNT)][Math.floorMod(frame, FRAME_COUNT)];
    }

    private static void spawnFireballParticle(Minecraft minecraft, EntityMagicFireball fireball, double motionOffset) {
        World world = fireball.worldObj;
        double dx = (world.rand.nextDouble() - 0.5) * fireball.width;
        double dy = (world.rand.nextDouble() - 0.5) * fireball.height + fireball.height / 2 - 0.1;
        double dz = (world.rand.nextDouble() - 0.5) * fireball.width;
        IIcon[] animation = FLAME_ICONS[world.rand.nextInt(VARIANT_COUNT)];
        minecraft.effectRenderer.addEffect(
            new EntityMagicFlameFX(
                world,
                fireball.posX + dx - fireball.motionX * motionOffset,
                fireball.posY + dy,
                fireball.posZ + dz - fireball.motionZ * motionOffset,
                -0.06 * dx,
                -0.06 * dy,
                -0.06 * dz,
                animation,
                10,
                fireball.width * 2,
                true));
    }

    private FlameRayEffects() {}
}
