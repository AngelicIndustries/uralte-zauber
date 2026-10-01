package org.fentanylsolutions.uraltezauber.common.statue;

import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.PetrifyStats;

/** Petrify preserves the live entity; its solid entity bounds never replace terrain or displace water. */
public final class PetrifiedStatueCapture {

    public static boolean capture(EntityLiving target, SpellCastOrigin origin, int minimumDurationTicks) {
        if (target == null || origin == null || !PetrifyStats.isSupported(minimumDurationTicks)) return false;
        World world = target.worldObj;
        if (world == null || world != origin.getWorld()
            || world.isRemote
            || target.isDead
            || target.deathTime > 0
            || target.getHealth() <= 0
            || FrozenEntityState.isFrozen(target)
            || !SpellDamage.canAffect(origin.getOwner(), target)) return false;
        FrozenEntityDiagnostics.logState("SERVER_PETRIFY_CAPTURE", target, FrozenEntityState.Snapshot.THAWED);
        return FrozenEntityState.petrify(target, StatuePose.capture(target), minimumDurationTicks);
    }

    private PetrifiedStatueCapture() {}
}
