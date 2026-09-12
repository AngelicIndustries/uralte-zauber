package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.behavior.EvadeBehavior;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Short-lived per-player movement. Never serialized, and no value keeps its weak player key alive. */
public final class ChargeMovement {

    public static final ChargeMovement INSTANCE = new ChargeMovement();
    /*
     * Integrated servers run the client and server worlds in one JVM. Entity
     * players from those worlds can compare equal (both sides use the same
     * entity id), so a single map lets the client prediction snapshot replace
     * the server's damage-bearing state with its deliberately zero-damage
     * state. Keep the two lifecycles separate while retaining weak keys.
     */
    private static final Map<EntityPlayer, State> SERVER_STATES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<EntityPlayer, State> CLIENT_STATES = Collections.synchronizedMap(new WeakHashMap<>());

    private static Map<EntityPlayer, State> states(EntityPlayer player) {
        return player.worldObj.isRemote ? CLIENT_STATES : SERVER_STATES;
    }

    public static boolean begin(EntityPlayer player, ResolvedSpellProfile profile) {
        int duration = profile
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        double speed = profile.scale(BuiltInSpellProperties.CHARGE_SPEED, BuiltInSpellModifiers.RANGE);
        double damage = profile.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        double knockback = profile.getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.KNOCKBACK_STRENGTH);
        if (!supported(duration, speed, damage, knockback)) return false;
        states(player).put(player, new State(player, duration, speed, (float) damage, knockback));
        UralteZauberNetwork.sendChargeState(player, duration, speed);
        return true;
    }

    public static boolean supported(int duration, double speed, double damage, double knockback) {
        return duration > 0 && duration <= 1200
            && Double.isFinite(speed)
            && speed > 0
            && speed <= 3.9
            && Double.isFinite(damage)
            && damage >= 0
            && damage <= Float.MAX_VALUE
            && Double.isFinite(knockback)
            && knockback >= 0
            && knockback <= 16;
    }

    public static void receive(EntityPlayer player, int duration, double speed) {
        if (!player.worldObj.isRemote) return;
        Map<EntityPlayer, State> states = states(player);
        if (duration == 0) states.remove(player);
        else if (supported(duration, speed, 0, 0)) states.put(player, new State(player, duration, speed, 0, 0));
    }

    public static boolean isCharging(EntityPlayer player) {
        return state(player) != null;
    }

    private static State state(EntityPlayer player) {
        Map<EntityPlayer, State> states = states(player);
        State state = states.get(player);
        if (state == null) return null;
        if (!player.isEntityAlive() || player.dimension != state.dimension
            || player.worldObj.getTotalWorldTime() >= state.expiresAt) {
            states.remove(player);
            if (!player.worldObj.isRemote) UralteZauberNetwork.sendChargeState(player, 0, 0);
            return null;
        }
        return state;
    }

    public static void predict(EntityPlayer player) {
        State state = state(player);
        if (state != null && player.worldObj.isRemote) applyVelocity(player, state.speed);
    }

    static void applyVelocity(EntityLivingBase player, double speed) {
        Vec3 look = player.getLookVec();
        player.motionX = look.xCoord * speed;
        player.motionZ = look.zCoord * speed;
    }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.START || player.worldObj.isRemote) return;
        State state = state(player);
        if (state == null) return;
        if (Math.abs(player.posX - state.lastX) > 16 || Math.abs(player.posZ - state.lastZ) > 16) {
            states(player).remove(player);
            UralteZauberNetwork.sendChargeState(player, 0, 0);
            return;
        }
        applyVelocity(player, state.speed);
        // Include movement since the preceding tick so fast dashes cannot skip a thin target.
        AxisAlignedBB area = player.boundingBox.copy()
            .addCoord(state.lastX - player.posX, 0, state.lastZ - player.posZ)
            .expand(1, 1, 1);
        state.lastX = player.posX;
        state.lastZ = player.posZ;
        List<EntityLivingBase> collided = player.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        boolean hit = false;
        for (EntityLivingBase target : collided) {
            if (target == player || !target.isEntityAlive() || !SpellDamage.canAffect(player, target)) continue;
            SpellDamage
                .attackDirectWithoutKnockback(SpellIds.CHARGE, player, target, state.damage, SpellDamageType.SHOCK);
            if (SpellMovement.canMove(OwnerIdentity.of(player), target)) {
                target.addVelocity(
                    clamp(player.motionX * state.knockback),
                    clamp(player.motionY * state.knockback + 0.3),
                    clamp(player.motionZ * state.knockback));
                EvadeBehavior.syncVelocity(target);
            }
            hit = true;
        }
        if (hit) {
            states(player).remove(player);
            UralteZauberNetwork.sendChargeState(player, 0, 0);
            player.playSound("game.player.hurt", 1, 1);
        }
    }

    private static double clamp(double value) {
        return Math.max(-3.9, Math.min(3.9, value));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onAttack(LivingAttackEvent event) {
        if (event.entityLiving instanceof EntityPlayer player && isCharging(player)
            && event.source != null
            && !event.source.isProjectile()
            && event.source.getSourceOfDamage() == event.source.getEntity()
            && event.source.getEntity() instanceof EntityLivingBase attacker
            && player.boundingBox.expand(1, 1, 1)
                .intersectsWith(attacker.boundingBox))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        states(event.player).remove(event.player);
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        states(event.player).remove(event.player);
    }

    private static final class State {

        final int dimension;
        final long expiresAt;
        final double speed, knockback;
        final float damage;
        double lastX, lastZ;

        State(EntityPlayer player, int duration, double speed, float damage, double knockback) {
            dimension = player.dimension;
            expiresAt = player.worldObj.getTotalWorldTime() + duration;
            this.speed = speed;
            this.damage = damage;
            this.knockback = knockback;
            lastX = player.posX;
            lastZ = player.posZ;
        }
    }

    private ChargeMovement() {}
}
