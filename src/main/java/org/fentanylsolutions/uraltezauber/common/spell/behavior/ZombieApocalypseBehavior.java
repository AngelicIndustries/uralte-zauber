package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntityZombiePortal;
import org.fentanylsolutions.uraltezauber.common.minion.MinionCharms;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class ZombieApocalypseBehavior implements SpellBehavior {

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
        var p = context.getProfile();
        var data = p.getDefinition()
            .getBaseProperties();
        var world = context.getWorld();
        int duration = p.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int lifetime = data.require(BuiltInSpellProperties.MINION_LIFETIME);
        float potency = (float) p.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (duration <= 0 || lifetime <= 0 || !Float.isFinite(potency)) return false;
        double x = context.hasCaster() ? context.requireCaster().posX : context.getX();
        double floor = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double z = context.hasCaster() ? context.requireCaster().posZ : context.getZ();
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
        double y = floor + 8;
        for (int testY = MathHelper.floor_double(floor) + 3; testY <= MathHelper.floor_double(floor) + 8; testY++) {
            if (testY >= world.getHeight() || !world.blockExists(bx, testY, bz)) return false;
            var block = world.getBlock(bx, testY, bz);
            if (block.getCollisionBoundingBoxFromPool(world, bx, testY, bz) != null) {
                y = testY - .5;
                break;
            }
        }
        if (y < 2 || y >= world.getHeight()) return false;
        EntityZombiePortal portal = new EntityZombiePortal(world);
        portal.configure(data.require(BuiltInSpellProperties.MINION_SPAWN_INTERVAL), lifetime);
        portal.initialize(context.getOwner(), x, y, z, duration, 4, potency, 0);
        portal.applyCharms(MinionCharms.transforms(context.getCaster()), MinionCharms.caps(context.getCaster()));
        portal.rotationYaw = portal.prevRotationYaw = context.hasCaster() ? context.requireCaster().rotationYaw : 0;
        if (!world.getEntitiesWithinAABB(EntityZombiePortal.class, portal.boundingBox)
            .isEmpty() || !world.spawnEntityInWorld(portal)) return false;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.zombie_apocalypse", 1.3F, 1);
        return true;
    }
}
