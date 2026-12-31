package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.enchantment.ImbuementEventHandler;
import industries.angelic.uraltezauber.common.enchantment.ImbuementType;
import industries.angelic.uraltezauber.common.enchantment.ImbuementWeapons;
import industries.angelic.uraltezauber.common.enchantment.ItemImbuementData;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;

/** Exact 1.12 selection and level rules, backed by item-bound 1.7-safe timers. */
public final class ImbueWeaponBehavior implements SpellBehavior, PricedSpell {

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

    /** Not with no sword or bow at hand, nor while each kind at hand is already imbued; nothing is drawn for it. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        if (findTarget(caster, activeTypes(caster, caster.getUniqueID(), caster.worldObj.getTotalWorldTime())) != null)
            return Price.DIAL;
        Map<ImbuementType, Boolean> none = new EnumMap<>(ImbuementType.class);
        for (ImbuementType type : ImbuementType.values()) none.put(type, false);
        return findTarget(caster, none) == null ? Price.refused("message.uraltezauber.cast.no_weapon")
            : Price.refused("message.uraltezauber.cast.already_affected");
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
