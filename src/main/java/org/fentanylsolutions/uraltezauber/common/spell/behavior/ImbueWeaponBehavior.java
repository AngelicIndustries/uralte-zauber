package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.enchantment.ImbuementEventHandler;
import org.fentanylsolutions.uraltezauber.common.enchantment.ImbuementType;
import org.fentanylsolutions.uraltezauber.common.enchantment.ImbuementWeapons;
import org.fentanylsolutions.uraltezauber.common.enchantment.ItemImbuementData;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Exact 1.12 selection and level rules, backed by item-bound 1.7-safe timers. */
public final class ImbueWeaponBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.imbue_weapon";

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
        ImbuementEventHandler.sanitizePlayer(player);
        UUID owner = player.getUniqueID();
        long time = context.getWorld()
            .getTotalWorldTime();
        Map<ImbuementType, Boolean> alreadyActive = activeTypes(player, owner, time);
        ItemStack target = findTarget(player, alreadyActive);
        if (target == null) {
            return false;
        }
        ImbuementType type = ImbuementWeapons.typeOf(target);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (duration <= 0) {
            return false;
        }
        int level = levelForPotency(
            context.getProfile()
                .getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
        ItemImbuementData.apply(target, type, owner, time + duration, level);
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.IMBUE_WEAPON, player);
        float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, pitch);
        return true;
    }

    static int levelForPotency(double potency) {
        if (potency == 1 || GameplayConfig.elementalWandPotencyIncreasePerTier <= 0) {
            return 1;
        }
        return Math
            .max(1, Math.min(4, (int) Math.round((potency - 1) / GameplayConfig.elementalWandPotencyIncreasePerTier)));
    }

    private static Map<ImbuementType, Boolean> activeTypes(EntityPlayer player, UUID owner, long time) {
        Map<ImbuementType, Boolean> active = new EnumMap<>(ImbuementType.class);
        for (ImbuementType type : ImbuementType.values()) {
            active.put(type, false);
        }
        for (ItemStack stack : player.inventory.mainInventory) {
            markActive(active, stack, owner, time);
        }
        for (ItemStack stack : player.inventory.armorInventory) {
            markActive(active, stack, owner, time);
        }
        markActive(active, player.inventory.getItemStack(), owner, time);
        markActive(active, PlayerHandCompat.getItem(player, CastingHand.OFF_HAND), owner, time);
        return active;
    }

    private static void markActive(Map<ImbuementType, Boolean> active, ItemStack stack, UUID owner, long time) {
        for (ImbuementType type : ImbuementType.values()) {
            if (ItemImbuementData.isActive(stack, type, owner, time)) {
                active.put(type, true);
            }
        }
    }

    private static ItemStack findTarget(EntityPlayer player, Map<ImbuementType, Boolean> active) {
        ItemStack main = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
        if (eligible(main, active)) {
            return main;
        }
        ItemStack off = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        if (off != main && eligible(off, active)) {
            return off;
        }
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.inventory.mainInventory[slot];
            if (stack != main && stack != off && eligible(stack, active)) {
                return stack;
            }
        }
        return null;
    }

    private static boolean eligible(ItemStack stack, Map<ImbuementType, Boolean> active) {
        ImbuementType type = ImbuementWeapons.typeOf(stack);
        return type != null && !active.get(type);
    }
}
