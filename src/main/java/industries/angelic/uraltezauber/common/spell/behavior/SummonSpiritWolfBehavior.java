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
import industries.angelic.uraltezauber.common.entity.EntitySpiritWolf;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder.SpawnPosition;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/** Player-only permanent companion matching Wizardry 1.12's executable spell. */
public final class SummonSpiritWolfBehavior implements SpellBehavior, PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.summon_spirit_wolf";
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
        double healthMultiplier = 1 + 1.5 * (potency - 1);
        double attackDamage = 4 * potency;
        double maxHealth = 20 * healthMultiplier;
        if (!Double.isFinite(radius) || radius < 0
            || radius > MAX_SEARCH_RADIUS
            || potency <= 0
            || !Double.isFinite(potency)
            || healthMultiplier <= 0
            || !Double.isFinite(healthMultiplier)
            || attackDamage > Float.MAX_VALUE
            || maxHealth > Float.MAX_VALUE) {
            return false;
        }

        // Find space before touching the existing companion. The official
        // implementation removes it first, losing the wolf on a failed cast.
        List<SpawnPosition> positions = findFloor(player, radius);
        if (positions.isEmpty()) {
            return false;
        }

        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        EntitySpiritWolf previous = findLoadedWolf(context, data.getActiveSpiritWolfId());
        SpawnPosition position = positions.get(0);
        EntitySpiritWolf wolf = new EntitySpiritWolf(context.getWorld(), player, potency);
        wolf.setLocationAndAngles(position.x() + 0.5, position.y(), position.z() + 0.5, player.rotationYaw, 0);
        if (!context.getWorld()
            .spawnEntityInWorld(wolf)) {
            return false;
        }

        data.setActiveSpiritWolfId(wolf.getUniqueID());
        if (previous != null && previous != wolf) {
            previous.setDead();
        }

        SpellBehaviorEffects.summoned(context, java.util.Collections.singletonList(wolf));
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.7F, 1 + context.getWorld().rand.nextFloat() * 0.4F);
        return true;
    }

    private static EntitySpiritWolf findLoadedWolf(SpellCastContext context, UUID wolfId) {
        if (wolfId == null) {
            return null;
        }
        for (Object loaded : context.getWorld().loadedEntityList) {
            if (loaded instanceof EntitySpiritWolf wolf && wolfId.equals(wolf.getUniqueID())) {
                return wolf;
            }
        }
        return null;
    }

    /** Where the wolf would stand by its caster, or nothing where there is no room. */
    private static List<SpawnPosition> findFloor(EntityPlayer caster, double radius) {
        return MinionSpawnFinder.find(caster, (int) Math.ceil(radius), 1);
    }

    /** With no room by its caster, no wolf comes, and nothing is drawn for it. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        double radius = ResolvedSpellProfile.resolve(definition, profile.modifiers(notch))
            .scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius < 0 || radius > MAX_SEARCH_RADIUS) return Price.DIAL;
        return findFloor(caster, radius).isEmpty() ? Price.refused("message.uraltezauber.cast.no_room") : Price.DIAL;
    }
}
