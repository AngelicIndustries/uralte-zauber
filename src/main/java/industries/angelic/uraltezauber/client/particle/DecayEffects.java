package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.entity.EntityDecay;

/** Official sparse dark-magic motes emitted by Decay patches. */
@SideOnly(Side.CLIENT)
public final class DecayEffects {

    public static void spawnAmbient(EntityDecay decay) {
        double radius = decay.worldObj.rand.nextDouble() * 0.8;
        double angle = decay.worldObj.rand.nextDouble() * Math.PI * 2;
        float brightness = decay.worldObj.rand.nextFloat() * 0.4F;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityDarkMagicFX(
                decay.worldObj,
                decay.posX + radius * Math.cos(angle),
                decay.posY,
                decay.posZ + radius * Math.sin(angle),
                brightness,
                0,
                brightness + 0.1F));
    }

    private DecayEffects() {}
}
