package industries.angelic.uraltezauber.client.render;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.spell.SpellIds;

@SideOnly(Side.CLIENT)
final class LightningWandTipPolicy {

    static float iconTipX() {
        return LightningWandTipTuning.x();
    }

    static float iconTipY() {
        return LightningWandTipTuning.y();
    }

    static float iconTipZ() {
        return LightningWandTipTuning.z();
    }

    static Vec3 localTip() {
        return Vec3.createVectorHelper(iconTipX(), iconTipY(), iconTipZ());
    }

    static boolean usesExactTip(ResourceLocation spellId) {
        return SpellIds.LIGHTNING_RAY.equals(spellId) || SpellIds.CHAIN_LIGHTNING.equals(spellId)
            || SpellIds.LIGHTNING_WEB.equals(spellId)
            || SpellIds.GREATER_TELEKINESIS.equals(spellId)
            || SpellIds.LIFE_DRAIN.equals(spellId)
            || SpellIds.GUARDIAN_BEAM.equals(spellId)
            || SpellIds.RAY_OF_PURIFICATION.equals(spellId)
            || SpellIds.DISINTEGRATION.equals(spellId)
            || SpellIds.GRAPPLE.equals(spellId);
    }

    private LightningWandTipPolicy() {}
}
