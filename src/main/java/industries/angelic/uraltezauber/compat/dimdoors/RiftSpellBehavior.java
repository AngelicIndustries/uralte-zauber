package industries.angelic.uraltezauber.compat.dimdoors;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.dimdev.dimdoors.api.DimDoorsLinks;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockDamage;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.behavior.RaySpellBehavior;

/**
 * A spell cast at a Dimensional Doors rift with a link, as the rift tools are used. When it finds none, nearby rift
 * cores light up for the caster, as they do for the tools.
 */
abstract class RiftSpellBehavior extends RaySpellBehavior {

    /** Acts on the rift at the block; false if it can't. */
    protected abstract boolean onRift(SpellCastContext context, EntityPlayer player, World world, int x, int y, int z,
        MovingObjectPosition hit);

    /** Whether spell protections, and the player's own permissions, let the player change the block. */
    static boolean mayEdit(SpellCastContext context, EntityPlayer player, World world, int x, int y, int z, int side) {
        return SpellBlockDamage.isAllowed(context.getOwner(), world)
            && SpellProtections.canEditBlock(context.getOwner(), world, x, y, z)
            && player.capabilities.allowEdit
            && world.canMineBlock(player, x, y, z)
            && player.canPlayerEdit(x, y, z, side, player.getHeldItem());
    }

    static void tell(EntityPlayer player, String translationKey) {
        if (player instanceof EntityPlayerMP serverPlayer)
            UralteZauberNetwork.sendStatusMessage(serverPlayer, translationKey);
    }

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    /** Rifts only stop a ray that stops at liquids, as when the rift tools are used. */
    @Override
    protected boolean hitLiquids() {
        return true;
    }

    /** Rifts have no collision box either. */
    @Override
    protected boolean ignoreUncollidables() {
        return false;
    }

    /** A rift that refuses the spell is no miss: its cores needn't light up. */
    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return onMiss(context, trace);
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        World world = context.getWorld();
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        if (!DimDoorsLinks.isRift(world, x, y, z) || !DimDoorsLinks.hasLink(world, x, y, z))
            return onMiss(context, trace);
        return mayEdit(context, player, world, x, y, z, hit.sideHit) && onRift(context, player, world, x, y, z, hit);
    }

    /** Finding no rift, it lights up the cores nearby: that is something done, and paid for. */
    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        if (context.getCaster() instanceof EntityPlayerMP player) UralteZauberNetwork.sendRiftCores(player);
        return true;
    }

    @Override
    protected String refuseMiss(SpellCastContext context, SpellRayTrace trace) {
        return null;
    }

    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return null;
    }

    /** A rift it may not change, or one it has nothing to do to; only the server knows the rifts' links. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        World world = context.getWorld();
        if (world.isRemote || !(context.getCaster() instanceof EntityPlayer player)) return null;
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        if (!DimDoorsLinks.isRift(world, x, y, z) || !DimDoorsLinks.hasLink(world, x, y, z)) return null;
        if (!mayEdit(context, player, world, x, y, z, hit.sideHit)) return NOT_A_TARGET;
        return refuseRift(world, x, y, z);
    }

    /** Why this rift needs nothing done, as a message key; null when the spell would act on it. */
    protected String refuseRift(World world, int x, int y, int z) {
        return null;
    }
}
