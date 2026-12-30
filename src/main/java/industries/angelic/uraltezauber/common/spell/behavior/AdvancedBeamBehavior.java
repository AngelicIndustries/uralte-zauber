package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.effect.PotionEffectNetworkSync;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellEffectIds;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Guardian's slow pulse/air drain and Purification's fast radiant damage share only lifecycle and targeting. */
public final class AdvancedBeamBehavior extends ContinuousRaySpellBehavior implements PricedSpell {

    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        if (!guardian) return Price.DIAL;
        var hit = aim(caster, definition, profile, notch, 1).getHit();
        if (hit == null || !(hit.entityHit instanceof EntityLivingBase living) || !living.isEntityAlive())
            return Price.refused("message.uraltezauber.cast.nothing_in_reach");
        return caster.worldObj.isRemote || SpellDamage.canAffect(SpellOwnership.resolve(caster), living) ? Price.DIAL
            : Price.refused("message.uraltezauber.cast.not_a_target");
    }

    private final boolean guardian;
    // Server-world time, not channel age. Keys contain only UUIDs/coordinates, never
    // entity or world references; expired entries are discarded on the next use.
    private static final Map<World, LinkedHashMap<Object, Long>> GUARDIAN_PULSES = new WeakHashMap<>();

    public AdvancedBeamBehavior(boolean guardian) {
        this.guardian = guardian;
    }

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) return !guardian;
        apply(context, living);
        return true;
    }

    void apply(ContinuousSpellCastContext context, EntityLivingBase target) {
        if (!target.isEntityAlive() || !SpellDamage.canAffect(context.getOwner(), target)) return;
        SpellDamageType type = guardian ? SpellDamageType.MAGIC : SpellDamageType.RADIANT;
        if (SpellDamage.isImmune(type, target)) {
            if (context.getCastingTick() == 1) SpellBehaviorEffects.resisted(context.getCaster());
            return;
        }
        if (context.getCastingTick() <= 0) return;
        if (guardian ? !claimGuardianPulse(context) : context.getCastingTick() % 10 != 0) return;
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!guardian && target.isEntityUndead()) damage *= context.getProfile()
            .base(BuiltInSpellProperties.UNDEAD_DAMAGE_MULTIPLIER);
        SpellDamage.attackDirectWithoutKnockback(
            guardian ? SpellIds.GUARDIAN_BEAM : SpellIds.RAY_OF_PURIFICATION,
            context.getOwner(),
            target,
            damage,
            type);
        // What the Ray of Purification kills turns to light, without Disintegration's embers
        if (!guardian && target.getHealth() <= 0) {
            target.extinguish();
            UralteZauberNetwork.sendSpellEntityEffect(SpellEffectIds.PURIFIED, target);
            return;
        }
        if (guardian) {
            // Vanilla subtracts one before testing for exactly -20. Leave the drowning tick to vanilla.
            if (!target.canBreatheUnderwater() && !target.isPotionActive(Potion.waterBreathing)) target.setAir(
                Math.max(
                    -19,
                    target.getAir() - Math.min(
                        320,
                        context.getProfile()
                            .base(BuiltInSpellProperties.AIR_DEPLETION))));
        } else if (target.isEntityAlive()) {
            int duration = context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            if (duration > 0) {
                target.addPotionEffect(new PotionEffect(Potion.blindness.id, duration));
                PotionEffectNetworkSync.broadcastApplied(Potion.blindness, target);
            }
        }
    }

    private static boolean claimGuardianPulse(ContinuousSpellCastContext context) {
        World world = context.getWorld();
        long now = world.getTotalWorldTime();
        var pulses = GUARDIAN_PULSES.computeIfAbsent(world, ignored -> new LinkedHashMap<>());
        // Entries are inserted in expiry order, so only the expired prefix needs visiting.
        var entries = pulses.entrySet()
            .iterator();
        while (entries.hasNext()) {
            if (entries.next()
                .getValue() > now) break;
            entries.remove();
        }
        // Switching hands, wands or targets does not create another free first hit.
        // Separate dispensers still have independent pulse timers.
        Object source = context.hasCaster() ? context.requireCaster()
            .getUniqueID()
            : Arrays.asList(
                context.getOwner()
                    .getId(),
                context.getX(),
                context.getY(),
                context.getZ());
        if (pulses.containsKey(source)) return false;
        pulses.put(source, now + 50);
        return true;
    }

    @Override
    protected boolean onBlockHit(ContinuousSpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(ContinuousSpellCastContext context, SpellRayTrace trace) {
        return !guardian;
    }

    @Override
    protected void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            guardian ? SpellIds.GUARDIAN_BEAM : SpellIds.RAY_OF_PURIFICATION,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        // Keep the immediate channel-start sound, independently of the damage limiter.
        if (guardian && context.getCastingTick() % 50 == 1) {
            String sound = industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets
                .soundOrFallback("entity.guardian.attack", "uraltezauber:spell.guardian_beam");
            if (context.hasCaster()) context.getWorld()
                .playSoundAtEntity(context.requireCaster(), sound, 1, 1);
            else context.getWorld()
                .playSoundEffect(context.getX(), context.getY(), context.getZ(), sound, 1, 1);
        }
    }
}
