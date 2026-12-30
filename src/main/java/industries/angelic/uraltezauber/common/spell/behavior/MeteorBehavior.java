package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.entity.EntityMeteor;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class MeteorBehavior implements SpellBehavior, PricedSpell, AimedSpell {

    @Override
    public SpellRayTrace aim(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch,
        float partial) {
        if (ArtefactAccess.isActive(caster, ModItems.RING_METEOR)) return null;
        return AimedSpell.blocks(caster, AimedSpell.range(definition, profile, notch), false, true, partial);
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
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        SpellRayTrace ray = aim(caster, definition, profile, notch, 1);
        if (ray == null) return Price.DIAL;
        MovingObjectPosition hit = ray.getHit();
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK)
            return Price.refused("message.uraltezauber.cast.nothing_in_reach");
        return caster.worldObj.canBlockSeeTheSky(hit.blockX, hit.blockY + 1, hit.blockZ) ? Price.DIAL
            : Price.refused("message.uraltezauber.cast.no_sky");
    }

    @Override
    public boolean cast(SpellCastContext context) {
        float strength = (float) context.getProfile()
            .scale(BuiltInSpellProperties.EXPLOSION_POWER, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Float.isFinite(strength) || strength < 0 || strength > 32) return false;
        EntityMeteor meteor;
        if (context.getCaster() instanceof EntityPlayer player
            && ArtefactAccess.isActive(player, ModItems.RING_METEOR)) {
            // This mode doesn't need a block target or open sky; gravity/drag and impact remain shared.
            meteor = aimedMeteor(context, strength);
            if (meteor == null) return false;
        } else {
            double range = context.getProfile()
                .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
            if (range <= 0) return false;
            MovingObjectPosition hit = RayCasting.trace(context.getOrigin(), range, false, true, 0, true)
                .getHit();
            if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
                || !context.getWorld()
                    .canBlockSeeTheSky(hit.blockX, hit.blockY + 1, hit.blockZ))
                return false;
            meteor = new EntityMeteor(
                context.getWorld(),
                context.getOwner(),
                hit.blockX + .5,
                hit.blockY + 50,
                hit.blockZ + .5,
                strength);
        }
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(meteor);
        if (spawned) SpellBehaviorEffects.playSound(context, "uraltezauber:spell.meteor", 3, 1);
        return spawned;
    }

    public static java.util.List<Vec3> ringPath(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile,
        int notch, float partial) {
        SpellCastContext context = RaySpellBehavior.lookAhead(caster, definition, profile, notch, partial);
        Vec3 motion = ringMotion(context);
        if (motion == null) return java.util.Collections.emptyList();
        return EntityMeteor
            .trajectory(caster, Vec3.createVectorHelper(context.getX(), context.getY(), context.getZ()), motion);
    }

    private static Vec3 ringMotion(SpellCastContext context) {
        double speed = 2 * context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(speed) || speed <= 0 || speed > 128) return null;
        Vec3 direction = context.getDirection();
        return Vec3.createVectorHelper(direction.xCoord * speed, direction.yCoord * speed, direction.zCoord * speed);
    }

    static EntityMeteor aimedMeteor(SpellCastContext context, float strength) {
        Vec3 motion = ringMotion(context);
        if (motion == null) return null;
        EntityMeteor meteor = new EntityMeteor(
            context.getWorld(),
            context.getOwner(),
            context.getX(),
            context.getY(),
            context.getZ(),
            strength);
        meteor.motionX = motion.xCoord;
        meteor.motionY = motion.yCoord;
        meteor.motionZ = motion.zCoord;
        return meteor;
    }
}
