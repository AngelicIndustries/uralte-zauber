package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.EntitySpellLightningBolt;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/** Calls an attributed natural lightning strike onto an exposed target block. */
public final class LightningBoltBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        World world = context.getWorld();
        if (!canStrikeAt(world, hit.blockX, hit.blockY, hit.blockZ)) {
            return false;
        }
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        EntitySpellLightningBolt lightning = EntitySpellLightningBolt
            .create(world, context.getOwner(), hit.blockX, hit.blockY, hit.blockZ, damage);
        world.addWeatherEffect(lightning);
        return true;
    }

    static boolean canStrikeAt(World world, int x, int y, int z) {
        return world.canBlockSeeTheSky(x, y + 1, z);
    }

    /** It strikes blocks alone: an entity in its line stops it short. */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return NOT_A_TARGET;
    }

    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return canStrikeAt(context.getWorld(), hit.blockX, hit.blockY, hit.blockZ) ? null
            : "message.uraltezauber.cast.no_sky";
    }

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }
}
