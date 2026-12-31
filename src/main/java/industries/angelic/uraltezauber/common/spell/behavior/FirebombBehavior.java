package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.entity.EntityFirebomb;
import industries.angelic.uraltezauber.common.entity.ProjectileFlight;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.spell.FirebombStats;

/** Official 1.12 Firebomb spell launch behavior. */
public final class FirebombBehavior implements SpellBehavior, LaunchedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.firebomb";

    @Override
    public ProjectileFlight.Launch launch(EntityPlayer caster, Vec3 eye, Vec3 look, SpellDefinition definition,
        ChannelProfile profile, int notch) {
        return ProjectileFlight.bomb(caster, eye, look, AimedSpell.range(definition, profile, notch));
    }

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
        FirebombStats stats = FirebombStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        EntityFirebomb bomb = context.hasCaster()
            ? new EntityFirebomb(context.getWorld(), context.requireCaster(), stats)
            : new EntityFirebomb(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getDirection(),
                stats);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(bomb);
        if (spawned) {
            float pitch = 0.4F / (context.getWorld().rand.nextFloat() * 0.4F + 0.8F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.5F, pitch);
        }
        return spawned;
    }

}
