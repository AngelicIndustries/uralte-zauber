package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The force of a blow against a barrier, and what is left of it once a barrier that gave way has taken its share.
 */
public final class MagicForce {

    public static final MagicForce INSTANCE = new MagicForce();

    /** Projectiles that broke through, and the share of their damage left to them. */
    private static final Map<Entity, Float> WEAKENED_PROJECTILES = new WeakHashMap<>();
    /** Entities about to be hit, this tick, by a blow that broke through: the share of its damage left. */
    private static final Map<EntityLivingBase, Weakened> WEAKENED_HITS = new WeakHashMap<>();

    /** A projectile's force: the mana it takes to stop it, from its damage or the damage it is known to deal. */
    public static double of(Entity projectile) {
        double damage;
        if (projectile instanceof EntityArrow arrow) damage = arrow.getDamage()
            * Math.sqrt(arrow.motionX * arrow.motionX + arrow.motionY * arrow.motionY + arrow.motionZ * arrow.motionZ);
        else if (projectile instanceof EntityMagicFireball fireball) damage = fireball.getSpellDamage();
        else if (projectile instanceof EntityLargeFireball fireball)
            return 6 * MagicConfig.manaPerDamage + fireball.field_92057_e * MagicConfig.manaPerExplosionSize;
        else if (projectile instanceof EntitySmallFireball) damage = 5;
        else if (projectile instanceof EntityFireball) damage = 8;
        else if (projectile instanceof EntityThrowable) damage = 1;
        else damage = 4;
        return Math.max(1, damage) * MagicConfig.manaPerDamage;
    }

    /** Leaves a projectile with {@code share} of its harm. */
    public static void weaken(Entity projectile, double share) {
        float left = (float) Math.max(0, Math.min(1, share));
        if (projectile instanceof EntityArrow arrow) arrow.setDamage(arrow.getDamage() * left);
        else if (projectile instanceof EntityMagicFireball fireball)
            fireball.setSpellDamage(fireball.getSpellDamage() * left);
        else {
            if (projectile instanceof EntityLargeFireball fireball)
                fireball.field_92057_e = (int) Math.floor(fireball.field_92057_e * left);
            WEAKENED_PROJECTILES.put(projectile, left);
        }
    }

    /** Leaves the next blow this entity takes in this tick with {@code share} of its damage. */
    public static void weakenNextHit(EntityLivingBase target, double share) {
        WEAKENED_HITS
            .put(target, new Weakened(target.worldObj.getTotalWorldTime(), (float) Math.max(0, Math.min(1, share))));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onHurt(LivingHurtEvent event) {
        Weakened hit = WEAKENED_HITS.remove(event.entityLiving);
        if (hit != null && hit.tick == event.entityLiving.worldObj.getTotalWorldTime()) event.ammount *= hit.share;
        Entity projectile = event.source.getSourceOfDamage();
        Float share = projectile == null ? null : WEAKENED_PROJECTILES.get(projectile);
        if (share != null) event.ammount *= share;
    }

    private static final class Weakened {

        private final long tick;
        private final float share;

        private Weakened(long tick, float share) {
            this.tick = tick;
            this.share = share;
        }
    }

    private MagicForce() {}
}
