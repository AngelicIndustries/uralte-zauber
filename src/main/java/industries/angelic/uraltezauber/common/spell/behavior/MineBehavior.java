package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockBreaking;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
        int level = level(context.getProfile());
        double radius = radius(context.getProfile());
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
                if (!minable(world, x, y, z, level)) continue;
                broken |= SpellBlockBreaking.breakWithDrops(context.getOwner(), world, x, y, z, silkTouch);
            }
        return broken;
    }

    /**
     * Something in its reach it could break, claims aside: the struck block, else any other in its sphere, searched
     * only when the struck one is beyond it.
     */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        var world = context.getWorld();
        int level = level(context.getProfile());
        if (minable(world, hit.blockX, hit.blockY, hit.blockZ, level)) return null;
        double radius = radius(context.getProfile());
        int extent = (int) Math.ceil(radius);
        for (int dx = -extent; dx <= extent; dx++)
            for (int dy = -extent; dy <= extent; dy++) for (int dz = -extent; dz <= extent; dz++) {
                if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                if (minable(world, hit.blockX + dx, hit.blockY + dy, hit.blockZ + dz, level)) return null;
            }
        return world.getBlock(hit.blockX, hit.blockY, hit.blockZ)
            .getBlockHardness(world, hit.blockX, hit.blockY, hit.blockZ) < 0 ? "message.uraltezauber.cast.unbreakable"
                : "message.uraltezauber.cast.too_hard";
    }

    /** Its own tool level, which mana raises, then any a potent wand of old adds. */
    private static int level(ResolvedSpellProfile profile) {
        return profile.base(BuiltInSpellProperties.HARVEST_LEVEL) + harvestLevel(
            profile.getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
    }

    private static double radius(ResolvedSpellProfile profile) {
        return miningRadius(
            profile.getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS));
    }

    /** Whether a block is there that a tool of this level could break, claims aside. */
    private static boolean minable(World world, int x, int y, int z, int level) {
        if (!world.blockExists(x, y, z)) return false;
        var block = world.getBlock(x, y, z);
        if (block.isAir(world, x, y, z) || block.getBlockHardness(world, x, y, z) < 0) return false;
        return level >= 3 || block.getHarvestLevel(world.getBlockMetadata(x, y, z)) <= level;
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
