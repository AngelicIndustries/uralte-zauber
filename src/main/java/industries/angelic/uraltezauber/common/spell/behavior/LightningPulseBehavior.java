package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.spell.LightningPulseStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official grounded spherical shock pulse and horizontal repulsion. */
public final class LightningPulseBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    private static final String SPARK_SOUND = UralteZauber.MODID + ":spell.lightning_pulse.spark";
    private static final String EXPLOSION_SOUND = UralteZauber.MODID + ":spell.lightning_pulse.explosion";
    private static final double VISUAL_GROUND_OFFSET = 0.005;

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
        LightningPulseStats stats = LightningPulseStats.resolve(context.getProfile());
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
            Integer floor = RingOfFireBehavior.nearestFloor(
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

        double radius = stats.getEffectRadius();
        AxisAlignedBB area = AxisAlignedBB
            .getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        List<EntityLivingBase> targets = world.getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = radius * radius;
        for (EntityLivingBase target : targets) {
            if (target == context.getCaster() || target == context.getOwner()
                .getEntity() || !isWithinRadius(target, x, y, z, radiusSquared)) {
                continue;
            }
            SpellDamage.attackDirectWithoutKnockback(
                SpellIds.LIGHTNING_PULSE,
                context.getOwner(),
                target,
                (float) stats.getDamage(),
                SpellDamageType.SHOCK);
            if (SpellMovement.canMove(context, target)) {
                repel(target, x, z, stats.getRepulsionVelocity());
            }
        }

        UralteZauberNetwork
            .sendSpellAreaEffect(SpellIds.LIGHTNING_PULSE, world, x, y + VISUAL_GROUND_OFFSET, z, radius);
        SpellBehaviorEffects.playSound(context, SPARK_SOUND, 2, 1);
        SpellBehaviorEffects.playSound(context, EXPLOSION_SOUND, 2, 1);
        return true;
    }

    static boolean isWithinRadius(EntityLivingBase target, double x, double y, double z, double radiusSquared) {
        return target.getDistanceSq(x, y, z) <= radiusSquared;
    }

    static Vec3 calculateRepulsion(double centreX, double centreZ, double targetX, double targetZ,
        double repulsionVelocity) {
        double x = targetX - centreX;
        double z = targetZ - centreZ;
        double lengthSquared = x * x + z * z;
        if (!Double.isFinite(lengthSquared) || lengthSquared < 1.0E-12) {
            return null;
        }
        double multiplier = repulsionVelocity / Math.sqrt(lengthSquared);
        return Vec3.createVectorHelper(x * multiplier, 0, z * multiplier);
    }

    private static void repel(EntityLivingBase target, double centreX, double centreZ, double repulsionVelocity) {
        Vec3 velocity = calculateRepulsion(centreX, centreZ, target.posX, target.posZ, repulsionVelocity);
        if (velocity == null) {
            return;
        }
        target.motionX = velocity.xCoord;
        target.motionY = 0;
        target.motionZ = velocity.zCoord;
        target.velocityChanged = true;
        if (target instanceof EntityPlayerMP player) {
            player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
        }
    }

    /** It needs firm ground under its caster, known before anything is drawn. */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        return caster.onGround ? Price.DIAL : Price.refused("message.uraltezauber.cast.airborne");
    }
}
