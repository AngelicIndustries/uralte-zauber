package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.common.entity.EntityIceball;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class UtilitySpellEffects {

    public static void dragonTrail(net.minecraft.entity.Entity fireball) {
        var world = fireball.worldObj;
        for (int i = 0; i < 2; i++) {
            var dust = new EntityDarkMagicFX(
                world,
                fireball.posX + (world.rand.nextDouble() - .5) * .6,
                fireball.posY + .5,
                fireball.posZ + (world.rand.nextDouble() - .5) * .6,
                .75F,
                0,
                .9F).scale(1.5F);
            dust.motionX = -fireball.motionX * .04;
            dust.motionY = .01;
            dust.motionZ = -fireball.motionZ * .04;
            Minecraft.getMinecraft().effectRenderer.addEffect(dust);
        }
    }

    public static void shulkerTrail(net.minecraft.entity.Entity bullet) {
        var icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                bullet.worldObj,
                bullet.posX,
                bullet.posY,
                bullet.posZ,
                0,
                0,
                0,
                12,
                icons,
                1,
                .9F,
                1,
                .7F,
                .5F,
                .8F));
    }

    public static void paralysis(EntityLivingBase living) {
        var world = living.worldObj;
        if (world.rand.nextInt(3) == 0 && MagicMissileEffects.lightningIcons()[0] != null)
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkFX(
                    world,
                    living.posX + (world.rand.nextDouble() - .5) * living.width,
                    living.boundingBox.minY + world.rand.nextDouble() * living.height,
                    living.posZ + (world.rand.nextDouble() - .5) * living.width,
                    MagicMissileEffects.randomLightningAnimation(world.rand)));
    }

    public static void frostStep(EntityLivingBase living) {
        var random = living.worldObj.rand;
        if (random.nextInt(3) == 0) snow(
            living.posX + (random.nextDouble() - .5) * living.width,
            living.boundingBox.minY + .05 + random.nextDouble() * .2,
            living.posZ + (random.nextDouble() - .5) * living.width,
            0,
            .01,
            0,
            15 + random.nextInt(5));
    }

    public static void charge(EntityLivingBase player) {
        var mc = Minecraft.getMinecraft();
        var world = player.worldObj;
        if (MagicMissileEffects.lightningIcons()[0] != null) for (int i = 0; i < 5; i++) mc.effectRenderer.addEffect(
            new EntityMagicSparkFX(
                world,
                player.posX + (world.rand.nextDouble() - 0.5) * player.width,
                player.boundingBox.minY + world.rand.nextDouble() * player.height,
                player.posZ + (world.rand.nextDouble() - 0.5) * player.width,
                MagicMissileEffects.randomLightningAnimation(world.rand)));
        world.spawnParticle(
            "largeexplode",
            player.posX + player.motionX,
            player.boundingBox.minY + player.height / 2,
            player.posZ + player.motionZ,
            0,
            0,
            0);
    }

    public static boolean buff(ResourceLocation id, EntityLivingBase living) {
        if (id.equals(SpellIds.FANGS)) {
            var world = living.worldObj;
            for (int i = 0; i < 12; i++) Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityDarkMagicFX(
                    world,
                    living.posX + (world.rand.nextDouble() - .5),
                    living.boundingBox.minY + living.getEyeHeight() + (world.rand.nextDouble() - .5),
                    living.posZ + (world.rand.nextDouble() - .5),
                    .4F,
                    .3F,
                    .35F));
            return true;
        }
        if (id.equals(SpellIds.MUFFLE) || id.equals(SpellIds.FROST_STEP))
            BuffSpellEffects.spawn(living, 10, 0.3F, 0.4F, 0.8F);
        else if (id.equals(SpellIds.WARD) || id.equals(SpellIds.GREATER_WARD))
            BuffSpellEffects.spawn(living, 10, 0.75F, 0.6F, 0.8F);
        else if (id.equals(SpellIds.SATIETY)) BuffSpellEffects.spawn(living, 10, 1, .7F, .3F);
        else if (id.equals(SpellIds.SLOW_TIME)) BuffSpellEffects.spawn(living, 10, .2F, .8F, .8F);
        else if (id.equals(SpellIds.MIRAGE)) BuffSpellEffects.spawn(living, 10, .64F, .47F, .9F);
        else if (id.equals(SpellIds.REVERSAL)) BuffSpellEffects.spawn(living, 10, 1, 1, 0.2F);
        else if (id.equals(SpellIds.REMOVE_CURSE)) BuffSpellEffects.spawn(living, 20, 1, 1, .3F);
        else if (id.equals(SpellIds.EVADE))
            LeapEffects.spawn(living.worldObj, living.posX, living.boundingBox.minY, living.posZ);
        else return false;
        return true;
    }

    public static boolean ray(ResourceLocation id, Vec3 origin, Vec3 direction, double distance) {
        if (id.equals(SpellIds.WITHERING_TOTEM) || id.equals(SpellIds.RADIANT_TOTEM)) {
            var world = Minecraft.getMinecraft().theWorld;
            if (world != null) {
                boolean radiant = id.equals(SpellIds.RADIANT_TOTEM);
                Vec3 end = origin
                    .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
                Minecraft.getMinecraft().effectRenderer.addEffect(
                    new EntitySpellBeamFX(
                        world,
                        origin,
                        end,
                        6,
                        .055,
                        radiant ? 1 : .3F,
                        radiant ? .75F : 0,
                        radiant ? .2F : .65F));
            }
            return true;
        }
        boolean mine = id.equals(SpellIds.MINE), reversal = id.equals(SpellIds.REVERSAL),
            mark = id.equals(SpellIds.MARK_SACRIFICE), undeath = id.equals(SpellIds.CURSE_OF_UNDEATH),
            enfeeblement = id.equals(SpellIds.CURSE_OF_ENFEEBLEMENT);
        boolean containment = id.equals(SpellIds.CONTAINMENT);
        if (!mine && !reversal && !mark && !undeath && !enfeeblement && !containment) return false;
        var mc = Minecraft.getMinecraft();
        var world = mc.theWorld;
        var icons = MagicMissileEffects.sparkleIcons();
        if (world == null || icons[0] == null) return true;
        for (double d = 0.5; d <= Math.min(128, distance); d += 0.5) {
            double x = origin.xCoord + direction.xCoord * d + (world.rand.nextDouble() - 0.5) * 0.1;
            double y = origin.yCoord + direction.yCoord * d + (world.rand.nextDouble() - 0.5) * 0.1;
            double z = origin.zCoord + direction.zCoord * d + (world.rand.nextDouble() - 0.5) * 0.1;
            float red = mine ? 0.8F : reversal ? 0.7F : 1, green = mine ? 0.85F : reversal ? 0.05F : 0.7F,
                blue = mine ? 0.9F : reversal ? 0.1F : 0.85F;
            if (undeath) {
                red = .9F;
                green = .89F;
                blue = .57F;
            }
            if (containment) {
                red = .47F;
                green = .53F;
                blue = .8F;
            }
            if (enfeeblement) {
                red = .4F;
                green = 0;
                blue = .3F;
            }
            mc.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0,
                    0,
                    14 + world.rand.nextInt(8),
                    icons,
                    red,
                    green,
                    blue,
                    red,
                    green,
                    blue));
            if (!mine) mc.effectRenderer.addEffect(new EntityDarkMagicFX(world, x, y, z, red, green, blue));
        }
        return true;
    }

    public static boolean area(ResourceLocation id, double x, double y, double z, double radius) {
        if (id.equals(SpellIds.WITHERING_TOTEM)) {
            var world = Minecraft.getMinecraft().theWorld;
            if (world != null) Minecraft.getMinecraft().effectRenderer
                .addEffect(new EntityExpandingSphereFX(world, x, y, z, (float) Math.min(64, radius), .75F, .1F, .33F));
            return true;
        }
        boolean flash = id.equals(SpellIds.BLINDING_FLASH), enrage = id.equals(SpellIds.ENRAGE),
            empower = id.equals(SpellIds.EMPOWERING_PRESENCE), block = id.equals(SpellIds.CONJURE_BLOCK),
            divine = id.equals(SpellIds.DIVINATION), snow = id.equals(SpellIds.ICEBALL);
        if (!flash && !enrage && !empower && !block && !divine && !snow) return false;
        var mc = Minecraft.getMinecraft();
        var world = mc.theWorld;
        if (world == null || !Double.isFinite(radius) || radius <= 0 || radius > 64) return true;
        if (flash) {
            mc.effectRenderer
                .addEffect(new EntityExpandingSphereFX(world, x, y + 2.8, z, (float) radius * 0.8F, 1, 1, 1));
            return true;
        }
        int count = empower ? Math.min(512, (int) (Math.PI * radius * radius))
            : divine ? (int) Math.round(radius * 10) : enrage ? 30 : snow ? 24 : 12;
        var icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return true;
        for (int i = 0; i < count; i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2,
                r = empower ? Math.sqrt(world.rand.nextDouble()) * radius : world.rand.nextDouble() * 0.6;
            double px = x + Math.cos(angle) * r,
                py = y + (enrage ? 1.6 : empower ? 0.1 : 0) + (world.rand.nextDouble() - 0.5) * 0.4,
                pz = z + Math.sin(angle) * r;
            if (snow) {
                snow(px, py, pz, (px - x) * 0.12, (py - y) * 0.12, (pz - z) * 0.12, 12);
                continue;
            }
            float red = empower ? 0.5F : block ? 0.6F : 1, green = empower ? 0.4F : enrage ? 0.15F : 1,
                blue = empower ? 0.75F : enrage ? 0.05F : 1;
            if (enrage) mc.effectRenderer.addEffect(new EntityDarkMagicFX(world, px, py, pz, red, green, blue));
            else mc.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    px,
                    py,
                    pz,
                    0,
                    empower ? 0.025 : 0,
                    0,
                    20 + world.rand.nextInt(10),
                    icons,
                    red,
                    green,
                    blue,
                    red,
                    green,
                    blue));
        }
        return true;
    }

    public static void iceball(EntityIceball ball) {
        var random = ball.worldObj.rand;
        for (int i = 0; i < (ball.ticksExisted > 1 ? 10 : 5); i++) {
            double dx = (random.nextDouble() - 0.5) * 0.5, dy = random.nextDouble() * 0.5,
                dz = (random.nextDouble() - 0.5) * 0.5;
            double trail = i < 5 ? 0.5 : 1;
            snow(
                ball.posX + dx - ball.motionX * trail,
                ball.posY + dy - ball.motionY * trail,
                ball.posZ + dz - ball.motionZ * trail,
                -0.06 * dx,
                -0.06 * dy,
                -0.06 * dz,
                8 + random.nextInt(4));
        }
    }

    private static void snow(double x, double y, double z, double vx, double vy, double vz, int age) {
        var mc = Minecraft.getMinecraft();
        var world = mc.theWorld;
        var icon = FrostRayEffects.randomSnowIcon(world);
        if (icon != null) mc.effectRenderer.addEffect(new EntityMagicSnowFX(world, x, y, z, vx, vy, vz, age, icon));
    }

    private UtilitySpellEffects() {}
}
