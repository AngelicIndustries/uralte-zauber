package industries.angelic.uraltezauber.common.protection;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
        return allowsMovement(owner, target)
            && !industries.angelic.uraltezauber.common.item.AmuletEffects.isAnchored(target);
    }

    /** Claims and friendly fire bar a cast. An anchor resists it after it lands. */
    public static boolean allowsMovement(OwnerIdentity owner, EntityLivingBase target) {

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
