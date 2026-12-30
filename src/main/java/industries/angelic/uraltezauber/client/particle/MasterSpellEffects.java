package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.client.entity.EntityLightningArcFX;
import industries.angelic.uraltezauber.common.entity.EntityHealingAura;

public final class MasterSpellEffects {

    public static boolean handles(net.minecraft.util.ResourceLocation id) {
        if (id == null || !id.getResourceDomain()
            .equals("uraltezauber")) return false;
        return switch (id.getResourcePath()) {
            case "resurrection", "resurrection_wait", "resurrection_ready" -> true;
            case "plague_of_darkness", "forests_curse", "shockwave", "font_of_mana", "lightning_hammer", "lightning_hammer_impact", "earthquake", "firestorm", "celestial_smite", "celestial_scorch" -> true;
            default -> false;
        };
    }

    public static void area(net.minecraft.util.ResourceLocation id, double x, double y, double z, double radius) {
        var mc = Minecraft.getMinecraft();
        var world = mc.theWorld;
        if (world == null || !Double.isFinite(radius) || radius <= 0 || radius > 64) return;
        String spell = id.getResourcePath();
        if (spell.equals("lightning_hammer_impact")) {
            industries.angelic.uraltezauber.client.render.HammerImpactShake.play(x, y, z);
            hammerStrike(world, x, y, z, radius);
            return;
        }
        if (spell.equals("earthquake")) {
            // The initial break at the caster's feet precedes the moving wave.
            EntityQuakeDebrisFX.emit(world, x, y, z, .9, radius);
            return;
        }
        if (spell.equals("shockwave")) {
            mc.effectRenderer.addEffect(EntityExpandingSphereFX.pressure(world, x, y, z, (float) radius));
            return;
        }
        if (spell.startsWith("resurrection")) {
            boolean revived = spell.equals("resurrection"), ready = !spell.equals("resurrection_wait");
            if (revived) mc.effectRenderer.addEffect(new EntityExpandingSphereFX(world, x, y + .8, z, 2, 1, .95F, .4F));
            if (MagicMissileEffects.sparkleIcons()[0] != null) for (int i = 0; i < (revived ? 60 : 5); i++) {
                double angle = world.rand.nextDouble() * Math.PI * 2, distance = world.rand.nextDouble() * .6;
                mc.effectRenderer.addEffect(
                    new EntityMagicSparkleFX(
                        world,
                        x + Math.cos(angle) * distance,
                        y + .3 + world.rand.nextDouble() * (revived ? 1.5 : .4),
                        z + Math.sin(angle) * distance,
                        0,
                        ready ? .025 : .008,
                        0,
                        revived ? 40 : 30,
                        MagicMissileEffects.sparkleIcons(),
                        1,
                        ready ? 1 : .7F,
                        .3F,
                        ready ? .8F : .25F,
                        .5F,
                        .75F));
            }
            return;
        }
        if (spell.equals("celestial_smite")) {
            mc.effectRenderer.addEffect(new CelestialSmiteFX(world, x, y, z, radius));
            mc.effectRenderer.addEffect(new EntityExpandingSphereFX(world, x, y, z, (float) radius, 1, .94F, .6F));
            industries.angelic.uraltezauber.client.render.FirebombShockwaves
                .spawnFlash(world, x, y, z, 1, .94F, .6F, (float) radius);
            return;
        }
        if (spell.equals("celestial_scorch")) {
            mc.effectRenderer.addEffect(new EntitySpellScorchFX(world, x, y, z, radius));
            return;
        }
        if (spell.equals("firestorm")) {
            mc.effectRenderer.addEffect(new EntityFirestormFX(world, x, y, z, radius));
            return;
        }
        boolean forest = spell.equals("forests_curse"), mana = spell.equals("font_of_mana"),
            plague = spell.equals("plague_of_darkness");
        if (plague) mc.effectRenderer
            .addEffect(new EntityExpandingSphereFX(world, x, y + 0.1, z, (float) radius * 0.8F, 0.8F, 0, 0.05F));
        if (!forest && !mana) world.spawnParticle("largeexplode", x, y + 0.1, z, 0, 0, 0);
        var icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return;
        int count = Math
            .min(512, forest || mana ? (int) Math.ceil(Math.PI * radius * radius * (mana ? 1.25 : 0.65)) : 40);
        for (int i = 0; i < count; i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2;
            double distance = forest || mana ? world.rand.nextDouble() * radius : world.rand.nextDouble();
            double px = x + Math.cos(angle) * distance, pz = z + Math.sin(angle) * distance,
                py = y + (forest ? 2 : 0.1);
            float hue = world.rand.nextFloat() * 0.4F;
            float red = mana ? 1 : forest ? 0.1F + hue : plague ? 0.1F : 0.7F;
            float green = mana ? 1 - hue : forest ? 0.2F + hue : plague ? 0 : 0.8F;
            float blue = mana ? 0.6F + hue : forest ? 0 : plague ? 0.05F : 1;
            mc.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    px,
                    py,
                    pz,
                    forest || mana ? 0 : Math.cos(angle) * 0.25,
                    forest ? -0.05 : mana ? 0.03 : 0,
                    forest || mana ? 0 : Math.sin(angle) * 0.25,
                    forest || mana ? 50 : 30,
                    icons,
                    red,
                    green,
                    blue,
                    red,
                    green,
                    blue));
            if (forest || plague) {
                var dust = new EntityDarkMagicFX(world, px, py, pz, red, green, blue);
                dust.motionX = forest ? 0 : Math.cos(angle) * 0.25;
                dust.motionY = forest ? -0.2 : 0;
                dust.motionZ = forest ? 0 : Math.sin(angle) * 0.25;
                mc.effectRenderer.addEffect(dust);
            }
            if (forest && SnareEffects.leafIcons()[0] != null) mc.effectRenderer.addEffect(
                new EntityMagicLeafFX(world, px, py, pz, 40 + world.rand.nextInt(12), SnareEffects.leafIcons()));
            if (!forest && !mana) {
                int bx = net.minecraft.util.MathHelper.floor_double(px),
                    by = net.minecraft.util.MathHelper.floor_double(y - 0.5),
                    bz = net.minecraft.util.MathHelper.floor_double(pz);
                var block = world.getBlock(bx, by, bz);
                if (!block.isAir(world, bx, by, bz)) world.spawnParticle(
                    "blockcrack_" + net.minecraft.block.Block.getIdFromBlock(block)
                        + "_"
                        + world.getBlockMetadata(bx, by, bz),
                    px,
                    py,
                    pz,
                    px - x,
                    0.1,
                    pz - z);
            }
        }
    }

    public static void hammer(industries.angelic.uraltezauber.common.entity.EntityLightningHammer hammer) {
        if (hammer.ticksExisted % 3 != 0 || MagicMissileEffects.lightningIcons()[0] == null) return;
        var world = hammer.worldObj;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkFX(
                world,
                hammer.posX + world.rand.nextDouble() - 0.5,
                hammer.boundingBox.minY + world.rand.nextDouble() * hammer.height,
                hammer.posZ + world.rand.nextDouble() - 0.5,
                MagicMissileEffects.randomLightningAnimation(world.rand)));
    }

    // The hammer calls down a bolt. Shorter branches jump from its head to the ground on contact.
    private static void hammerStrike(World world, double x, double y, double z, double radius) {
        double reach = Math.min(9, radius * .4);
        Vec3 head = Vec3.createVectorHelper(x, y + .48, z);
        int count = Math.max(5, (int) Math.ceil(reach * 1.5));
        double phase = world.rand.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = phase + (i + world.rand.nextDouble() * .5) * Math.PI * 2 / count;
            double length = reach * (.62 + .38 * world.rand.nextDouble());
            Vec3 end = Vec3.createVectorHelper(x + Math.cos(a) * length, y + .08, z + Math.sin(a) * length);
            EntityLightningArcFX arc = new EntityLightningArcFX(world, head, end, null);
            arc.widthScale = (float) (1.1 + reach * .12);
            world.spawnEntityInWorld(arc);
        }
        Minecraft.getMinecraft().effectRenderer
            .addEffect(new EntityExpandingSphereFX(world, x, y + .15, z, (float) reach * .55F, .55F, .78F, 1));
    }

    public static void quake(industries.angelic.uraltezauber.common.entity.EntityEarthquake quake) {
        EntityQuakeDebrisFX
            .emit(quake.worldObj, quake.posX, quake.posY, quake.posZ, quake.waveRadius(), quake.getRadius());
    }

    public static void wraith(industries.angelic.uraltezauber.common.entity.EntityGreaterWraith entity,
        boolean transition) {
        boolean storm = entity.isStorm();
        var world = entity.worldObj;
        var icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return;
        int count = transition ? 20 : storm ? 10 : 2;
        for (int i = 0; i < count; i++) {
            double dy = world.rand.nextDouble() * entity.height;
            double angle = entity.ticksExisted * 0.15 + world.rand.nextDouble() * Math.PI * 2;
            double r = storm ? 0.2 + dy * 0.5 : world.rand.nextDouble() * 0.45;
            float brightness = 0.1F + world.rand.nextFloat() * 0.2F;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    entity.posX + Math.cos(angle) * r,
                    entity.boundingBox.minY + dy,
                    entity.posZ + Math.sin(angle) * r,
                    storm ? -Math.sin(angle) * r * 0.12 : 0,
                    0.025,
                    storm ? Math.cos(angle) * r * 0.12 : 0,
                    20 + world.rand.nextInt(10),
                    icons,
                    storm ? 0 : brightness,
                    storm ? brightness : 0,
                    brightness,
                    storm ? 0 : brightness,
                    storm ? brightness : 0,
                    brightness));
        }
        if (!transition) for (int i = 0; i < 2; i++) {
            double x = entity.posX + (world.rand.nextDouble() - 0.5) * entity.width;
            double y = entity.boundingBox.minY + world.rand.nextDouble() * entity.height;
            double z = entity.posZ + (world.rand.nextDouble() - 0.5) * entity.width;
            world.spawnParticle("largesmoke", x, y, z, 0, 0, 0);
            if (storm) StaticAuraEffects.spawnAmbient(entity);
            else {
                world.spawnParticle("portal", x, y, z, 0, 0, 0);
                Minecraft.getMinecraft().effectRenderer.addEffect(new EntityDarkMagicFX(world, x, y, z, 0.1F, 0, 0));
            }
        }
    }

    public static void forcefieldImpact(double x, double y, double z) {
        var world = Minecraft.getMinecraft().theWorld;
        var icons = MagicMissileEffects.sparkleIcons();
        if (world == null || icons[0] == null) return;
        for (int i = 0; i < 12; i++) Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                x + (world.rand.nextDouble() - 0.5) * 0.4,
                y + (world.rand.nextDouble() - 0.5) * 0.4,
                z + (world.rand.nextDouble() - 0.5) * 0.4,
                0,
                0,
                0,
                6 + world.rand.nextInt(6),
                icons,
                0.7F,
                0.85F,
                1,
                0.7F,
                0.85F,
                1));
    }

    public static void giant(Entity entity, boolean transition) {
        var world = entity.worldObj;
        if (!transition) {
            var icon = FrostRayEffects.randomSnowIcon(world);
            if (icon != null) Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSnowFX(
                    world,
                    entity.posX + (world.rand.nextDouble() - 0.5) * entity.width,
                    entity.boundingBox.minY + world.rand.nextDouble() * entity.height,
                    entity.posZ + (world.rand.nextDouble() - 0.5) * entity.width,
                    0,
                    -0.02,
                    0,
                    20,
                    icon));
        } else burst(entity, 30, 0.65F, 0.8F, 1);
    }

    public static void burst(Entity entity, int count, float red, float green, float blue) {
        var icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return;
        var world = entity.worldObj;
        for (int i = 0; i < count; i++) Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                entity.posX + (world.rand.nextDouble() - 0.5) * entity.width,
                entity.boundingBox.minY + world.rand.nextDouble() * entity.height,
                entity.posZ + (world.rand.nextDouble() - 0.5) * entity.width,
                0,
                -0.02,
                0,
                12 + world.rand.nextInt(8),
                icons,
                red,
                green,
                blue,
                red,
                green,
                blue));
    }

    public static void aura(EntityHealingAura aura) {
        var icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return;
        var world = aura.worldObj;
        for (int i = 0; i < 2; i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2,
                r = Math.sqrt(world.rand.nextDouble()) * aura.getRadius();
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    aura.posX + Math.cos(angle) * r,
                    aura.posY + 0.05,
                    aura.posZ + Math.sin(angle) * r,
                    0,
                    0.02,
                    0,
                    36,
                    icons,
                    1,
                    1,
                    0.55F,
                    1,
                    0.7F,
                    0.1F).scale(0.6F));
        }
    }

    private MasterSpellEffects() {}
}
