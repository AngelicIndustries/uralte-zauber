package org.fentanylsolutions.uraltezauber.common.protection;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Shared PvP, alliance, and claim checks for forced movement spells. */
public final class SpellMovement {

    public static boolean canMove(SpellCastContext context, EntityLivingBase target) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(target, "target");
        if (target.worldObj == null || target.worldObj.isRemote || target.worldObj != context.getWorld()) {
            return false;
        }

        return canMove(context.getOwner(), target);
    }

    /** Applies the same movement policy to persistent spell-owned entities. */
    public static boolean canMove(OwnerIdentity owner, EntityLivingBase target) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(target, "target");
        if (target.worldObj == null || target.worldObj.isRemote) {
            return false;
        }
        if (org.fentanylsolutions.uraltezauber.common.item.AmuletEffects.isAnchored(target)) return false;

        if (target instanceof EntityPlayer targetPlayer && owner.getEntity() instanceof EntityPlayer casterPlayer) {
            if (!GameplayConfig.playersMoveEachOther || !casterPlayer.canAttackPlayer(targetPlayer)) {
                return false;
            }
        }
        if (!GameplayConfig.allowFriendlyFire && SpellRelations.isAllied(owner, SpellOwnership.resolve(target))) {
            return false;
        }
        return SpellProtections.canMove(owner, target);
    }

    private SpellMovement() {}
}
