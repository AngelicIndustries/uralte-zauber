package org.fentanylsolutions.uraltezauber.common.protection;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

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

        EntityLivingBase caster = context.getCaster();
        if (target instanceof EntityPlayer targetPlayer && caster instanceof EntityPlayer casterPlayer) {
            if (!GameplayConfig.playersMoveEachOther || !casterPlayer.canAttackPlayer(targetPlayer)) {
                return false;
            }
        }
        if (!GameplayConfig.allowFriendlyFire
            && SpellRelations.isAllied(context.getOwner(), SpellOwnership.resolve(target))) {
            return false;
        }
        return SpellProtections.canMove(context.getOwner(), target);
    }

    private SpellMovement() {}
}
