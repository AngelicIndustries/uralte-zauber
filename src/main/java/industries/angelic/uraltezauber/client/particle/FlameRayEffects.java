package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.client.render.ProjectileScale;
import industries.angelic.uraltezauber.common.entity.EntityMagicFireball;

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

    public static void spawn(Vec3 origin, Vec3 direction, double distance, float scale) {
        spawn(origin, direction, distance, scale, false);
    }

    public static void spawnBreath(Vec3 origin, Vec3 direction, double distance, float scale) {
        spawn(origin, direction, distance, scale, true);
    }

    private static void spawn(Vec3 origin, Vec3 direction, double distance, float scale, boolean breath) {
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
        // Keep the tip visible. The plume opens out over the first few blocks, with a hot core and ragged edges.
        double spacing = Math.max(breath ? 0.25 : PARTICLE_SPACING, distance / 72);
        for (double position = spacing; position <= distance; position += spacing) {
            float spread = (float) Math.min(1, position / (breath ? 5 : 2));
            float width = 1 + (scale - 1) * spread;
            for (int particle = 0; particle < 2; particle++) {
                double jitter = (breath ? 0.08 + 0.28 * spread : PARTICLE_JITTER) * width * (particle == 0 ? .32 : 1);
                double x = origin.xCoord + position * direction.xCoord + jitter * (world.rand.nextDouble() * 2 - 1);
                double y = origin.yCoord + position * direction.yCoord + jitter * (world.rand.nextDouble() * 2 - 1);
                double z = origin.zCoord + position * direction.zCoord + jitter * (world.rand.nextDouble() * 2 - 1);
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
                        width * (breath ? 1 + spread + world.rand.nextFloat() : 1),
                        false));
            }
        }
    }

    public static void spawnFireballTrail(EntityMagicFireball fireball) {
        if (FLAME_ICONS[0][0] == null || fireball.worldObj == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        float size = ProjectileScale.of(fireball);
        int samples = Math.round(7 + 4 * size);
        for (int particle = 0; particle < samples; particle++) {
            float behind = (particle + fireball.worldObj.rand.nextFloat()) / samples;
            spawnFireballParticle(minecraft, fireball, behind, size);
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

    private static void spawnFireballParticle(Minecraft minecraft, EntityMagicFireball fireball, double motionOffset,
        float scale) {
        World world = fireball.worldObj;
        double x = fireball.posX - fireball.motionX * motionOffset;
        double y = fireball.posY + .35 * fireball.width * scale - fireball.motionY * motionOffset;
        double z = fireball.posZ - fireball.motionZ * motionOffset;
        double width = fireball.width * scale * (1 - .45 * motionOffset);
        // A fast shot leaves fire behind it, including at the caster's eyes on the first tick.
        if (minecraft.gameSettings.thirdPersonView == 0 && minecraft.renderViewEntity != null) {
            double distance = minecraft.renderViewEntity.getDistance(x, y, z);
            if (distance <= 1) return;
            width *= Math.min(1, (distance - 1) / 3);
        }
        double dx = (world.rand.nextDouble() - 0.5) * width;
        double dy = (world.rand.nextDouble() - 0.5) * width;
        double dz = (world.rand.nextDouble() - 0.5) * width;
        IIcon[] animation = FLAME_ICONS[world.rand.nextInt(VARIANT_COUNT)];
        minecraft.effectRenderer.addEffect(
            new EntityMagicFlameFX(
                world,
                x + dx,
                y + dy,
                z + dz,
                -0.06 * dx,
                -0.06 * dy,
                -0.06 * dz,
                animation,
                10,
                (float) width * 2,
                true));
    }

    private FlameRayEffects() {}
}
