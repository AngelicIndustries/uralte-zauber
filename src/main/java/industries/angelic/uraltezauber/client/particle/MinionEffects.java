package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.entity.EntityIceWraith;
import industries.angelic.uraltezauber.common.entity.EntityLightningWraith;
import industries.angelic.uraltezauber.common.entity.EntitySnowGolemMinion;
import industries.angelic.uraltezauber.common.entity.EntitySpiderMinion;
import industries.angelic.uraltezauber.common.entity.EntitySpiritHorse;
import industries.angelic.uraltezauber.common.entity.EntitySpiritWolf;
import industries.angelic.uraltezauber.common.spell.SpellIds;

@SideOnly(Side.CLIENT)
public final class MinionEffects {

    private static final int FANCY_TRANSITION_FRAGMENTS_PER_TICK = 3;
    private static final int FAST_TRANSITION_FRAGMENTS_PER_TICK = 2;
    private static final int FANCY_TRANSITION_BURST_FRAGMENTS = 28;
    private static final int FAST_TRANSITION_BURST_FRAGMENTS = 16;

    public static void spawnAmbient(EntityLivingBase minion) {
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        World world = minion.worldObj;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                minion.posX + world.rand.nextFloat() - 0.5,
                minion.boundingBox.minY + world.rand.nextFloat() * minion.height,
                minion.posZ + world.rand.nextFloat() - 0.5,
                0,
                0.01,
                0,
                16 + world.rand.nextInt(8),
                MagicMissileEffects.sparkleIcons(),
                0.1F,
                0,
                0,
                0.02F,
                0,
                0).scale(0.45F));
    }

    public static void spawnSnowAmbient(EntityLivingBase minion) {
        World world = minion.worldObj;
        double x = minion.posX + (world.rand.nextDouble() - 0.5) * minion.width;
        double y = minion.boundingBox.minY + world.rand.nextDouble() * minion.height;
        double z = minion.posZ + (world.rand.nextDouble() - 0.5) * minion.width;
        world.spawnParticle("snowshovel", x, y, z, 0, 0.015, 0);
    }

    public static void spawnIceWraithAmbient(EntityIceWraith wraith) {
        World world = wraith.worldObj;
        for (int index = 0; index < 2; index++) {
            world.spawnParticle(
                "cloud",
                wraith.posX + (world.rand.nextDouble() - 0.5) * wraith.width,
                wraith.boundingBox.minY + world.rand.nextDouble() * wraith.height,
                wraith.posZ + (world.rand.nextDouble() - 0.5) * wraith.width,
                0,
                0,
                0);
        }
    }

    public static void spawnIceWraithTransition(EntityIceWraith wraith) {
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (sparkleIcons[0] == null) {
            return;
        }
        World world = wraith.worldObj;
        for (int index = 0; index < 15; index++) {
            float brightness = 0.5F + world.rand.nextFloat() * 0.5F;
            double x = wraith.posX + (world.rand.nextDouble() - 0.5) * wraith.width;
            double y = wraith.boundingBox.minY + world.rand.nextDouble() * wraith.height;
            double z = wraith.posZ + (world.rand.nextDouble() - 0.5) * wraith.width;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0.05,
                    0,
                    20 + world.rand.nextInt(10),
                    sparkleIcons,
                    brightness,
                    Math.min(1, brightness + 0.1F),
                    1,
                    brightness,
                    Math.min(1, brightness + 0.1F),
                    1));
        }
    }

    public static void spawnLightningWraithAmbient(EntityLightningWraith wraith) {
        World world = wraith.worldObj;
        for (int index = 0; index < 2; index++) {
            world.spawnParticle(
                "largesmoke",
                wraith.posX + (world.rand.nextDouble() - 0.5) * wraith.width,
                wraith.boundingBox.minY + world.rand.nextDouble() * wraith.height,
                wraith.posZ + (world.rand.nextDouble() - 0.5) * wraith.width,
                0,
                0,
                0);
        }
        IIcon[] animation = MagicMissileEffects.randomLightningAnimation(world.rand);
        if (animation[0] != null) {
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkFX(
                    world,
                    wraith.posX + world.rand.nextDouble() - 0.5,
                    wraith.boundingBox.minY + world.rand.nextDouble() * wraith.height,
                    wraith.posZ + world.rand.nextDouble() - 0.5,
                    animation));
        }
    }

    public static void spawnLightningWraithTransition(EntityLightningWraith wraith) {
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (sparkleIcons[0] == null) {
            return;
        }
        World world = wraith.worldObj;
        float[] colour = SpellColours.colour(SpellIds.SUMMON_LIGHTNING_WRAITH),
            glow = SpellColours.glow(SpellIds.SUMMON_LIGHTNING_WRAITH);
        for (int index = 0; index < 15; index++) {
            // Each sparkle somewhere from the colour to the glow
            float brightness = world.rand.nextFloat();
            float red = colour[0] + (glow[0] - colour[0]) * brightness;
            float green = colour[1] + (glow[1] - colour[1]) * brightness;
            float blue = colour[2] + (glow[2] - colour[2]) * brightness;
            double x = wraith.posX + (world.rand.nextDouble() - 0.5) * wraith.width;
            double y = wraith.boundingBox.minY + world.rand.nextDouble() * wraith.height;
            double z = wraith.posZ + (world.rand.nextDouble() - 0.5) * wraith.width;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0.05,
                    0,
                    20 + world.rand.nextInt(10),
                    sparkleIcons,
                    red,
                    green,
                    blue,
                    red,
                    green,
                    blue));
        }
    }

    public static void spawnSpiritWolfAppearance(EntitySpiritWolf wolf) {
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (sparkleIcons[0] == null) {
            return;
        }
        World world = wolf.worldObj;
        for (int index = 0; index < 15; index++) {
            double x = wolf.posX + (world.rand.nextFloat() - 0.5) * wolf.width;
            double y = wolf.posY + wolf.height * world.rand.nextFloat() + 0.2;
            double z = wolf.posZ + (world.rand.nextFloat() - 0.5) * wolf.width;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    48 + world.rand.nextInt(13),
                    sparkleIcons,
                    0.8F,
                    0.8F,
                    1,
                    0.8F,
                    0.8F,
                    1));
        }
    }

    public static void spawnSpiritWolfAmbient(EntitySpiritWolf wolf) {
        World world = wolf.worldObj;
        double x = wolf.posX + (world.rand.nextFloat() - 0.5) * wolf.width;
        double y = wolf.posY + wolf.height * world.rand.nextFloat() + 0.2;
        double z = wolf.posZ + (world.rand.nextFloat() - 0.5) * wolf.width;
        Minecraft.getMinecraft().effectRenderer.addEffect(new EntitySpiritDustFX(world, x, y, z));
    }

    public static void spawnSpiritHorseAppearance(EntitySpiritHorse horse) {
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        if (sparkleIcons[0] == null) {
            return;
        }
        World world = horse.worldObj;
        for (int index = 0; index < 15; index++) {
            double x = horse.posX + (world.rand.nextFloat() - 0.5) * horse.width;
            double y = horse.posY + horse.height * world.rand.nextFloat() + 0.2;
            double z = horse.posZ + (world.rand.nextFloat() - 0.5) * horse.width;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    48 + world.rand.nextInt(13),
                    sparkleIcons,
                    0.8F,
                    0.8F,
                    1,
                    0.8F,
                    0.8F,
                    1));
        }
    }

    public static void spawnSpiritHorseAmbient(EntitySpiritHorse horse) {
        World world = horse.worldObj;
        double x = horse.posX + (world.rand.nextFloat() - 0.5) * horse.width;
        double y = horse.posY + horse.height * world.rand.nextFloat() + 0.2;
        double z = horse.posZ + (world.rand.nextFloat() - 0.5) * horse.width;
        Minecraft.getMinecraft().effectRenderer.addEffect(new EntitySpiritDustFX(world, x, y, z));
    }

    public static void spawnSpiderTransition(EntitySpiderMinion minion) {
        World world = minion.worldObj;
        for (int index = 0; index < 15; index++) {
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityDarkMagicFX(
                    world,
                    minion.posX + world.rand.nextFloat(),
                    minion.posY + world.rand.nextFloat(),
                    minion.posZ + world.rand.nextFloat(),
                    0.1F,
                    0.2F,
                    0));
        }
    }

    public static void spawnSpiderAmbient(EntitySpiderMinion minion) {
        World world = minion.worldObj;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityDarkMagicFX(
                world,
                minion.posX,
                minion.posY + world.rand.nextDouble() * 1.5,
                minion.posZ,
                0.1F,
                0,
                0));
    }

    public static void spawnSnowTransitionParticle(EntitySnowGolemMinion minion) {
        World world = minion.worldObj;
        boolean arrival = minion.ticksExisted <= EntitySnowGolemMinion.TRANSITION_TICKS
            && minion.getRemainingLifetimeTicks() > EntitySnowGolemMinion.TRANSITION_TICKS;
        int fragmentCount = Minecraft.isFancyGraphicsEnabled() ? FANCY_TRANSITION_FRAGMENTS_PER_TICK
            : FAST_TRANSITION_FRAGMENTS_PER_TICK;
        for (int index = 0; index < fragmentCount; index++) {
            Minecraft.getMinecraft().effectRenderer.addEffect(new EntitySnowGolemFragmentFX(minion, arrival));
        }
        double angle = world.rand.nextDouble() * Math.PI * 2;
        double radius = 0.2 + world.rand.nextDouble() * 0.35;
        double x = minion.posX + Math.cos(angle) * radius;
        double y = minion.boundingBox.minY + world.rand.nextDouble() * minion.height;
        double z = minion.posZ + Math.sin(angle) * radius;
        world.spawnParticle("snowshovel", x, y, z, Math.cos(angle) * 0.015, 0.025, Math.sin(angle) * 0.015);
    }

    public static void spawnSnowTransition(EntitySnowGolemMinion minion, boolean arrival) {
        World world = minion.worldObj;
        int fragmentCount = Minecraft.isFancyGraphicsEnabled() ? FANCY_TRANSITION_BURST_FRAGMENTS
            : FAST_TRANSITION_BURST_FRAGMENTS;
        for (int index = 0; index < fragmentCount; index++) {
            Minecraft.getMinecraft().effectRenderer.addEffect(new EntitySnowGolemFragmentFX(minion, arrival));
        }
        for (int index = 0; index < 16; index++) {
            double angle = world.rand.nextDouble() * Math.PI * 2;
            double radius = world.rand.nextDouble() * 0.55;
            double x = minion.posX + Math.cos(angle) * radius;
            double y = minion.boundingBox.minY + world.rand.nextDouble() * minion.height;
            double z = minion.posZ + Math.sin(angle) * radius;
            double speed = arrival ? 0.015 : 0.04;
            double velocityX = Math.cos(angle) * speed;
            double velocityY = arrival ? 0.035 + world.rand.nextDouble() * 0.025
                : 0.02 + world.rand.nextDouble() * 0.06;
            double velocityZ = Math.sin(angle) * speed;
            world.spawnParticle("snowshovel", x, y, z, velocityX, velocityY, velocityZ);
            if (MagicMissileEffects.sparkleIcons()[0] != null && index % 2 == 0) {
                Minecraft.getMinecraft().effectRenderer.addEffect(
                    new EntityMagicSparkleFX(
                        world,
                        x,
                        y,
                        z,
                        velocityX,
                        velocityY,
                        velocityZ,
                        12 + world.rand.nextInt(8),
                        MagicMissileEffects.sparkleIcons(),
                        0.75F,
                        0.9F,
                        1,
                        1,
                        1,
                        1).scale(0.55F));
            }
        }
    }

    private MinionEffects() {}
}
