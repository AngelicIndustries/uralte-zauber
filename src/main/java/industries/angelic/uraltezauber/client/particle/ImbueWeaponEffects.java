package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;

/** Sparkles around the caster in the colour of the imbuing spell. */
@SideOnly(Side.CLIENT)
public final class ImbueWeaponEffects {

    public static void spawn(EntityLivingBase caster, ResourceLocation spell) {
        World world = caster.worldObj;
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        float[] colour = SpellColours.colour(spell);
        for (int index = 0; index < 10; index++) {
            double x = caster.posX + world.rand.nextDouble() * 2 - 1;
            double y = caster.boundingBox.minY + caster.getEyeHeight() - 0.5 + world.rand.nextDouble();
            double z = caster.posZ + world.rand.nextDouble() * 2 - 1;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    world,
                    x,
                    y,
                    z,
                    0,
                    0.1,
                    0,
                    48 + world.rand.nextInt(12),
                    MagicMissileEffects.sparkleIcons(),
                    colour[0],
                    colour[1],
                    colour[2],
                    colour[0],
                    colour[1],
                    colour[2]));
        }
    }

    private ImbueWeaponEffects() {}
}
