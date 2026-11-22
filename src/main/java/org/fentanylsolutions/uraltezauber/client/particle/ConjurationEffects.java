package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.SpellColours;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Wizardry's generic ten-sparkle conjuration burst, in the conjuring spell's colour fading to its glow. */
@SideOnly(Side.CLIENT)
public final class ConjurationEffects {

    /** Uses packet coordinates when the caster is not yet tracked by the receiving client. */
    public static void spawn(World world, EntityLivingBase caster, double x, double y, double z,
        ResourceLocation spell) {
        float[] colour = SpellColours.colour(spell), glow = SpellColours.glow(spell);
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        double centerX = caster == null ? x : caster.posX;
        double centerY = caster == null ? y + 1.3 : caster.posY + caster.getEyeHeight() - 0.5;
        double centerZ = caster == null ? z : caster.posZ;
        for (int index = 0; index < 10; index++) {
            double particleX = centerX + world.rand.nextDouble() * 2 - 1;
            double particleY = centerY + world.rand.nextDouble();
            double particleZ = centerZ + world.rand.nextDouble() * 2 - 1;
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    particleX,
                    particleY,
                    particleZ,
                    0,
                    0.1,
                    0,
                    48 + world.rand.nextInt(12),
                    MagicMissileEffects.sparkleIcons(),
                    colour[0],
                    colour[1],
                    colour[2],
                    glow[0],
                    glow[1],
                    glow[2]));
        }
    }

    private ConjurationEffects() {}
}
