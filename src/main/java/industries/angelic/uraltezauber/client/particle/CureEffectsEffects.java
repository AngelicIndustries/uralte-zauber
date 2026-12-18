package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/**
 * Cure Effects presentation: ten sparkles in the spell's colour rising
 * around the caster, with no Heal helix.
 */
@SideOnly(Side.CLIENT)
public final class CureEffectsEffects {

    private static final int SPARKLE_COUNT = 10;

    public static void spawn(EntityLivingBase target) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = target.worldObj;
        if (MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        // The full colour, not a pale tint, which full-bright particles under a shader tone-map to white
        float[] colour = SpellColours.colour(SpellIds.CURE_EFFECTS);
        for (int index = 0; index < SPARKLE_COUNT; index++) {
            double x = target.posX + world.rand.nextDouble() * 2 - 1;
            double y = target.boundingBox.minY + target.getEyeHeight() - 0.5 + world.rand.nextDouble();
            double z = target.posZ + world.rand.nextDouble() * 2 - 1;
            minecraft.effectRenderer.addEffect(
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

    private CureEffectsEffects() {}
}
