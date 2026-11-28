package industries.angelic.uraltezauber.common.spell;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.config.GameplayConfig;

/** Ice Statue duration policy, including the deliberately short boss cap. */
public final class IceStatueStats {

    public static int durationTicks(ResolvedSpellProfile profile, EntityLivingBase target) {
        if (!(target instanceof IBossDisplayData)) {
            return profile
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        }
        return bossDurationTicks(
            profile.getModifiers()
                .get(BuiltInSpellModifiers.DURATION));
    }

    static int bossDurationTicks(double durationMultiplier) {
        double increasePerLevel = GameplayConfig.durationIncreasePerLevel;
        int equivalentLevels = increasePerLevel <= 0 ? 0
            : (int) Math.floor(Math.max(0, durationMultiplier - 1) / increasePerLevel + 1.0E-6);
        long duration = (long) GameplayConfig.iceStatueBossBaseDurationTicks
            + (long) equivalentLevels * GameplayConfig.iceStatueBossDurationPerUpgradeTicks;
        return (int) Math.max(1, Math.min(Math.max(1, GameplayConfig.iceStatueBossMaximumDurationTicks), duration));
    }

    private IceStatueStats() {}
}
