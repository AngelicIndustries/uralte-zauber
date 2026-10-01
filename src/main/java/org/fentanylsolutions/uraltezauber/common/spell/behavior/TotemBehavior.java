package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellTotem;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class TotemBehavior extends RaySpellBehavior {

    private final boolean radiant;

    public TotemBehavior(boolean radiant) {
        this.radiant = radiant;
    }

    @Override
    protected boolean blocksOnly(SpellCastContext context) {
        return context.getSource() != org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource.NPC;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return spawn(context, target.posX, target.boundingBox.minY, target.posZ);
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return spawn(context, hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return spawn(context, trace.getEnd().xCoord, trace.getEnd().yCoord, trace.getEnd().zCoord);
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    private boolean spawn(SpellCastContext context, double x, double y, double z) {
        var profile = context.getProfile();
        var properties = profile.getDefinition()
            .getBaseProperties();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = profile
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int targets = targetCount(
            properties.require(BuiltInSpellProperties.MAX_TARGETS),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
        float damage = properties.require(BuiltInSpellProperties.DAMAGE)
            .floatValue();
        float healing = radiant ? properties.require(BuiltInSpellProperties.HEALTH)
            .floatValue() : 0;
        if (!Double.isFinite(radius) || radius <= 0
            || radius > 64
            || duration <= 0
            || !Float.isFinite(damage)
            || !Float.isFinite(healing)) return false;
        y += 1.2; // Final location before initialize/spawn; never move after the first packet.
        var world = context.getWorld();
        if (y < 0 || y >= world.getHeight()
            || !world.blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
            return false;
        var totem = new EntitySpellTotem(world);
        totem.initialize(context.getOwner(), x, y, z, duration, radius, damage, healing);
        totem.configure(
            radiant,
            targets,
            radiant ? 0
                : properties.require(BuiltInSpellProperties.MAX_EXPLOSION_DAMAGE)
                    .floatValue(),
            radiant ? 0 : properties.require(BuiltInSpellProperties.EFFECT_DURATION),
            radiant ? 0 : properties.require(BuiltInSpellProperties.EFFECT_STRENGTH));
        if (!world.getEntitiesWithinAABB(EntitySpellTotem.class, totem.boundingBox)
            .isEmpty()) return false;
        return world.spawnEntityInWorld(totem);
    }

    public static int targetCount(int base, double potency) {
        double step = org.fentanylsolutions.uraltezauber.config.GameplayConfig.elementalWandPotencyIncreasePerTier;
        double bonus = step > 0 && Double.isFinite(potency) ? Math.floor((potency - 1) / step + 1e-6) : 0;
        return (int) Math.max(0, Math.min(64, base + bonus));
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(
            context,
            "uraltezauber:spell." + context.getProfile()
                .getDefinition()
                .getId()
                .getResourcePath(),
            1,
            1);
    }
}
