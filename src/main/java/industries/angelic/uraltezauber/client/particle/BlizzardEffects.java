package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.entity.EntityBlizzard;

/** Official rotating snow and cloud field for Blizzard. */
@SideOnly(Side.CLIENT)
public final class BlizzardEffects {

    public static void spawn(EntityBlizzard blizzard) {
        if (blizzard.beginClientParticleRendering()) {
            Minecraft.getMinecraft().effectRenderer.addEffect(new EntityBlizzardVortexFX(blizzard));
        }
    }

    private BlizzardEffects() {}
}
