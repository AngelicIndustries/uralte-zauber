package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityArcaneMinion;
import industries.angelic.uraltezauber.common.entity.EntityIceGiant;
import industries.angelic.uraltezauber.common.entity.EntityPhoenix;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/** Shared bounded placement for the flying phoenix and the large ice giant. */
public final class SummonMasterCreatureBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    private final boolean flying;
    private final Function<World, ? extends EntityArcaneMinion> factory;

    public SummonMasterCreatureBehavior(boolean phoenix) {
        this(phoenix ? EntityPhoenix::new : EntityIceGiant::new, phoenix);
    }

    public SummonMasterCreatureBehavior(Function<World, ? extends EntityArcaneMinion> factory, boolean flying) {
        this.factory = java.util.Objects.requireNonNull(factory);
        this.flying = flying;
    }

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
        World world = context.getWorld();
        if (world.difficultySetting == EnumDifficulty.PEACEFUL) return false;
        int count = context.getProfile()
            .scale(BuiltInSpellProperties.MINION_COUNT, BuiltInSpellModifiers.MINION_COUNT, SpellRounding.FLOOR);
        int lifetime = context.getProfile()
            .scale(BuiltInSpellProperties.MINION_LIFETIME, BuiltInSpellModifiers.MINION_LIFETIME, SpellRounding.FLOOR);
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        double health = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.MINION_HEALTH);
        if (count <= 0 || count > 64
            || lifetime <= 0
            || radius < 0
            || radius > 32
            || !Double.isFinite(radius)
            || health <= 0
            || !Double.isFinite(health)
            || !Double.isFinite(potency)) return false;
        double cx = context.hasCaster() ? context.requireCaster().posX : context.getX();
        double cy = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double cz = context.hasCaster() ? context.requireCaster().posZ : context.getZ();
        List<Vec3> spots = spots(world, cx, cy, cz, (int) Math.ceil(radius), count);
        if (spots.size() != count) return false;
        float yaw = context.hasCaster() ? context.requireCaster().rotationYaw
            : (float) Math.toDegrees(Math.atan2(-context.getDirection().xCoord, context.getDirection().zCoord));
        List<EntityArcaneMinion> pending = new ArrayList<>();
        for (Vec3 spot : spots) {
            EntityArcaneMinion minion = factory.apply(world);
            minion.initialize(context.getOwner(), lifetime, potency, health);
            minion.setPosition(spot.xCoord, spot.yCoord, spot.zCoord);
            align(minion, yaw);
            pending.add(minion);
        }
        for (EntityArcaneMinion minion : pending) if (!world.spawnEntityInWorld(minion)) {
            pending.forEach(EntityArcaneMinion::setDead);
            return false;
        }
        SpellBehaviorEffects.summoned(context, pending);
        SpellBehaviorEffects.playSound(
            context,
            "uraltezauber:spell." + context.getProfile()
                .getDefinition()
                .getId()
                .getResourcePath(),
            1,
            1);
        return true;
    }

    static void align(net.minecraft.entity.EntityLivingBase entity, float yaw) {
        entity.rotationYaw = entity.prevRotationYaw = entity.rotationYawHead = entity.prevRotationYawHead = entity.renderYawOffset = entity.prevRenderYawOffset = yaw;
    }

    /**
     * Where {@code count} of the creature would stand around a point, in the order the cast takes them: each clear of
     * blocks, bodies, liquid and the others. Fewer where room runs out, and none where the chunks around are not all
     * loaded.
     */
    private List<Vec3> spots(World world, double cx, double cy, double cz, int range, int count) {
        // Never generate chunks while searching for summons.
        if (!world.checkChunksExist(
            MathHelper.floor_double(cx) - range - 2,
            0,
            MathHelper.floor_double(cz) - range - 2,
            MathHelper.floor_double(cx) + range + 2,
            world.getHeight() - 1,
            MathHelper.floor_double(cz) + range + 2)) return Collections.emptyList();
        List<Vec3> candidates = new ArrayList<>();
        if (flying) {
            for (int x = -range; x <= range; x++) for (int z = -range; z <= range; z++)
                candidates.add(Vec3.createVectorHelper(Math.floor(cx) + x + 0.5, cy + 2, Math.floor(cz) + z + 0.5));
            Collections.shuffle(candidates, world.rand);
        } else {
            List<MinionSpawnFinder.SpawnPosition> floors = MinionSpawnFinder
                .find(world, cx, cy, cz, range, (range * 2 + 1) * (range * 2 + 1));
            for (var floor : floors)
                candidates.add(Vec3.createVectorHelper(floor.x() + 0.5, floor.y(), floor.z() + 0.5));
        }
        List<Vec3> spots = new ArrayList<>();
        if (candidates.isEmpty()) return spots;
        List<AxisAlignedBB> taken = new ArrayList<>();
        // One creature, never spawned, sized and moved to each spot in turn
        EntityArcaneMinion probe = factory.apply(world);
        for (Vec3 point : candidates) {
            probe.setPosition(point.xCoord, point.yCoord, point.zCoord);
            AxisAlignedBB body = probe.boundingBox;
            if (body.minY < 0 || body.maxY >= world.getHeight()
                || !world.getCollidingBoundingBoxes(probe, body)
                    .isEmpty()
                || !world.checkNoEntityCollision(body)
                || world.isAnyLiquid(body)
                || taken.stream()
                    .anyMatch(body::intersectsWith))
                continue;
            taken.add(body.copy());
            spots.add(point);
            if (spots.size() == count) break;
        }
        return spots;
    }

    /** No creature answers a summons in peace, nor one without room for all it calls, and nothing is drawn for it. */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        if (caster.worldObj.difficultySetting == net.minecraft.world.EnumDifficulty.PEACEFUL)
            return Price.refused("message.uraltezauber.cast.peaceful");
        ResolvedSpellProfile resolved = ResolvedSpellProfile.resolve(definition, profile.modifiers(notch));
        int count = resolved
            .scale(BuiltInSpellProperties.MINION_COUNT, BuiltInSpellModifiers.MINION_COUNT, SpellRounding.FLOOR);
        double radius = resolved.scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (count <= 0 || count > 64 || radius < 0 || radius > 32 || !Double.isFinite(radius)) return Price.DIAL;
        return spots(caster.worldObj, caster.posX, caster.boundingBox.minY, caster.posZ, (int) Math.ceil(radius), count)
            .size() < count ? Price.refused("message.uraltezauber.cast.no_room") : Price.DIAL;
    }
}
