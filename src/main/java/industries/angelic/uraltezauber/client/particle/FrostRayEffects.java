package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.entity.EntityFrostSigil;

/** Official half-block Frost Ray particle stream using Redux sprites. */
@SideOnly(Side.CLIENT)
public final class FrostRayEffects {

    public static final FrostRayEffects INSTANCE = new FrostRayEffects();

    private static final int SNOW_VARIANTS = 4;
    private static final double PARTICLE_SPACING = 0.5;
    private static final double PARTICLE_JITTER = 0.1;
    private static final double PARTICLE_VELOCITY = 1;
    private static final IIcon[] SNOW_ICONS = new IIcon[SNOW_VARIANTS];
    private static final double SIGIL_PARTICLE_HEIGHT = 0.22;
    private static final double SIGIL_PARTICLE_RISE_SPEED = 0.003;
    private static final int SIGIL_PARTICLE_MIN_LIFETIME = 28;
    private static final int SIGIL_PARTICLE_LIFETIME_VARIATION = 13;

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) {
            return;
        }
        for (int variant = 0; variant < SNOW_VARIANTS; variant++) {
            SNOW_ICONS[variant] = event.map.registerIcon(UralteZauber.MODID + ":particle/snow_" + variant);
        }
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        EntityLivingBase entity = event.entityLiving;
        PotionEffect frost = ModPotions.frost == null ? null : entity.getActivePotionEffect(ModPotions.frost);
        if (!entity.worldObj.isRemote || frost == null || frost.getDuration() <= 0 || SNOW_ICONS[0] == null) {
            return;
        }
        World world = entity.worldObj;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSnowFX(
                world,
                entity.posX + (world.rand.nextDouble() - 0.5) * entity.width,
                entity.posY + world.rand.nextDouble() * entity.height,
                entity.posZ + (world.rand.nextDouble() - 0.5) * entity.width,
                0,
                -0.02,
                0,
                15 + world.rand.nextInt(5),
                randomSnowIcon(world)));
    }

    public static void spawn(Vec3 origin, Vec3 direction, double distance, float scale) {
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (SNOW_ICONS[0] == null || sparkleIcons[0] == null) {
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
                + PARTICLE_JITTER * scale * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + position * direction.yCoord
                + PARTICLE_JITTER * scale * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + position * direction.zCoord
                + PARTICLE_JITTER * scale * (world.rand.nextDouble() * 2 - 1);
            int sparkleLifetime = 8 + world.rand.nextInt(12);
            float brightness = world.rand.nextFloat();
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    velocityX,
                    velocityY,
                    velocityZ,
                    sparkleLifetime,
                    sparkleIcons,
                    0.4F + 0.6F * brightness,
                    0.6F + 0.4F * brightness,
                    1,
                    0.4F + 0.6F * brightness,
                    0.6F + 0.4F * brightness,
                    1).scale(scale)
                        .collideWithBlocks());
            minecraft.effectRenderer.addEffect(
                new EntityMagicSnowFX(
                    world,
                    x,
                    y,
                    z,
                    velocityX,
                    velocityY,
                    velocityZ,
                    8 + world.rand.nextInt(12),
                    SNOW_ICONS[world.rand.nextInt(SNOW_VARIANTS)]));
        }
    }

    public static void spawnSigilAmbient(EntityFrostSigil sigil) {
        if (SNOW_ICONS[0] == null) {
            return;
        }
        World world = sigil.worldObj;
        double radius = (0.5 + world.rand.nextDouble() * 0.3) * sigil.getEffectRadius();
        double angle = world.rand.nextDouble() * Math.PI * 2;
        EntityMagicSnowFX particle = new EntityMagicSnowFX(
            world,
            sigil.posX + radius * Math.cos(angle),
            sigil.posY + SIGIL_PARTICLE_HEIGHT,
            sigil.posZ + radius * Math.sin(angle),
            0,
            SIGIL_PARTICLE_RISE_SPEED,
            0,
            SIGIL_PARTICLE_MIN_LIFETIME + world.rand.nextInt(SIGIL_PARTICLE_LIFETIME_VARIATION),
            SNOW_ICONS[world.rand.nextInt(SNOW_VARIANTS)]);
        particle.noClip = true;
        Minecraft.getMinecraft().effectRenderer.addEffect(particle);
    }

    static IIcon randomSnowIcon(World world) {
        return SNOW_ICONS[0] == null ? null : SNOW_ICONS[world.rand.nextInt(SNOW_VARIANTS)];
    }

    static int snowVariantCount() {
        return SNOW_VARIANTS;
    }

    static IIcon snowIcon(int variant) {
        return SNOW_ICONS[Math.floorMod(variant, SNOW_VARIANTS)];
    }

    private FrostRayEffects() {}
}
