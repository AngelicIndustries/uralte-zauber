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
        if (spell.equals("forests_curse") || spell.equals("plague_of_darkness")) {
            mc.effectRenderer.addEffect(new CurseWaveFX(world, x, y, z, radius, spell.equals("forests_curse")));
            return;
        }
        if (!spell.equals("font_of_mana")) return;
        var icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return;
        int count = Math.min(512, (int) Math.ceil(Math.PI * radius * radius * 1.25));
        for (int i = 0; i < count; i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2, distance = world.rand.nextDouble() * radius;
            float hue = world.rand.nextFloat() * .4F;
            mc.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x + Math.cos(angle) * distance,
                    y + .1,
                    z + Math.sin(angle) * distance,
                    0,
                    .03,
                    0,
                    50,
                    icons,
                    1,
                    1 - hue,
                    .6F + hue,
                    1,
                    1 - hue,
                    .6F + hue));
        }
    }

    public static void curseHit(Entity victim, boolean forest) {
        var mc = Minecraft.getMinecraft();
        if (victim == null || victim == mc.renderViewEntity && mc.gameSettings.thirdPersonView == 0) return;
        var world = victim.worldObj;
        var leaves = SnareEffects.leafIcons();
        if (forest && leaves[0] == null) return;
        for (int i = 0; i < 18; i++) {
            double angle = i * 2.4, distance = .55 * victim.width + .08;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            double x = victim.posX + dx * distance, z = victim.posZ + dz * distance;
            double y = victim.boundingBox.minY + victim.height * world.rand.nextDouble();
            var mote = forest ? new EntityMagicLeafFX(world, x, y, z, 16, leaves).scale(1.5F)
                : new EntityDarkMagicFX(world, x, y, z, i % 4 == 0 ? .39F : .06F, .01F, .12F).scale(2.5F);
            mote.motionX = -.045 * dz - .02 * dx;
            mote.motionY = .045;
            mote.motionZ = .045 * dx - .02 * dz;
            mc.effectRenderer.addEffect(mote);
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
        double radius = aura.getRadius() * aura.appearance(0);
        double power = Math.min(1.5, Math.max(0, radius / 2.5 - 1));
        int count = Math.max(
            1,
            (int) Math.ceil(Math.min(10, .78 * radius)) >> Minecraft.getMinecraft().gameSettings.particleSetting);
        for (int i = 0; i < count; i++) {
            // Follow the travelling light at the rim, leaving a few slower motes in the centre.
            boolean rim = (i + aura.ticksExisted) % 3 != 0;
            double angle = rim
                ? aura.ticksExisted * .013 + world.rand.nextInt(5) * Math.PI * .4
                    + .314
                    + world.rand.nextGaussian() * .13
                : world.rand.nextDouble() * Math.PI * 2;
            double r = radius * (rim ? .76 + world.rand.nextDouble() * .16 : Math.sqrt(world.rand.nextDouble()) * .72);
            double drift = rim ? .013 + .011 * power : 0;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    aura.posX + Math.cos(angle) * r,
                    aura.posY + .09,
                    aura.posZ + Math.sin(angle) * r,
                    -Math.sin(angle) * drift,
                    (rim ? .045 + .035 * power : .022) * (.7 + .6 * world.rand.nextFloat()),
                    Math.cos(angle) * drift,
                    24 + world.rand.nextInt(12),
                    icons,
                    1,
                    1,
                    .73F,
                    1,
                    .67F,
                    .08F).scale((float) (rim ? .9 + .55 * power : .65)));
        }
    }

    private MasterSpellEffects() {}
}
