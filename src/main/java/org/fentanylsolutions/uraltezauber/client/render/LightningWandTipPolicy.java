package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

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
            || SpellIds.DISINTEGRATION.equals(spellId);
    }

    private LightningWandTipPolicy() {}
}
