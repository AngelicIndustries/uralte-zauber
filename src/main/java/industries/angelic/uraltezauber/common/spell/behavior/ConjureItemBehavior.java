package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.item.ConjuredItemData;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SneakCastUndoes;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.api.spell.property.SpellProperties;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.item.ItemSpectralPickaxe;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.common.magic.SustainedParts;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/** Shared exact 1.12 player-only conjuration flow, with UZ's animated shift-dismiss extension. */
abstract class ConjureItemBehavior implements SpellBehavior, PricedSpell, SneakCastUndoes {

    private final ResourceLocation spellId;
    private final Item item;
    private final int transitionTicks;
    private final String castSound;

    ConjureItemBehavior(ResourceLocation spellId, Item item, int transitionTicks) {
        this.spellId = spellId;
        this.item = item;
        this.transitionTicks = transitionTicks;
        this.castSound = UralteZauber.MODID + ":spell." + spellId.getResourcePath();
    }

    @Override
    public final boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        // An existing sustained copy steps out of its own slot while we replace it.
        if (hasConjuredItem(caster)) {
            if (caster.worldObj.isRemote || SustainedCasts.active(caster.getUniqueID())
                .stream()
                .anyMatch(entry -> entry.spell.equals(spellId))) return Price.DIAL;
            return Price.refused("message.uraltezauber.cast.already_affected");
        }
        return caster.inventory.getFirstEmptyStack() >= 0 ? Price.DIAL
            : Price.refused("message.uraltezauber.cast.no_space");
    }

    @Override
    public final boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer caster)) {
            return false;
        }
        if (caster.isSneaking()) {
            if (!dismissConjuredItems(caster)) {
                return false;
            }
            finishCast(context, caster, 0.8F);
            return true;
        }
        if (hasConjuredItem(caster)) {
            return false;
        }

        int lifetime = context.getProfile()
            .scale(BuiltInSpellProperties.ITEM_LIFETIME, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (lifetime <= 0) {
            return false;
        }
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY) * growth(context.getProfile());
        ItemStack conjured = new ItemStack(item);
        ConjuredItemData.initialize(
            conjured,
            context.getWorld()
                .getTotalWorldTime(),
            lifetime,
            potency);
        // What it lays on a blow follows this cast
        industries.angelic.uraltezauber.common.spell.CastValues.keep(
            conjured,
            context.getProfile(),
            BuiltInSpellProperties.BURN_DURATION,
            BuiltInSpellProperties.EFFECT_DURATION,
            BuiltInSpellProperties.EFFECT_STRENGTH);
        if (!initializeExtras(context, conjured)) return false;
        SustainedParts.claimItem(caster, conjured);

        int mainHandSlot = PlayerHandCompat.getSlot(caster, CastingHand.MAIN_HAND);
        if (PlayerHandCompat.getItem(caster, CastingHand.MAIN_HAND) == null && mainHandSlot >= 0) {
            PlayerHandCompat.setItem(caster, CastingHand.MAIN_HAND, conjured);
        } else if (!caster.inventory.addItemStackToInventory(conjured)) {
            return false;
        }
        finishCast(context, caster, 1);
        return true;
    }

    @Override
    public boolean undo(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer caster) || !dismissConjuredItems(caster)) return false;
        finishCast(context, caster, 0.8F);
        return true;
    }

    /** A sneaking cast only ever dismisses. */
    @Override
    public boolean castsWhenNothingIsUndone() {
        return false;
    }

    /**
     * How much stronger the mana poured into the cast makes what it conjures, as the potency it carries: its damage or
     * protection against its weakest, or the tool levels it gained.
     */
    static double growth(ResolvedSpellProfile profile) {
        SpellProperties base = profile.getDefinition()
            .getBaseProperties();
        if (base.contains(BuiltInSpellProperties.DAMAGE))
            return ratio(profile.base(BuiltInSpellProperties.DAMAGE), base.require(BuiltInSpellProperties.DAMAGE));
        if (base.contains(BuiltInSpellProperties.PROTECTION)) return ratio(
            profile.base(BuiltInSpellProperties.PROTECTION),
            base.require(BuiltInSpellProperties.PROTECTION));
        if (base.contains(BuiltInSpellProperties.HARVEST_LEVEL))
            return 1 + ItemSpectralPickaxe.POTENCY_PER_LEVEL * Math.max(
                0,
                profile.base(BuiltInSpellProperties.HARVEST_LEVEL)
                    - base.require(BuiltInSpellProperties.HARVEST_LEVEL));
        return 1;
    }

    private static double ratio(double grown, double weakest) {
        return weakest > 0 ? Math.max(0, grown / weakest) : 1;
    }

    protected boolean initializeExtras(SpellCastContext context, ItemStack stack) {
        return true;
    }

    private void finishCast(SpellCastContext context, EntityPlayer caster, float pitch) {
        caster.inventory.markDirty();
        UralteZauberNetwork.sendSpellEntityEffect(spellId, caster);
        SpellBehaviorEffects.playSound(context, castSound, 1, pitch);
    }

    private boolean hasConjuredItem(EntityPlayer player) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (isMatchingItem(stack)) {
                return true;
            }
        }
        for (ItemStack stack : player.inventory.armorInventory) {
            if (isMatchingItem(stack)) {
                return true;
            }
        }
        return isMatchingItem(player.inventory.getItemStack());
    }

    private boolean dismissConjuredItems(EntityPlayer player) {
        long worldTime = player.worldObj.getTotalWorldTime();
        boolean dismissed = beginDismissal(player.inventory.mainInventory, worldTime);
        dismissed |= beginDismissal(player.inventory.armorInventory, worldTime);
        ItemStack carried = player.inventory.getItemStack();
        if (isMatchingItem(carried)) {
            dismissed |= ConjuredItemData.beginDismissal(carried, worldTime, transitionTicks);
        }
        return dismissed;
    }

    private boolean beginDismissal(ItemStack[] inventory, long worldTime) {
        boolean dismissed = false;
        for (ItemStack stack : inventory) {
            if (isMatchingItem(stack)) {
                dismissed |= ConjuredItemData.beginDismissal(stack, worldTime, transitionTicks);
            }
        }
        return dismissed;
    }

    private boolean isMatchingItem(ItemStack stack) {
        return stack != null && stack.getItem() == item;
    }
}
