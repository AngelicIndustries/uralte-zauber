package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.entity.ActiveConstructs;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPocketWorkbench;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.world.ActiveConstructData.ConstructType;

/** Places Uralte Zauber's persistent, in-world adaptation of Pocket Workbench. */
public final class PocketWorkbenchBehavior implements SpellBehavior {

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
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) {
            return false;
        }
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0) {
            return false;
        }
        SpellRayTrace trace = RayCasting.traceBlocks(context.getOrigin(), range, false, false);
        MovingObjectPosition hit = trace.getHit();
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || hit.sideHit != ForgeDirection.UP.ordinal()
            || !context.getWorld()
                .isSideSolid(hit.blockX, hit.blockY, hit.blockZ, ForgeDirection.UP)
            || !SpellProtections
                .canEditBlock(context.getOwner(), context.getWorld(), hit.blockX, hit.blockY, hit.blockZ)) {
            return false;
        }

        int rotation = MathHelper.floor_double(player.rotationYaw * 4 / 360 + 0.5) & 3;
        EntityPocketWorkbench workbench = new EntityPocketWorkbench(
            context.getWorld(),
            context.getOwner(),
            hit.blockX + 0.5,
            hit.blockY + 1.001,
            hit.blockZ + 0.5,
            rotation);
        List<EntityPocketWorkbench> overlaps = context.getWorld()
            .getEntitiesWithinAABB(EntityPocketWorkbench.class, workbench.boundingBox);
        if (ActiveConstructs.hasForeignOverlap(
            overlaps,
            context.getOwner()
                .getId())
            || !context.getWorld()
                .spawnEntityInWorld(workbench)) {
            return false;
        }
        ActiveConstructs.activate(workbench, ConstructType.POCKET_WORKBENCH);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }
}
