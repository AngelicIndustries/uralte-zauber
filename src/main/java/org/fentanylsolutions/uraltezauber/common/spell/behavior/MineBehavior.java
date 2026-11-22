package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockBreaking;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class MineBehavior extends RaySpellBehavior {

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        // Its own tool level, which mana raises, then any a potent wand of old adds
        int level = context.getProfile()
            .base(BuiltInSpellProperties.HARVEST_LEVEL) + harvestLevel(potency);
        double blast = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.BLAST_RADIUS);
        double radius = miningRadius(blast);
        int extent = (int) Math.ceil(radius);
        boolean broken = false;
        var world = context.getWorld();
        // A Moonstone Orb makes every block drop itself
        boolean silkTouch = context.getOwner()
            .getEntity() instanceof EntityPlayer player && ArtefactAccess.isActive(player, ModItems.CHARM_SILK_TOUCH);
        for (int dx = -extent; dx <= extent; dx++)
            for (int dy = -extent; dy <= extent; dy++) for (int dz = -extent; dz <= extent; dz++) {
                if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                int x = hit.blockX + dx, y = hit.blockY + dy, z = hit.blockZ + dz;
                if (!world.blockExists(x, y, z)) continue;
                var block = world.getBlock(x, y, z);
                int meta = world.getBlockMetadata(x, y, z);
                if (level < 3 && block.getHarvestLevel(meta) > level) continue;
                broken |= SpellBlockBreaking.breakWithDrops(context.getOwner(), world, x, y, z, silkTouch);
            }
        return broken;
    }

    static int harvestLevel(double potency) {
        int level = (int) Math
            .floor((potency - 1) / Math.max(0.001, GameplayConfig.elementalWandPotencyIncreasePerTier) + 0.5);
        return Math.max(0, level > 0 ? level - 1 : level);
    }

    static double miningRadius(double blast) {
        int upgrades = (int) Math.floor((blast - 1) / Math.max(0.001, GameplayConfig.blastIncreasePerLevel) + 0.5);
        return Math.min(8, 0.5 + 0.73 * Math.max(0, upgrades));
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.MINE,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.mine", 0.7F, 1.1F);
    }
}
