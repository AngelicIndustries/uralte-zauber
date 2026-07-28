package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehaviorRegistry;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

public final class SpellCasting {

    private static final SpellBehaviorRegistry BEHAVIORS = new SpellBehaviorRegistry();

    public static SpellBehaviorRegistry behaviors() {
        return BEHAVIORS;
    }

    public static SpellCastResult castCommand(EntityLivingBase caster, ResourceLocation spellId) {
        return cast(caster, spellId, SpellCastSource.COMMAND, SpellModifiers.empty(), null);
    }

    public static SpellCastResult castHeldWand(EntityPlayerMP caster) {
        Objects.requireNonNull(caster, "caster");
        ItemStack stack = caster.getHeldItem();
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return SpellCastResult.INVALID_CASTING_ITEM;
        }

        int capacity = wand.getManaCapacity(stack);
        if (capacity <= 0) {
            throw new IllegalStateException("Wand mana capacity must be positive");
        }
        int slotCount = wand.getSpellSlotCount(stack);
        if (slotCount <= 0) {
            throw new IllegalStateException("Wand spell slot count must be positive");
        }
        WandData.sanitize(stack, capacity, slotCount);
        ResourceLocation spellId = WandData.getSelectedSpell(stack, slotCount);
        if (WandData.EMPTY_SPELL.equals(spellId)) {
            return SpellCastResult.NO_SPELL;
        }
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition != null && definition.getTier()
            .ordinal()
            > wand.getTier(stack)
                .ordinal()) {
            return SpellCastResult.TIER_TOO_LOW;
        }

        int originalMana = WandData.getMana(stack, capacity);
        CastPayment payment = new CastPayment() {

            @Override
            public boolean reserve(int amount) {
                return WandData.consumeMana(stack, capacity, slotCount, amount);
            }

            @Override
            public void refund() {
                WandData.setMana(stack, capacity, slotCount, originalMana);
            }
        };
        SpellCastResult result = cast(caster, spellId, SpellCastSource.WAND, wand.getSpellModifiers(stack), payment);
        if (result.isSuccess()) {
            caster.inventory.markDirty();
            caster.inventoryContainer.detectAndSendChanges();
        }
        return result;
    }

    private static SpellCastResult cast(EntityLivingBase caster, ResourceLocation spellId, SpellCastSource source,
        SpellModifiers modifiers, CastPayment payment) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(spellId, "spellId");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(modifiers, "modifiers");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return SpellCastResult.WRONG_SIDE;
        }

        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return SpellCastResult.UNKNOWN_SPELL;
        }
        if (!source.isEnabledFor(definition)) {
            return SpellCastResult.SOURCE_DISABLED;
        }

        PlayerSpellData playerData = caster instanceof EntityPlayer ? PlayerSpellData.getOrCreate((EntityPlayer) caster)
            : null;
        if (playerData != null && playerData.getCooldown(spellId) > 0) {
            return SpellCastResult.ON_COOLDOWN;
        }

        SpellBehavior behavior = BEHAVIORS.get(definition.getBehaviorId());
        if (behavior == null) {
            return SpellCastResult.UNREGISTERED_BEHAVIOR;
        }

        ResolvedSpellProfile profile = ResolvedSpellProfile.resolve(definition, modifiers);
        if (payment != null && !payment.reserve(profile.getManaCost())) {
            return SpellCastResult.INSUFFICIENT_MANA;
        }

        boolean succeeded = false;
        try {
            succeeded = behavior.cast(new SpellCastContext(caster, profile, source));
        } finally {
            if (!succeeded && payment != null) {
                payment.refund();
            }
        }
        if (!succeeded) {
            return SpellCastResult.FAILED;
        }

        if (playerData != null) {
            playerData.recordSuccessfulCast(spellId, profile.getCooldownTicks());
            UralteZauberNetwork.syncPlayerData((EntityPlayer) caster);
        }
        return SpellCastResult.SUCCESS;
    }

    private interface CastPayment {

        boolean reserve(int amount);

        void refund();
    }

    private SpellCasting() {}
}
