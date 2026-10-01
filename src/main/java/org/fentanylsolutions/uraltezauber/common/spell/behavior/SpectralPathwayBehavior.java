package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

/** Two-block-wide bridge; casting from an existing bridge cannot extend it indefinitely. */
public final class SpectralPathwayBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        World world = context.getWorld();
        int floorY = MathHelper.floor_double(player.boundingBox.minY - 0.01);
        int floorX = MathHelper.floor_double(player.posX), floorZ = MathHelper.floor_double(player.posZ);
        if (!player.onGround || world.isAirBlock(floorX, floorY, floorZ)
            || world.getBlock(floorX, floorY, floorZ) == ModBlocks.SPECTRAL_BLOCK) return false;
        int length = context.getProfile()
            .scale(BuiltInSpellProperties.LENGTH, BuiltInSpellModifiers.RANGE, SpellRounding.FLOOR);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (length < 1 || length > 256 || duration < 1) return false;
        int direction = MathHelper.floor_double(player.rotationYaw * 4 / 360 + 0.5) & 3;
        int dx = direction == 1 ? -1 : direction == 3 ? 1 : 0;
        int dz = direction == 0 ? 1 : direction == 2 ? -1 : 0;
        int x = (int) Math.round(player.posX), z = (int) Math.round(player.posZ);
        int start = dx > 0 || dz > 0 ? -1 : 0;
        boolean placed = false;
        for (int i = 0; i < length; i++) {
            for (int width = 0; width < 2; width++) {
                int bx = x + dx * (start + i) - (dz == 0 ? 0 : width);
                int bz = z + dz * (start + i) - (dx == 0 ? 0 : width);
                if (!world.blockExists(bx, floorY, bz) || world.getTileEntity(bx, floorY, bz) != null
                    || !world.getBlock(bx, floorY, bz)
                        .isReplaceable(world, bx, floorY, bz))
                    continue;
                if (SpellBlockPlacement.place(context.getOrigin(), bx, floorY, bz, 1, ModBlocks.SPECTRAL_BLOCK, 0)) {
                    ((TileEntityExpiringSpellBlock) world.getTileEntity(bx, floorY, bz)).initialize(duration);
                    placed = true;
                }
            }
        }
        if (placed) SpellBehaviorEffects.playSound(context, "uraltezauber:spell.spectral_pathway", 1, 1);
        return placed;
    }
}
