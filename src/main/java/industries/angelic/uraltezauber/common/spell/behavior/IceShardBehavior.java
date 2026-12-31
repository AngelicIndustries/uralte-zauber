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
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityIceShard;
import industries.angelic.uraltezauber.common.entity.ProjectileFlight;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/** Official player, NPC, dispenser, and command casting for Ice Shard. */
public final class IceShardBehavior implements SpellBehavior, LaunchedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.ice_shard";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.6F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;
    private static final double DISPENSER_LAUNCH_HEIGHT = ProjectileFlight.DISPENSER_LAUNCH_HEIGHT;
    private static final double MAX_RANGE = 1024;

    @Override
    public ProjectileFlight.Launch launch(EntityPlayer caster, Vec3 eye, Vec3 look, SpellDefinition definition,
        ChannelProfile profile, int notch) {
        return ProjectileFlight.arrow(caster, eye, look, AimedSpell.range(definition, profile, notch), false);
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
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        double damage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int strength = context.getProfile()
            .base(BuiltInSpellProperties.EFFECT_STRENGTH);
        if (range <= 0 || range > MAX_RANGE || damage > Float.MAX_VALUE) {
            return false;
        }

        EntityLivingBase caster = context.getCaster();
        EntityIceShard shard;
        if (caster == null) {
            shard = new EntityIceShard(context.getWorld(), context.getOwner(), (float) damage, duration, strength);
            shard.launch(
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getDirection(),
                DartBehavior.calculateLaunchVelocity(range, DISPENSER_LAUNCH_HEIGHT),
                1);
        } else {
            shard = new EntityIceShard(context.getWorld(), caster, (float) damage, duration, strength);
            shard.aim(caster, DartBehavior.calculateLaunchVelocity(range, caster));
        }
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(shard);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        }
        return spawned;
    }
}
