package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.entity.ActiveConstructs;
import industries.angelic.uraltezauber.common.entity.EntityPocketWorkbench;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.world.ActiveConstructData.ConstructType;

/** Places Uralte Zauber's persistent, in-world adaptation of Pocket Workbench. */
public final class PocketWorkbenchBehavior implements SpellBehavior, PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.pocket_workbench";

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.getCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return source != SpellCastSource.NPC && source != SpellCastSource.DISPENSER && supportsOrigin(origin);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) {
            return false;
        }
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0) {
            return false;
        }
        MovingObjectPosition hit = struck(context, range);
        if (hit == null || refuseFooting(context, hit) != null) {
            return false;
        }

        EntityPocketWorkbench workbench = workbench(context, player, hit);
        if (crowded(workbench, context) || !context.getWorld()
            .spawnEntityInWorld(workbench)) {
            return false;
        }
        ActiveConstructs.activate(workbench, ConstructType.POCKET_WORKBENCH);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }

    /** The block a cast in this context strikes, or null where it strikes none in reach. */
    private static MovingObjectPosition struck(SpellCastContext context, double range) {
        MovingObjectPosition hit = RayCasting.traceBlocks(context.getOrigin(), range, false, false)
            .getHit();
        return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? hit : null;
    }

    /** Why a workbench couldn't stand on this face, or null: it needs the solid top of a block it may build on. */
    private static String refuseFooting(SpellCastContext context, MovingObjectPosition hit) {
        var world = context.getWorld();
        if (hit.sideHit != ForgeDirection.UP.ordinal()) return "message.uraltezauber.cast.top_face";
        if (!world.isSideSolid(hit.blockX, hit.blockY, hit.blockZ, ForgeDirection.UP))
            return "message.uraltezauber.cast.solid_ground";
        // Claims and locks are known to the server alone
        if (!world.isRemote
            && !SpellProtections.canEditBlock(context.getOwner(), world, hit.blockX, hit.blockY, hit.blockZ))
            return "message.uraltezauber.cast.protected";
        return null;
    }

    /** The workbench a cast in this context sets on the block, facing its caster, not yet in the world. */
    private static EntityPocketWorkbench workbench(SpellCastContext context, EntityPlayer player,
        MovingObjectPosition hit) {
        int rotation = MathHelper.floor_double(player.rotationYaw * 4 / 360 + 0.5) & 3;
        return new EntityPocketWorkbench(
            context.getWorld(),
            context.getOwner(),
            hit.blockX + 0.5,
            hit.blockY + 1.001,
            hit.blockZ + 0.5,
            rotation);
    }

    /** Whether someone else's workbench stands where {@code workbench} would; the caster's own gives way. */
    @SuppressWarnings("unchecked")
    private static boolean crowded(EntityPocketWorkbench workbench, SpellCastContext context) {
        List<EntityPocketWorkbench> overlaps = context.getWorld()
            .getEntitiesWithinAABB(EntityPocketWorkbench.class, workbench.boundingBox);
        return ActiveConstructs.hasForeignOverlap(
            overlaps,
            context.getOwner()
                .getId());
    }

    /** Only on the solid top of a block in reach, where no one else's workbench stands; nothing is drawn otherwise. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        SpellCastContext context = RaySpellBehavior.lookAhead(caster, definition, profile, notch);
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0 || !Double.isFinite(range)) return Price.DIAL;
        MovingObjectPosition hit = struck(context, range);
        if (hit == null) return Price.refused("message.uraltezauber.cast.nothing_in_reach");
        String refusal = refuseFooting(context, hit);
        if (refusal != null) return Price.refused(refusal);
        return crowded(workbench(context, caster, hit), context) ? Price.refused("message.uraltezauber.cast.occupied")
            : Price.DIAL;
    }
}
