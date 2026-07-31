package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Facing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityExpiringSpellBlock;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityMagicLight;

/**
 * Official block-only Light ray with a max-range free-air fallback.
 */
public final class LightBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.light";

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        if (origin.hasCaster()) {
            return source != SpellCastSource.NPC;
        }
        return source == SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0) {
            return false;
        }

        SpellRayTrace trace = RayCasting.traceBlocks(context.getOrigin(), range, false, true);
        MovingObjectPosition hit = trace.getHit();
        int x;
        int y;
        int z;
        int placementSide;
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            x = hit.blockX + Facing.offsetsXForSide[hit.sideHit];
            y = hit.blockY + Facing.offsetsYForSide[hit.sideHit];
            z = hit.blockZ + Facing.offsetsZForSide[hit.sideHit];
            placementSide = hit.sideHit;
        } else {
            Vec3 direction = context.getDirection();
            x = MathHelper.floor_double(context.getX() + direction.xCoord * range);
            y = MathHelper.floor_double(context.getY() + direction.yCoord * range);
            z = MathHelper.floor_double(context.getZ() + direction.zCoord * range);
            placementSide = ForgeDirection.UP.ordinal();
        }

        if (!context.getWorld()
            .isAirBlock(x, y, z)
            || !SpellBlockPlacement.place(context.getOrigin(), x, y, z, placementSide, ModBlocks.MAGIC_LIGHT, 0)) {
            return false;
        }

        TileEntity tile = context.getWorld()
            .getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityMagicLight light)) {
            context.getWorld()
                .setBlockToAir(x, y, z);
            return false;
        }
        int lifetime = context.getCaster() instanceof EntityPlayer player
            && ArtefactAccess.isActive(player, ModItems.CHARM_LIGHT) ? TileEntityExpiringSpellBlock.PERMANENT
                : context.getProfile()
                    .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (lifetime == 0) {
            context.getWorld()
                .setBlockToAir(x, y, z);
            return false;
        }
        light.initialize(lifetime);
        playSound(context);
        return true;
    }

    private static void playSound(SpellCastContext context) {
        float pitch = 1.2F + context.getWorld().rand.nextFloat() * 0.3F;
        if (context.hasCaster()) {
            context.getWorld()
                .playSoundAtEntity(context.requireCaster(), CAST_SOUND, 1, pitch);
        } else {
            context.getWorld()
                .playSoundEffect(context.getX(), context.getY(), context.getZ(), CAST_SOUND, 1, pitch);
        }
    }
}
