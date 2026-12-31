package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.entity.EntitySpellShulkerBullet;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class ShulkerBulletBehavior implements SpellBehavior, PricedSpell {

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
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        double damage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(range) || range <= 0
            || range > 128
            || !Double.isFinite(damage)
            || damage > Float.MAX_VALUE) return false;
        double x = context.getX(), y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY(),
            z = context.getZ();
        EntityLivingBase target = nearestTarget(
            context.getWorld(),
            context.getCaster(),
            context.getOwner(),
            x,
            y,
            z,
            range);
        if (target == null) return false;
        EntitySpellShulkerBullet bullet = new EntitySpellShulkerBullet(context.getWorld());
        if (context.hasCaster()) {
            x = MathHelper.floor_double(x) + .5;
            y = MathHelper.floor_double(y) + .5;
            z = MathHelper.floor_double(z) + .5;
        }
        bullet.initialize(context.getOwner(), x, y, z, 600, .15625, (float) damage, 0);
        var look = context.getDirection();
        ForgeDirection direction = context.hasCaster() ? ForgeDirection.UP
            : Math.abs(look.yCoord) > .5 ? ForgeDirection.UP
                : Math.abs(look.xCoord) > .5 ? ForgeDirection.EAST : ForgeDirection.SOUTH;
        bullet.aim(
            target,
            direction,
            context.getProfile()
                .base(BuiltInSpellProperties.EFFECT_DURATION),
            context.getProfile()
                .base(BuiltInSpellProperties.EFFECT_STRENGTH));
        if (!context.getWorld()
            .spawnEntityInWorld(bullet)) return false;
        SpellBehaviorEffects.playSound(
            context,
            EtFuturumAssets.soundOrFallback(EtFuturumAssets.SHULKER_SHOOT, "uraltezauber:spell.shulker_bullet"),
            2,
            1);
        return true;
    }

    /**
     * The nearest creature within {@code range} of a point for a bullet to chase: alive, not its caster, and one its
     * owner may affect. Only the server knows whom an owner may affect: a client takes any.
     */
    private static EntityLivingBase nearestTarget(World world, EntityLivingBase caster, OwnerIdentity owner, double x,
        double y, double z, double range) {
        EntityLivingBase target = null;
        double nearest = range * range;
        for (Object object : world.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(x - range, y - range, z - range, x + range, y + range, z + range))) {
            EntityLivingBase candidate = (EntityLivingBase) object;
            double distance = candidate.getDistanceSq(x, y, z);
            if (candidate != caster && candidate.isEntityAlive()
                && distance <= nearest
                && (world.isRemote || SpellDamage.canAffect(owner, candidate))) {
                target = candidate;
                nearest = distance;
            }
        }
        return target;
    }

    /** Not with no creature in range for the bullet to chase; nothing is drawn for it. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        double range = ResolvedSpellProfile.resolve(definition, profile.modifiers(notch))
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(range) || range <= 0 || range > 128) return Price.DIAL;
        EntityLivingBase target = nearestTarget(
            caster.worldObj,
            caster,
            SpellOwnership.resolve(caster),
            caster.posX,
            caster.boundingBox.minY,
            caster.posZ,
            range);
        return target == null ? Price.refused("message.uraltezauber.cast.nothing_in_reach") : Price.DIAL;
    }
}
