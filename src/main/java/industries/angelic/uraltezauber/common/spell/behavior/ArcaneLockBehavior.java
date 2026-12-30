package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SneakCastUndoes;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.protection.ArcaneLocks;
import industries.angelic.uraltezauber.common.protection.MobileArcaneLocks;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class ArcaneLockBehavior extends RaySpellBehavior implements SneakCastUndoes {

    private static final String NOT_YOUR_LOCK = "message.uraltezauber.cast.not_your_lock";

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

    /** Only a lockable cart or boat; on the server, not one sealed by someone else. */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!MobileArcaneLocks.supports(target)) return NOT_A_TARGET;
        // Who holds a lock is known only to the server
        if (context.getWorld().isRemote || !(context.getCaster() instanceof EntityPlayer player)) return null;
        java.util.UUID owner = MobileArcaneLocks.owner(target);
        return owner != null && !owner.equals(player.getUniqueID()) && !MobileArcaneLocks.bypass(player) ? NOT_YOUR_LOCK
            : null;
    }

    /** Only a block with a tile entity to seal; on the server, not one sealed by someone else. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        java.util.List<net.minecraft.tileentity.TileEntity> tiles = ArcaneLocks
            .connected(context.getWorld(), hit.blockX, hit.blockY, hit.blockZ);
        if (tiles.isEmpty()) return NOTHING_IN_REACH;
        if (context.getWorld().isRemote || !(context.getCaster() instanceof EntityPlayer player)) return null;
        if (ArcaneLocks.bypass(player)) return null;
        for (net.minecraft.tileentity.TileEntity tile : tiles) {
            java.util.UUID owner = ArcaneLocks.owner(tile);
            if (owner != null && !owner.equals(player.getUniqueID())) return NOT_YOUR_LOCK;
        }
        return null;
    }

    /**
     * Lifts the caster's own lock where they look, for nothing, as a sneaking cast undoes what a spell made. Anyone
     * else's lock is left to an ordinary cast.
     */
    @Override
    public boolean undo(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0 || !Double.isFinite(range)) return false;
        SpellRayTrace trace = trace(context, range);
        MovingObjectPosition hit = trace.getHit();
        if (hit == null) return false;
        java.util.UUID caster = player.getUniqueID();
        boolean undone = false;
        if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY)
            undone = caster.equals(MobileArcaneLocks.owner(hit.entityHit))
                && MobileArcaneLocks.toggle(player, hit.entityHit);
        else if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            java.util.List<net.minecraft.tileentity.TileEntity> tiles = ArcaneLocks
                .connected(context.getWorld(), hit.blockX, hit.blockY, hit.blockZ);
            // A toggle unlocks what the first of them shows locked
            undone = !tiles.isEmpty() && caster.equals(ArcaneLocks.owner(tiles.get(0)))
                && ArcaneLocks.toggle(player, hit.blockX, hit.blockY, hit.blockZ);
        }
        if (undone) afterSuccessfulCast(context, trace);
        return undone;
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
