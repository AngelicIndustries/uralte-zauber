package industries.angelic.uraltezauber.compat.pastfootsteps;

import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.pastfootsteps.api.ActorSilencers;
import industries.angelic.uraltezauber.common.effect.ModPotions;

/**
 * Past Footsteps plays its steps, landings and the rustle of gear on the client, out of reach of the sound event Muffle
 * cancels. Muffle is synchronised to clients, so a muffled creature is silenced there through Past Footsteps' API.
 */
@SideOnly(Side.CLIENT)
public final class PastFootstepsMuffle {

    public static void init() {
        ActorSilencers.register(
            actor -> actor instanceof EntityLivingBase living && ModPotions.muffle != null
                && living.isPotionActive(ModPotions.muffle));
    }

    private PastFootstepsMuffle() {}
}
