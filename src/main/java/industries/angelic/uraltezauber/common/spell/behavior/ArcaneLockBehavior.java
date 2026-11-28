package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.protection.ArcaneLocks;
import industries.angelic.uraltezauber.common.protection.MobileArcaneLocks;

public final class ArcaneLockBehavior extends RaySpellBehavior {

    @Override
    protected boolean supportsNpcCast() {
        return false;
    }

    @Override
    protected boolean supportsCasterlessCast() {
        return false;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return context.getCaster() instanceof EntityPlayer player && MobileArcaneLocks.supports(target)
            && MobileArcaneLocks.toggle(player, target);
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return context.getCaster() instanceof EntityPlayer player
            && ArcaneLocks.toggle(player, hit.blockX, hit.blockY, hit.blockZ);
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        MovingObjectPosition hit = trace.getHit();
        // Chest transition sounds are synchronized to assembly/shattering on each observing client.
        // Other lockable tile entities have no seal animation and retain their immediate feedback.
        if (hit != null && context.getWorld()
            .getTileEntity(hit.blockX, hit.blockY, hit.blockZ) instanceof net.minecraft.tileentity.TileEntityChest)
            return;
        if (hit != null && hit.entityHit != null && MobileArcaneLocks.supports(hit.entityHit)) return;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.arcane_lock", 1, 1);
    }
}
