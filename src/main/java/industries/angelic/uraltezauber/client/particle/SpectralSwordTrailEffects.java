package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SpellColours;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Short full-bright sparkle remnants left at the spectral sword's previous blade positions. */
@SideOnly(Side.CLIENT)
public final class SpectralSwordTrailEffects {

    public static void spawn(World world, Vec3 position) {
        if (world == null || position == null || MagicMissileEffects.sparkleIcons()[0] == null) {
            return;
        }
        // The Light Sword's own gold, darkening as it fades
        float[] colour = SpellColours.colour(SpellIds.CONJURE_SWORD);
        double driftX = (world.rand.nextDouble() - 0.5) * 0.006;
        double driftY = (world.rand.nextDouble() - 0.5) * 0.006;
        double driftZ = (world.rand.nextDouble() - 0.5) * 0.006;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                position.xCoord,
                position.yCoord,
                position.zCoord,
                driftX,
                driftY,
                driftZ,
                10 + world.rand.nextInt(4),
                MagicMissileEffects.sparkleIcons(),
                colour[0],
                colour[1],
                colour[2],
                colour[0] * 0.8F,
                colour[1] * 0.6F,
                colour[2] * 0.6F).scale(0.45F));
    }

    private SpectralSwordTrailEffects() {}
}
