package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.EntitySpiritHorse;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder.SpawnPosition;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/** Player-only spectral mount matching Wizardry 1.12's executable spell. */
public final class SummonSpiritHorseBehavior implements SpellBehavior, PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.summon_spirit_horse";
    private static final int MAX_SEARCH_RADIUS = 32;

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) {
            return false;
        }

        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        double movementSpeed = 0.22499999403953552 * potency;
        double jumpStrength = 0.7 * (1 + (potency - 1) * 0.25);
        if (!Double.isFinite(radius) || radius < 0
            || radius > MAX_SEARCH_RADIUS
            || !(potency > 0)
            || !Double.isFinite(potency)
            || !(movementSpeed > 0)
            || !Double.isFinite(movementSpeed)
            || !(jumpStrength > 0)
            || !Double.isFinite(jumpStrength)) {
            return false;
        }

        List<SpawnPosition> positions = findFloor(player, radius);
        if (positions.isEmpty()) {
            return false;
        }

        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        EntitySpiritHorse previous = findLoadedHorse(context, data.getActiveSpiritHorseId());
        SpawnPosition position = positions.get(0);
        EntitySpiritHorse horse = new EntitySpiritHorse(context.getWorld(), player, potency);
        horse.setLocationAndAngles(position.x() + 0.5, position.y(), position.z() + 0.5, player.rotationYaw, 0);
        if (!context.getWorld()
            .spawnEntityInWorld(horse)) {
            return false;
        }

        data.setActiveSpiritHorseId(horse.getUniqueID());
        if (previous != null && previous != horse) {
            previous.setDead();
        }

        SpellBehaviorEffects.summoned(context, java.util.Collections.singletonList(horse));
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.7F, 1 + context.getWorld().rand.nextFloat() * 0.4F);
        return true;
    }

    private static EntitySpiritHorse findLoadedHorse(SpellCastContext context, UUID horseId) {
        if (horseId == null) {
            return null;
        }
        for (Object loaded : context.getWorld().loadedEntityList) {
            if (loaded instanceof EntitySpiritHorse horse && horseId.equals(horse.getUniqueID())) {
                return horse;
            }
        }
        return null;
    }

    /** Where the horse would stand by its caster, or nothing where there is no room. */
    private static List<SpawnPosition> findFloor(EntityPlayer caster, double radius) {
        return MinionSpawnFinder.find(caster, (int) Math.ceil(radius), 1);
    }

    /** With no room by its caster, no horse comes, and nothing is drawn for it. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        double radius = ResolvedSpellProfile.resolve(definition, profile.modifiers(notch))
            .scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius < 0 || radius > MAX_SEARCH_RADIUS) return Price.DIAL;
        return findFloor(caster, radius).isEmpty() ? Price.refused("message.uraltezauber.cast.no_room") : Price.DIAL;
    }
}
