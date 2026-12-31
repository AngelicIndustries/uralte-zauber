package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.entity.EntityMagicConstruct;
import industries.angelic.uraltezauber.common.entity.EntityRingOfFire;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.spell.RingOfFireStats;

/** Official floor-bound construct behavior for Ring of Fire. */
public final class RingOfFireBehavior implements SpellBehavior, PricedSpell {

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
        if (EntityMagicConstruct.anyStanding(overlaps(ring)) || !world.spawnEntityInWorld(ring)) {
            return false;
        }
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }

    /** The rings standing where {@code ring} would. */
    @SuppressWarnings("unchecked")
    private static List<EntityRingOfFire> overlaps(EntityRingOfFire ring) {
        return ring.worldObj.getEntitiesWithinAABB(EntityRingOfFire.class, ring.boundingBox);
    }

    /**
     * Only from firm ground, and not over a ring that stands, but the caster's own sustained one, which a recast
     * replaces; nothing is drawn otherwise.
     */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        if (!caster.onGround) return Price.refused("message.uraltezauber.cast.airborne");
        RingOfFireStats stats = RingOfFireStats
            .resolve(ResolvedSpellProfile.resolve(definition, profile.modifiers(notch)));
        if (!stats.isSupported()) return Price.DIAL;
        // Where the cast raises it, at its caster's feet: a client's own player stands its yOffset below its posY
        EntityRingOfFire ring = new EntityRingOfFire(
            caster.worldObj,
            SpellOwnership.resolve(caster),
            caster.posX,
            caster.posY - caster.yOffset,
            caster.posZ,
            stats);
        return EntityMagicConstruct.anyStandingAhead(overlaps(ring), caster, definition.getId())
            ? Price.refused("message.uraltezauber.cast.occupied")
            : Price.DIAL;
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
