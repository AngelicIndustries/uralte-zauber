package industries.angelic.uraltezauber.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.client.render.ProjectileScale;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.entity.EntityMagicMissile;
import industries.angelic.uraltezauber.common.spell.SpellIds;

@SideOnly(Side.CLIENT)
public final class MagicMissileEffects {

    public static final MagicMissileEffects INSTANCE = new MagicMissileEffects();

    private static final int SPARKLE_FRAME_COUNT = 11;
    private static final int LIGHTNING_VARIANTS = 8;
    private static final int LIGHTNING_FRAMES_PER_VARIANT = 4;
    private static final double SPARKLE_SPREAD = 0.03;
    private static final IIcon[] SPARKLE_ICONS = new IIcon[SPARKLE_FRAME_COUNT];
    private static final IIcon[] LIGHTNING_ICONS = new IIcon[LIGHTNING_VARIANTS * LIGHTNING_FRAMES_PER_VARIANT];
    private static final IIcon[][] LIGHTNING_ANIMATIONS = new IIcon[LIGHTNING_VARIANTS][LIGHTNING_FRAMES_PER_VARIANT];

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) {
            return;
        }
        for (int frame = 0; frame < SPARKLE_FRAME_COUNT; frame++) {
            SPARKLE_ICONS[frame] = event.map.registerIcon(UralteZauber.MODID + ":particle/sparkle_" + frame);
        }
        for (int variant = 0; variant < LIGHTNING_VARIANTS; variant++) {
            for (int frame = 0; frame < LIGHTNING_FRAMES_PER_VARIANT; frame++) {
                IIcon icon = event.map
                    .registerIcon(UralteZauber.MODID + ":particle/lightning_" + variant + "_" + frame);
                LIGHTNING_ICONS[variant * LIGHTNING_FRAMES_PER_VARIANT + frame] = icon;
                LIGHTNING_ANIMATIONS[variant][frame] = icon;
            }
        }
    }

    public static void spawnTrail(EntityMagicMissile missile) {
        if (SPARKLE_ICONS[0] == null) {
            return;
        }
        spawnSparkle(missile, missile.posX, missile.posY, missile.posZ);
        if (missile.ticksExisted > 1) {
            spawnSparkle(
                missile,
                missile.posX - missile.motionX / 2,
                missile.posY - missile.motionY / 2,
                missile.posZ - missile.motionZ / 2);
        }
    }

    public static void spawnImpact(EntityMagicMissile missile, MovingObjectPosition impact) {
        double x = missile.posX;
        double y = missile.posY;
        double z = missile.posZ;
        if (impact.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && impact.hitVec != null) {
            Vec3 hit = impact.hitVec;
            x = hit.xCoord + net.minecraft.util.Facing.offsetsXForSide[impact.sideHit] * 0.15;
            y = hit.yCoord + net.minecraft.util.Facing.offsetsYForSide[impact.sideHit] * 0.15;
            z = hit.zCoord + net.minecraft.util.Facing.offsetsZForSide[impact.sideHit] * 0.15;
        }
        // The flash goes from the spell's glow to its colour
        ReadySpellParticles.Palette palette = SpellColours.palette(SpellIds.MAGIC_MISSILE);
        Minecraft.getMinecraft().effectRenderer.addEffect(
            EntityMagicFlashFX.unlit(
                missile.worldObj,
                x,
                y,
                z,
                palette.fadeRed(),
                palette.fadeGreen(),
                palette.fadeBlue(),
                palette.red(),
                palette.green(),
                palette.blue(),
                .6F * ProjectileScale.of(missile)));
    }

    private static void spawnSparkle(EntityMagicMissile missile, double x, double y, double z) {
        Random random = missile.worldObj.rand;
        float size = ProjectileScale.of(missile);
        double particleX = x + (random.nextDouble() * 2 - 1) * SPARKLE_SPREAD * size;
        double particleY = y + (random.nextDouble() * 2 - 1) * SPARKLE_SPREAD * size;
        double particleZ = z + (random.nextDouble() * 2 - 1) * SPARKLE_SPREAD * size;
        // Each sparkle fades from the spell's glow to its colour
        ReadySpellParticles.Palette palette = SpellColours.palette(SpellIds.MAGIC_MISSILE);
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                missile.worldObj,
                particleX,
                particleY,
                particleZ,
                particleX - x,
                particleY - y,
                particleZ - z,
                20 + random.nextInt(10),
                SPARKLE_ICONS,
                palette.fadeRed(),
                palette.fadeGreen(),
                palette.fadeBlue(),
                palette.red(),
                palette.green(),
                palette.blue()).scale(size));
    }

    public static IIcon[] sparkleIcons() {
        return SPARKLE_ICONS;
    }

    static IIcon[] lightningIcons() {
        return LIGHTNING_ICONS;
    }

    /** Returns one frame from the same animated Spark artwork used by lightning spell particles. */
    public static IIcon lightningIcon(int variant, int frame) {
        int wrappedVariant = Math.floorMod(variant, LIGHTNING_VARIANTS);
        int clampedFrame = Math.max(0, Math.min(frame, LIGHTNING_FRAMES_PER_VARIANT - 1));
        return LIGHTNING_ANIMATIONS[wrappedVariant][clampedFrame];
    }

    static IIcon[] randomLightningAnimation(Random random) {
        return LIGHTNING_ANIMATIONS[random.nextInt(LIGHTNING_VARIANTS)];
    }

    private MagicMissileEffects() {}
}
