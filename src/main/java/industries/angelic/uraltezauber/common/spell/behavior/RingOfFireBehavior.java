package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.entity.EntityRingOfFire;
import industries.angelic.uraltezauber.common.spell.RingOfFireStats;

/** Official floor-bound construct behavior for Ring of Fire. */
public final class RingOfFireBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.ring_of_fire";

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        RingOfFireStats stats = RingOfFireStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        World world = context.getWorld();
        double x;
        double y;
        double z;
        if (context.hasCaster()) {
            EntityLivingBase caster = context.requireCaster();
            if (!caster.onGround) {
                return false;
            }
            x = caster.posX;
            y = caster.posY;
            z = caster.posZ;
        } else {
            Integer floor = nearestFloor(
                world,
                MathHelper.floor_double(context.getX()),
                MathHelper.floor_double(context.getY()),
                MathHelper.floor_double(context.getZ()));
            if (floor == null) {
                return false;
            }
            x = context.getX();
            y = floor;
            z = context.getZ();
        }

        EntityRingOfFire ring = new EntityRingOfFire(world, context.getOwner(), x, y, z, stats);
        List<EntityRingOfFire> overlaps = world.getEntitiesWithinAABB(EntityRingOfFire.class, ring.boundingBox);
        if (industries.angelic.uraltezauber.common.entity.EntityMagicConstruct.anyStanding(overlaps)
            || !world.spawnEntityInWorld(ring)) {
            return false;
        }
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }

    /** Ports Wizardry's lower-first, double-sided one-block floor scan. */
    static Integer nearestFloor(World world, int x, int originY, int z) {
        Integer surface = null;
        int currentBest = Integer.MAX_VALUE;
        for (int offset = -1; offset <= 1 && offset < currentBest; offset++) {
            int y = originY + offset;
            if (blocksMovement(world, x, y, z) && !blocksMovement(world, x, y + 1, z)) {
                surface = y + 1;
                currentBest = Math.abs(offset);
            }
        }
        return surface;
    }

    private static boolean blocksMovement(World world, int x, int y, int z) {
        Material material = world.getBlock(x, y, z)
            .getMaterial();
        return material.blocksMovement();
    }
}
