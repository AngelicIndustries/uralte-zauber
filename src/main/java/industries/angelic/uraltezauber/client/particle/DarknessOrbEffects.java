package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.ProjectileScale;
import industries.angelic.uraltezauber.common.entity.EntityDarknessOrb;

/** Exact dark-magic and dim-purple sparkle trail used by Darkness Orb. */
@SideOnly(Side.CLIENT)
public final class DarknessOrbEffects {

    public static void spawnTrail(EntityDarknessOrb orb) {
        Minecraft minecraft = Minecraft.getMinecraft();
        IIcon[] sparkleIcons = MagicMissileEffects.sparkleIcons();
        float size = ProjectileScale.of(orb);
        float brightness = orb.worldObj.rand.nextFloat() * 0.2F;
        if (sparkleIcons[0] != null) {
            minecraft.effectRenderer.addEffect(
                new EntityMagicSparkleFX(
                    orb.worldObj,
                    orb.posX,
                    orb.posY,
                    orb.posZ,
                    0,
                    0,
                    0,
                    20 + orb.worldObj.rand.nextInt(10),
                    sparkleIcons,
                    brightness,
                    0,
                    brightness,
                    brightness,
                    0,
                    brightness).scale(size));
        }
        minecraft.effectRenderer
            .addEffect(new EntityDarkMagicFX(orb.worldObj, orb.posX, orb.posY, orb.posZ, 0.1F, 0, 0).scale(size));
    }

    private DarknessOrbEffects() {}
}
