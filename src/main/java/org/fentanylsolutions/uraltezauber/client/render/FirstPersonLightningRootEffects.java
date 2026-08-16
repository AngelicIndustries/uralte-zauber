package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Tracks local lightning casts for ready-aura suppression and the brief Chain Lightning release pose. */
@SideOnly(Side.CLIENT)
public final class FirstPersonLightningRootEffects {

    private static final int CAST_LIFETIME_TICKS = 4;
    // The arc renders at ages 0 through 3. Holding through the same client ticks keeps its origin on the casting-pose
    // wand tip, then lets the wand return to idle as soon as the arc disappears.
    private static final int CHAIN_LIGHTNING_POSE_TICKS = 3;

    private static ResourceLocation trackedSpell;
    private static CastingHand trackedHand;
    private static int expiresAtTick = Integer.MIN_VALUE;
    private static int castingPoseExpiresAtTick = Integer.MIN_VALUE;

    public static void track(EntityLivingBase caster, ResourceLocation spellId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (caster == null || caster != minecraft.thePlayer || spellId == null) {
            return;
        }
        trackedSpell = spellId;
        trackedHand = PlayerHandCompat.getActiveHand(minecraft.thePlayer);
        expiresAtTick = minecraft.thePlayer.ticksExisted + CAST_LIFETIME_TICKS;
        castingPoseExpiresAtTick = SpellIds.CHAIN_LIGHTNING.equals(spellId)
            ? minecraft.thePlayer.ticksExisted + CHAIN_LIGHTNING_POSE_TICKS
            : Integer.MIN_VALUE;
    }

    static boolean isActive(EntityLivingBase holder, CastingHand hand) {
        Minecraft minecraft = Minecraft.getMinecraft();
        return holder != null && holder == minecraft.thePlayer
            && hand != null
            && hand == trackedHand
            && trackedSpell != null
            && minecraft.thePlayer.ticksExisted <= expiresAtTick;
    }

    static boolean shouldHoldCastingPose(EntityLivingBase holder, CastingHand hand, ResourceLocation spellId) {
        Minecraft minecraft = Minecraft.getMinecraft();
        return holder != null && holder == minecraft.thePlayer
            && hand != null
            && hand == trackedHand
            && SpellIds.CHAIN_LIGHTNING.equals(spellId)
            && spellId.equals(trackedSpell)
            && minecraft.thePlayer.ticksExisted <= castingPoseExpiresAtTick;
    }

    private FirstPersonLightningRootEffects() {}
}
