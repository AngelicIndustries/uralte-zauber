package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntitySnare;

public final class SnareBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.snare";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.4F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (refuseFooting(context.getWorld(), hit) != null) {
            return false;
        }
        int x = hit.blockX;
        int y = hit.blockY + 1;
        int z = hit.blockZ;
        if (!SpellBlockPlacement.place(context.getOrigin(), x, y, z, 1, ModBlocks.SNARE, 0)) {
            return false;
        }
        TileEntity tile = context.getWorld()
            .getTileEntity(x, y, z);
        if (!(tile instanceof TileEntitySnare snare)) {
            context.getWorld()
                .setBlockToAir(x, y, z);
            return false;
        }
        snare.initialize(
            context.getOwner(),
            (float) context.getProfile()
                .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
            context.getProfile()
                .base(BuiltInSpellProperties.EFFECT_STRENGTH));
        context.getWorld()
            .markBlockForUpdate(x, y, z);
        return true;
    }

    /** It is laid on the solid top of a block, where nothing stands that it couldn't replace; claims aside. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return refuseFooting(context.getWorld(), hit);
    }

    /** Why a snare couldn't be laid on this face, or null. */
    private static String refuseFooting(net.minecraft.world.World world, MovingObjectPosition hit) {
        if (hit.sideHit != ForgeDirection.UP.ordinal()) return "message.uraltezauber.cast.top_face";
        if (!world.isSideSolid(hit.blockX, hit.blockY, hit.blockZ, ForgeDirection.UP))
            return "message.uraltezauber.cast.solid_ground";
        Block existing = world.getBlock(hit.blockX, hit.blockY + 1, hit.blockZ);
        return existing.isReplaceable(world, hit.blockX, hit.blockY + 1, hit.blockZ) ? null
            : "message.uraltezauber.cast.occupied";
    }

    /** It is laid on blocks alone: an entity in its line stops it short. */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return NOT_A_TARGET;
    }

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.SNARE,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
    }
}
