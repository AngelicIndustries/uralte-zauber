package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellTotem;
import org.fentanylsolutions.uraltezauber.common.world.CollisionSurface;

public final class TotemEffects {

    public static void update(EntitySpellTotem totem) {
        if (totem.ticksExisted == 1) Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(
                new org.fentanylsolutions.uraltezauber.client.audio.TimedConstructSound(
                    totem,
                    "uraltezauber:entity." + (totem.isRadiant() ? "radiant_totem" : "withering_totem") + ".ambient",
                    .45F));
        var world = totem.worldObj;
        var icons = MagicMissileEffects.sparkleIcons();
        if (icons[0] == null) return;
        float r = totem.isRadiant() ? 1 : .96F, g = totem.isRadiant() ? 1 : .46F, b = totem.isRadiant() ? 1 : .96F;
        sparkle(
            totem,
            totem.posX + (world.rand.nextDouble() - .5) * .6,
            totem.posY + .2,
            totem.posZ + (world.rand.nextDouble() - .5) * .6,
            -.025,
            r,
            g,
            b);
        // Bounded terrain lookups only on particle ticks, actual collision tops rather than grass height.
        if (totem.ticksExisted % 2 != 0) return;
        for (int i = 0; i < 6; i++) {
            double angle = (i + world.rand.nextDouble()) * Math.PI / 3;
            double x = totem.posX + Math.sin(angle) * totem.getRadius(),
                z = totem.posZ + Math.cos(angle) * totem.getRadius();
            int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z),
                cy = MathHelper.floor_double(totem.posY);
            for (int dy = 0; dy <= 10; dy++) {
                int y = cy + (dy % 2 == 0 ? dy / 2 : -(dy + 1) / 2);
                if (!world.blockExists(bx, y, bz)) continue;
                Double top = CollisionSurface.topOfBlock(world, bx, y, bz);
                if (top != null && world.isAirBlock(bx, y + 1, bz)) {
                    sparkle(totem, x, top + .03, z, .01, r, g, b);
                    break;
                }
            }
        }
    }

    private static void sparkle(EntitySpellTotem totem, double x, double y, double z, double vy, float r, float g,
        float b) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                totem.worldObj,
                x,
                y,
                z,
                0,
                vy,
                0,
                30,
                MagicMissileEffects.sparkleIcons(),
                r,
                g,
                b,
                totem.isRadiant() ? 1 : .22F,
                totem.isRadiant() ? .93F : .14F,
                totem.isRadiant() ? .56F : .4F));
    }

    private TotemEffects() {}
}
