package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.entity.EntityLightningArrow;
import industries.angelic.uraltezauber.common.entity.ProjectileFlight;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/** Official straight, one-second Lightning Arrow for every directed cast origin. */
public final class LightningArrowBehavior implements SpellBehavior, LaunchedSpell {

    @Override
    public ProjectileFlight.Launch launch(EntityPlayer caster, Vec3 eye, Vec3 look, SpellDefinition definition,
        ChannelProfile profile, int notch) {
        return ProjectileFlight.straightArrow(caster, eye, look, AimedSpell.range(definition, profile, notch));
    }

    private static final String FALLBACK_CAST_SOUND = UralteZauber.MODID + ":spell.lightning_arrow";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.45F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.3F;
    private static final double MAX_RANGE = 1024;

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
        if (range <= 0 || range > MAX_RANGE
            || damage < 0
            || damage > Float.MAX_VALUE
            || !Double.isFinite(range)
            || !Double.isFinite(damage)) {
            return false;
        }

        float speed = (float) (range / ProjectileFlight.STRAIGHT_ARROW_TICKS);
        EntityLivingBase caster = context.getCaster();
        EntityLightningArrow arrow;
        if (caster == null) {
            arrow = new EntityLightningArrow(context.getWorld(), context.getOwner(), (float) damage);
            arrow.launch(context.getX(), context.getY(), context.getZ(), context.getDirection(), speed, 1);
        } else {
            arrow = new EntityLightningArrow(context.getWorld(), caster, (float) damage);
            var launch = ProjectileFlight.straightArrow(
                caster,
                Vec3.createVectorHelper(context.getX(), context.getY(), context.getZ()),
                context.getDirection(),
                range);
            Vec3 from = launch.from();
            arrow.launch(from.xCoord, from.yCoord, from.zCoord, launch.motion(), speed, 0);
        }
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(arrow);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(
                context,
                EtFuturumAssets.soundOrFallback(EtFuturumAssets.EVOKER_CAST_SPELL, FALLBACK_CAST_SOUND),
                CAST_SOUND_VOLUME,
                pitch);
        }
        return spawned;
    }
}
