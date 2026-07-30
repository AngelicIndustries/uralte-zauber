package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntitySnare;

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
        if (hit.sideHit != ForgeDirection.UP.ordinal() || !context.getWorld()
            .isSideSolid(hit.blockX, hit.blockY, hit.blockZ, ForgeDirection.UP)) {
            return false;
        }
        int x = hit.blockX;
        int y = hit.blockY + 1;
        int z = hit.blockZ;
        Block existing = context.getWorld()
            .getBlock(x, y, z);
        if (!existing.isReplaceable(context.getWorld(), x, y, z)
            || !SpellBlockPlacement.place(context.getCaster(), context.getWorld(), x, y, z, 1, ModBlocks.SNARE, 0)) {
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
            context.getCaster(),
            (float) context.getProfile()
                .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR),
            context.getProfile()
                .getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        context.getWorld()
            .markBlockForUpdate(x, y, z);
        return true;
    }

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.SNARE,
            RayCasting.visualTrace(context.getCaster(), trace),
            context.getWorld().provider.dimensionId);
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        context.getWorld()
            .playSoundAtEntity(context.getCaster(), CAST_SOUND, CAST_SOUND_VOLUME, pitch);
    }
}
