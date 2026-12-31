package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.entity.EntityMagicConstruct;
import industries.angelic.uraltezauber.common.entity.EntityTornado;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.spell.TornadoStats;

/** Official caster-centred moving construct behavior for Tornado. */
public final class TornadoBehavior implements SpellBehavior, PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.tornado";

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
        TornadoStats stats = TornadoStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        double x = context.getX();
        double y = (int) context.getY();
        double z = context.getZ();
        if (context.hasCaster()) {
            EntityLivingBase caster = context.requireCaster();
            x = caster.posX;
            y = caster.posY;
            z = caster.posZ;
        }

        double velocityX = context.getDirection().xCoord * stats.getSpeed();
        double velocityZ = context.getDirection().zCoord * stats.getSpeed();
        World world = context.getWorld();
        EntityTornado tornado = new EntityTornado(world, context.getOwner(), x, y, z, stats, velocityX, velocityZ);
        if (EntityMagicConstruct.anyStanding(overlaps(tornado)) || !world.spawnEntityInWorld(tornado)) {
            return false;
        }
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }

    /** The tornadoes standing where {@code tornado} would. */
    @SuppressWarnings("unchecked")
    private static List<EntityTornado> overlaps(EntityTornado tornado) {
        return tornado.worldObj.getEntitiesWithinAABB(EntityTornado.class, tornado.boundingBox);
    }

    /** Not where a tornado stands, but the caster's own sustained one, which a recast replaces; nothing is drawn. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        TornadoStats stats = TornadoStats.resolve(ResolvedSpellProfile.resolve(definition, profile.modifiers(notch)));
        if (!stats.isSupported()) return Price.DIAL;
        Vec3 look = caster.getLookVec();
        // Where the cast raises it, at its caster's feet: a client's own player stands its yOffset below its posY
        EntityTornado tornado = new EntityTornado(
            caster.worldObj,
            SpellOwnership.resolve(caster),
            caster.posX,
            caster.posY - caster.yOffset,
            caster.posZ,
            stats,
            look.xCoord * stats.getSpeed(),
            look.zCoord * stats.getSpeed());
        return EntityMagicConstruct.anyStandingAhead(overlaps(tornado), caster, definition.getId())
            ? Price.refused("message.uraltezauber.cast.occupied")
            : Price.DIAL;
    }
}
