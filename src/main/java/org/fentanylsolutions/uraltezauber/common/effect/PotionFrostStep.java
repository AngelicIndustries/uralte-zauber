package org.fentanylsolutions.uraltezauber.common.effect;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityExpiringSpellBlock;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityObsidianCrust;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityTransientIce;

/** Frost Walker-equivalent surface freezing, refreshing the path beneath an active caster. */
public final class PotionFrostStep extends PotionSynchronizedMagic {

    private final Map<EntityLivingBase, Long> cells = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    public PotionFrostStep(int id) {
        super(id, false, 0x6d9fee, "frost_step");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase living, int amplifier) {
        var world = living.worldObj;
        if (world == null) return;
        if (world.isRemote) {
            UralteZauber.proxy.updateFrostStep(living);
            return;
        }
        if (!living.onGround) return;
        int x = MathHelper.floor_double(living.posX), y = MathHelper.floor_double(living.boundingBox.minY),
            z = MathHelper.floor_double(living.posZ);
        long cell = ((long) x & 0x3ffffffL) << 38 | ((long) z & 0x3ffffffL) << 12 | (y & 0xfff);
        Long previous = cells.put(living, cell);
        boolean newCell = previous == null || previous.longValue() != cell;
        // Standing still only needs the support footprint, not the entire upgraded freezing radius.
        if (!newCell && living.ticksExisted % 10 != 0) return;
        int radius = newCell ? radius(amplifier) : 1;
        var owner = SpellOwnership.resolve(living);
        var origin = SpellCastOrigin.entity(living, owner);
        // A Nether Ice Core's wearer hardens lava too
        boolean lava = newCell && living instanceof EntityPlayer player
            && ArtefactAccess.isActive(player, ModItems.CHARM_LAVA_WALKING);
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            int px = x + dx, pz = z + dz, py = y - 1;
            double rx = px + .5 - living.posX, ry = py + .5 - living.boundingBox.minY, rz = pz + .5 - living.posZ;
            if (rx * rx + ry * ry + rz * rz > radius * radius || py < 0
                || !world.blockExists(px, py, pz)
                || !world.blockExists(px, py + 1, pz)) continue;
            var block = world.getBlock(px, py, pz);
            var tile = world.getTileEntity(px, py, pz);
            if ((block == ModBlocks.FROSTED_PATH || block == ModBlocks.OBSIDIAN_CRUST)
                && tile instanceof TileEntityExpiringSpellBlock frozen) {
                if (frozen.getRemainingTicks(0) <= 40 && SpellBlockDamage.isAllowed(owner, world)
                    && SpellProtections.canEditBlock(owner, world, px, py, pz))
                    frozen.initialize(60 + world.rand.nextInt(61));
                continue;
            }
            if (!newCell || !world.isAirBlock(px, py + 1, pz)
                || world.getBlockMetadata(px, py, pz) != 0
                || tile != null) continue;
            if (block.getMaterial() == Material.water) {
                if (SpellBlockPlacement.place(origin, px, py, pz, 1, ModBlocks.FROSTED_PATH, 0)
                    && world.getTileEntity(px, py, pz) instanceof TileEntityTransientIce ice)
                    ice.configure(owner, 60 + world.rand.nextInt(61), 0, 0, 0);
            } else if (lava && block.getMaterial() == Material.lava) {
                if (SpellBlockPlacement.place(origin, px, py, pz, 1, ModBlocks.OBSIDIAN_CRUST, 0)
                    && world.getTileEntity(px, py, pz) instanceof TileEntityObsidianCrust crust)
                    crust.initialize(60 + world.rand.nextInt(61));
            }
        }
    }

    public static int radius(int amplifier) {
        return Math.max(1, Math.min(16, 2 + Math.min(255, amplifier)));
    }

    @Override
    public void applyAttributesModifiersToEntity(EntityLivingBase entity, BaseAttributeMap attributes, int amplifier) {
        cells.remove(entity);
        super.applyAttributesModifiersToEntity(entity, attributes, amplifier);
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, BaseAttributeMap attributes,
        int amplifier) {
        cells.remove(entity);
        super.removeAttributesModifiersFromEntity(entity, attributes, amplifier);
    }
}
