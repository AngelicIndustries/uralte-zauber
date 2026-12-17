package industries.angelic.uraltezauber.common.wand;

import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.config.GameplayConfig;

/**
 * Official 1.12-style wand progression calculation and award lifecycle.
 */
public final class WandProgression {

    public static final int CONTINUOUS_TRACKING_INTERVAL = 20;
    public static final int RECENT_SPELL_LIMIT = 5;
    public static final double ELEMENTAL_PROGRESSION_MULTIPLIER = 1.2;
    public static final double DISCOVERY_PROGRESSION_MULTIPLIER = 5;
    public static final double CATCH_UP_PROGRESSION_MULTIPLIER = 1.5;
    public static final double MAXIMUM_REPETITION_REDUCTION = 0.75;

    public static SpellModifiers calculateCastModifiers(EntityPlayer caster, ItemStack stack, WandItem wand,
        SpellDefinition spell) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(wand, "wand");
        Objects.requireNonNull(spell, "spell");

        PlayerSpellData data = PlayerSpellData.getOrCreate(caster);
        int recentCasts = Math.min(RECENT_SPELL_LIMIT, data.countRecentCasts(spell.getId()));
        SpellModifiers.Builder contribution = SpellModifiers.builder();

        SpellElement wandElement = wand.getElement(stack);
        boolean matchingElement = wandElement != null && wandElement == spell.getElement();
        boolean undiscovered = !data.isDiscovered(spell.getId());
        SpellTier nextTier = nextTier(wand.getTier(stack));
        boolean catchingUp = nextTier != null && data.hasReachedTier(nextTier);
        double progression = progressionMultiplier(recentCasts, matchingElement, undiscovered, catchingUp);
        if (matchingElement) {
            contribution.multiply(BuiltInSpellModifiers.POTENCY, elementalPotencyMultiplier(wand.getTier(stack), true));
        }
        contribution.multiply(BuiltInSpellModifiers.PROGRESSION, progression);
        return wand.getSpellModifiers(stack)
            .combine(contribution.build());
    }

    public static double progressionMultiplier(int recentCasts, boolean matchingElement, boolean undiscovered,
        boolean catchingUp) {
        if (recentCasts < 0 || recentCasts > RECENT_SPELL_LIMIT) {
            throw new IllegalArgumentException("Recent spell count must be between zero and five");
        }
        double progression = 1 - (double) recentCasts / RECENT_SPELL_LIMIT * MAXIMUM_REPETITION_REDUCTION;
        if (matchingElement) {
            progression *= ELEMENTAL_PROGRESSION_MULTIPLIER;
        }
        if (undiscovered) {
            progression *= DISCOVERY_PROGRESSION_MULTIPLIER;
        }
        if (catchingUp) {
            progression *= CATCH_UP_PROGRESSION_MULTIPLIER;
        }
        return progression;
    }

    static double elementalPotencyMultiplier(SpellTier tier, boolean matchingElement) {
        return matchingElement ? 1 + (Objects.requireNonNull(tier, "tier")
            .ordinal() + 1) * GameplayConfig.elementalWandPotencyIncreasePerTier : 1;
    }

    /**
     * Awards one successful tracked wand cast and records it in the player's
     * bounded recent-cast queue.
     *
     * @return progression added to the wand
     */
    public static int awardSuccessfulCast(EntityPlayerMP caster, ItemStack stack, WandItem wand,
        ResolvedSpellProfile profile) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(wand, "wand");
        Objects.requireNonNull(profile, "profile");
        SpellTier tier = wand.getTier(stack);
        SpellTier nextTier = nextTier(tier);
        if (nextTier == null) {
            return 0;
        }

        PlayerSpellData.getOrCreate(caster)
            .recordSuccessfulCast(
                profile.getDefinition()
                    .getId());

        if (WandParts.read(stack) != null) return 0;
        int capacity = wand.getManaCapacity(stack);
        int slotCount = wand.getSpellSlotCount(stack);
        int award = profile.getProgression();
        int previous = WandData.getProgression(stack);
        int updated = WandData.addProgression(stack, capacity, slotCount, award);
        int requirement = requirementFor(nextTier);
        if (!GameplayConfig.legacyWandLevelling && previous < requirement && updated >= requirement) {
            caster.worldObj.playSoundAtEntity(caster, "uraltezauber:item.wand.levelup", 1.25F, 1);
            caster.addChatMessage(
                new ChatComponentTranslation(
                    "message.uraltezauber.wand.levelup",
                    stack.getDisplayName(),
                    new ChatComponentTranslation("tier.uraltezauber." + nextTier.getSerializedName())));
        }
        return award;
    }

    public static int requirementFor(SpellTier tier) {
        return switch (Objects.requireNonNull(tier, "tier")) {
            case NOVICE -> 0;
            case APPRENTICE -> GameplayConfig.apprenticeWandProgressionRequirement;
            case ADVANCED -> GameplayConfig.advancedWandProgressionRequirement;
            case MASTER -> GameplayConfig.masterWandProgressionRequirement;
        };
    }

    public static int requirementForNextTier(SpellTier tier) {
        SpellTier next = nextTier(tier);
        return next == null ? 0 : requirementFor(next);
    }

    public static boolean isReadyToUpgrade(ItemStack stack, WandItem wand) {
        int requirement = requirementForNextTier(wand.getTier(stack));
        return WandParts.read(stack) == null && !GameplayConfig.legacyWandLevelling
            && requirement > 0
            && WandData.getProgression(stack) >= requirement;
    }

    public static float progressFraction(ItemStack stack, WandItem wand) {
        int requirement = requirementForNextTier(wand.getTier(stack));
        if (requirement <= 0) {
            return 1;
        }
        return Math.min(1, (float) WandData.getProgression(stack) / requirement);
    }

    public static SpellTier nextTier(SpellTier tier) {
        int next = Objects.requireNonNull(tier, "tier")
            .ordinal() + 1;
        return next >= SpellTier.values().length ? null : SpellTier.values()[next];
    }

    private WandProgression() {}
}
