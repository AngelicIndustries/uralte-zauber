package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.client.render.ProjectileScale;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.entity.EntityIceball;
import industries.angelic.uraltezauber.common.spell.SpellIds;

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
        float size = ProjectileScale.visible(bullet);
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
                .8F).scale(size));
        if (size > 1) {
            double angle = bullet.ticksExisted * .85;
            double radius = .28 * (size - 1);
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    bullet.worldObj,
                    bullet.posX + Math.cos(angle) * radius,
                    bullet.posY + Math.sin(angle * 2) * radius,
                    bullet.posZ + Math.sin(angle) * radius,
                    0,
                    0,
                    0,
                    6,
                    icons,
                    1,
                    .85F,
                    1,
                    .6F,
                    .25F,
                    .9F).scale(size));
        }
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
            float[] colour = SpellColours.colour(SpellIds.FANGS);
            for (int i = 0; i < 12; i++) Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityDarkMagicFX(
                    world,
                    living.posX + (world.rand.nextDouble() - .5),
                    living.boundingBox.minY + living.getEyeHeight() + (world.rand.nextDouble() - .5),
                    living.posZ + (world.rand.nextDouble() - .5),
                    colour[0],
                    colour[1],
                    colour[2]));
            return true;
        }
        if (id.equals(SpellIds.MUFFLE)) BuffSpellEffects.spawn(living, 10, SpellIds.MUFFLE);
        else if (id.equals(SpellIds.FROST_STEP)) BuffSpellEffects.spawn(living, 10, 0.3F, 0.4F, 0.8F);
        else if (id.equals(SpellIds.WARD)) BuffSpellEffects.spawn(living, 10, SpellIds.WARD);
        else if (id.equals(SpellIds.SATIETY)) BuffSpellEffects.spawn(living, 10, 1, .7F, .3F);
        else if (id.equals(SpellIds.SLOW_TIME)) BuffSpellEffects.spawn(living, 10, .2F, .8F, .8F);
        else if (id.equals(SpellIds.MIRAGE)) BuffSpellEffects.spawn(living, 10, .64F, .47F, .9F);
        else if (id.equals(SpellIds.REVERSAL)) BuffSpellEffects.spawn(living, 10, SpellIds.REVERSAL);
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
                float[] withering = SpellColours.colour(SpellIds.WITHERING_TOTEM);
                Vec3 end = origin
                    .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
                Minecraft.getMinecraft().effectRenderer.addEffect(
                    new EntitySpellBeamFX(
                        world,
                        origin,
                        end,
                        6,
                        .055,
                        radiant ? 1 : withering[0],
                        radiant ? .75F : withering[1],
                        radiant ? .2F : withering[2]));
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
        // Each in its spell's colour; Curse of Enfeeblement keeps its own
        float[] colour = enfeeblement ? new float[] { .4F, 0, .3F } : SpellColours.colour(id);
        float red = colour[0], green = colour[1], blue = colour[2];
        for (double d = 0.5; d <= Math.min(128, distance); d += 0.5) {
            double x = origin.xCoord + direction.xCoord * d + (world.rand.nextDouble() - 0.5) * 0.1;
            double y = origin.yCoord + direction.yCoord * d + (world.rand.nextDouble() - 0.5) * 0.1;
            double z = origin.zCoord + direction.zCoord * d + (world.rand.nextDouble() - 0.5) * 0.1;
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
        if (id.equals(SpellIds.WALL_OF_FROST) || id.equals(SpellIds.PERMAFROST)) {
            IceFormationFX.spawn(x, y, z, radius, id.equals(SpellIds.WALL_OF_FROST));
            return true;
        }
        if (id.equals(SpellIds.WITHERING_TOTEM)) {
            var world = Minecraft.getMinecraft().theWorld;
            float[] colour = SpellColours.colour(SpellIds.WITHERING_TOTEM);
            if (world != null) Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityExpandingSphereFX(
                    world,
                    x,
                    y,
                    z,
                    (float) Math.min(64, radius),
                    colour[0],
                    colour[1],
                    colour[2]));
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
        // Each in its spell's colour
        float[] colour = SpellColours.colour(id);
        float red = colour[0], green = colour[1], blue = colour[2];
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
        float scale = ProjectileScale.visible(ball);
        int flakes = Math.round(5 * scale);
        for (int i = 0; i < (ball.ticksExisted > 1 ? 2 * flakes : flakes); i++) {
            double width = .5 * scale;
            double dx = (random.nextDouble() - .5) * width, dy = (random.nextDouble() - .5) * width,
                dz = (random.nextDouble() - .5) * width;
            double trail = i < flakes ? 0.5 : 1;
            snow(
                ball.posX + dx - ball.motionX * trail,
                ball.posY + .25 + dy - ball.motionY * trail,
                ball.posZ + dz - ball.motionZ * trail,
                -0.06 * dx,
                -0.06 * dy,
                -0.06 * dz,
                8 + random.nextInt(4),
                scale);
        }
    }

    private static void snow(double x, double y, double z, double vx, double vy, double vz, int age) {
        snow(x, y, z, vx, vy, vz, age, 1);
    }

    private static void snow(double x, double y, double z, double vx, double vy, double vz, int age, float scale) {
        var mc = Minecraft.getMinecraft();
        var world = mc.theWorld;
        var icon = FrostRayEffects.randomSnowIcon(world);
        if (icon != null)
            mc.effectRenderer.addEffect(new EntityMagicSnowFX(world, x, y, z, vx, vy, vz, age, icon).scale(scale));
    }

    private UtilitySpellEffects() {}
}
