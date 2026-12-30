package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Pulses of stolen life spiral inwards, narrowing to a point at the wand. */
@SideOnly(Side.CLIENT)
final class LifeDrainEffects {

    static void spawn(Vec3 origin, Vec3 direction, double distance, float scale, boolean localCaster) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || distance <= 0) return;
        IIcon[] icons = MagicMissileEffects.sparkleIcons();
        ParticleRay ray = new ParticleRay(origin, direction);
        float power = (scale - 1) * .5F;
        float[] colour = SpellColours.colour(SpellIds.LIFE_DRAIN);
        float[] glow = SpellColours.glow(SpellIds.LIFE_DRAIN);
        // A fine thread stays joined to the moving wand even between pulses.
        var thread = new EntitySpellBeamFX(
            world,
            origin,
            ray.point(distance, 0, 0),
            2,
            .032 * scale,
            colour[0],
            colour[1],
            colour[2]);
        if (localCaster) thread
            .trackWand(minecraft.thePlayer, SpellIds.LIFE_DRAIN, PlayerHandCompat.getActiveHand(minecraft.thePlayer));
        minecraft.effectRenderer.addEffect(thread);
        if (icons[0] == null) return;
        // Looking down the stream stacks many motes on the same few pixels.
        boolean firstPerson = localCaster && minecraft.gameSettings.thirdPersonView == 0;
        double density = firstPerson ? .55 : 1;
        int samples = Math.min(48, (int) Math.ceil(distance * (1.5 + 1.6 * power) * density));
        double phase = world.getTotalWorldTime() * .6;
        for (int i = 0; i < samples; i++) {
            double t = (i + world.rand.nextDouble()) / samples;
            double along = distance * t;
            double angle = 1.15 * along + phase + (i % 2) * Math.PI;
            double radius = (.08 + .37 * power) * Math.min(1, along * .4)
                * density
                * (.75 + .5 * world.rand.nextDouble());
            Vec3 point = ray.point(along, Math.cos(angle) * radius, Math.sin(angle) * radius);
            if (along > 2 && world.rand.nextInt(7) == 0) {
                minecraft.effectRenderer.addEffect(
                    new EntityDarkMagicFX(
                        world,
                        point.xCoord,
                        point.yCoord,
                        point.zCoord,
                        colour[0] * .2F,
                        colour[1] * .2F,
                        colour[2] * .2F).scale(firstPerson ? .65F : .9F + power));
            }
            // Each mote travels at most as far as the tip, even for a point-blank cast.
            int lifetime = Math.max(2, Math.min(10, (int) Math.ceil(along / .55)));
            double step = Math.min(.55 / Math.max(along, .01), 1.0 / lifetime);
            float pulse = (float) (.98 + .45 * Math.cos(2 * along + 2 * phase));
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    point.xCoord,
                    point.yCoord,
                    point.zCoord,
                    (origin.xCoord - point.xCoord) * step,
                    (origin.yCoord - point.yCoord) * step,
                    (origin.zCoord - point.zCoord) * step,
                    lifetime,
                    icons,
                    colour[0],
                    colour[1],
                    colour[2],
                    glow[0],
                    glow[1],
                    glow[2]).scale(
                        ParticleRay.taper(along) * pulse * (firstPerson ? .65F + .55F * power : 1 + 1.4F * power)));
        }
    }

    private LifeDrainEffects() {}
}
