package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official cluster of dark magic particles around the caster's head, in Intimidate's colour. */
@SideOnly(Side.CLIENT)
public final class IntimidateEffects {

    private static final int PARTICLE_COUNT = 30;

    public static void spawn(World world, EntityLivingBase caster, double x, double y, double z) {
        Minecraft minecraft = Minecraft.getMinecraft();
        double originX = caster == null ? x : caster.posX;
        double originY = caster == null ? y : caster.posY + caster.getEyeHeight();
        double originZ = caster == null ? z : caster.posZ;
        float[] colour = SpellColours.colour(SpellIds.INTIMIDATE);
        for (int index = 0; index < PARTICLE_COUNT; index++) {
            minecraft.effectRenderer.addEffect(
                new EntityDarkMagicFX(
                    world,
                    originX - 1 + world.rand.nextDouble() * 2,
                    originY - 0.25 + world.rand.nextDouble() * 0.5,
                    originZ - 1 + world.rand.nextDouble() * 2,
                    colour[0],
                    colour[1],
                    colour[2]));
        }
    }

    private IntimidateEffects() {}
}
