package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Tracks local lightning casts so the ready aura stays hidden while the ray is active. */
@SideOnly(Side.CLIENT)
public final class FirstPersonLightningRootEffects {

    private static final int CAST_LIFETIME_TICKS = 4;

    private static ResourceLocation trackedSpell;
    private static CastingHand trackedHand;
    private static int expiresAtTick = Integer.MIN_VALUE;

    public static void track(EntityLivingBase caster, ResourceLocation spellId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (caster == null || caster != minecraft.thePlayer || spellId == null) {
            return;
        }
        trackedSpell = spellId;
        trackedHand = PlayerHandCompat.getActiveHand(minecraft.thePlayer);
        expiresAtTick = minecraft.thePlayer.ticksExisted + CAST_LIFETIME_TICKS;
    }

    static boolean isActive(EntityLivingBase holder, CastingHand hand) {
        Minecraft minecraft = Minecraft.getMinecraft();
        return holder != null && holder == minecraft.thePlayer
            && hand != null
            && hand == trackedHand
            && trackedSpell != null
            && minecraft.thePlayer.ticksExisted <= expiresAtTick;
    }

    private FirstPersonLightningRootEffects() {}
}
