package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityZombiePortal;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.minion.MinionCharms;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class ZombieApocalypseBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    private static Vec3 placement(SpellCastContext context) {
        var world = context.getWorld();
        double x = context.hasCaster() ? context.requireCaster().posX : context.getX();
        double floor = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double z = context.hasCaster() ? context.requireCaster().posZ : context.getZ();
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
        double y = floor + 8;
        for (int testY = MathHelper.floor_double(floor) + 3; testY <= MathHelper.floor_double(floor) + 8; testY++) {
            if (testY >= world.getHeight() || !world.blockExists(bx, testY, bz)) return null;
            var block = world.getBlock(bx, testY, bz);
            if (block.getCollisionBoundingBoxFromPool(world, bx, testY, bz) != null) {
                y = testY - .5;
                break;
            }
        }
        if (y < 2 || y >= world.getHeight()) return null;
        return Vec3.createVectorHelper(x, y, z);
    }

    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        SpellCastContext context = RaySpellBehavior.lookAhead(caster, definition, profile, notch);
        Vec3 at = placement(context);
        if (at == null) return Price.refused("message.uraltezauber.cast.no_room");
        return AreaPlacement.occupied(context, EntityZombiePortal.class, at, 4, 2)
            ? Price.refused("message.uraltezauber.cast.occupied")
            : Price.DIAL;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        var p = context.getProfile();
        var world = context.getWorld();
        int duration = p.scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int lifetime = p.base(BuiltInSpellProperties.MINION_LIFETIME);
        float potency = (float) p.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (duration <= 0 || lifetime <= 0 || !Float.isFinite(potency)) return false;
        Vec3 at = placement(context);
        if (at == null) return false;
        EntityZombiePortal portal = new EntityZombiePortal(world);
        portal.configure(p.base(BuiltInSpellProperties.MINION_SPAWN_INTERVAL), lifetime);
        portal.initialize(context.getOwner(), at.xCoord, at.yCoord, at.zCoord, duration, 4, potency, 0);
        portal.applyCharms(MinionCharms.transforms(context.getCaster()), MinionCharms.caps(context.getCaster()));
        portal.rotationYaw = portal.prevRotationYaw = context.hasCaster() ? context.requireCaster().rotationYaw : 0;
        if (!world.getEntitiesWithinAABB(EntityZombiePortal.class, portal.boundingBox)
            .isEmpty() || !world.spawnEntityInWorld(portal)) return false;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.zombie_apocalypse", 1.3F, 1);
        return true;
    }
}
