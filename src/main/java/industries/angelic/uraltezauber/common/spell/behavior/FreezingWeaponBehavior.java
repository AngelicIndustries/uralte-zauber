package industries.angelic.uraltezauber.common.spell.behavior;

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

/** Official player-only timed frost imbuement for the first eligible sword or bow. */
public final class FreezingWeaponBehavior implements SpellBehavior, PricedSpell {

    /** Official arrow entity-data key, retained for compatibility with other freezing-arrow sources. */
    public static final String FREEZING_ARROW_NBT_KEY = "frostLevel";
    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.freezing_weapon";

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
        if (hasActiveImbuement(player, owner, time)) {
            return false;
        }
        ItemStack target = findTarget(player);
        if (target == null) {
            return false;
        }
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (duration <= 0) {
            return false;
        }
        int level = ImbueWeaponBehavior.levelForPotency(
            context.getProfile()
                .getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
        ItemImbuementData.apply(target, ImbuementType.FREEZING_WEAPON, owner, time + duration, level);
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.FREEZING_WEAPON, player);
        float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, pitch);
        return true;
    }

    /** Not with no sword or bow at hand, nor while one already freezes with it; nothing is drawn for it. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        if (hasActiveImbuement(caster, caster.getUniqueID(), caster.worldObj.getTotalWorldTime()))
            return Price.refused("message.uraltezauber.cast.already_affected");
        return findTarget(caster) == null ? Price.refused("message.uraltezauber.cast.no_weapon") : Price.DIAL;
    }

    private static boolean hasActiveImbuement(EntityPlayer player, UUID owner, long time) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (isActive(stack, owner, time)) {
                return true;
            }
        }
        for (ItemStack stack : player.inventory.armorInventory) {
            if (isActive(stack, owner, time)) {
                return true;
            }
        }
        return isActive(player.inventory.getItemStack(), owner, time)
            || isActive(PlayerHandCompat.getItem(player, CastingHand.OFF_HAND), owner, time);
    }

    private static boolean isActive(ItemStack stack, UUID owner, long time) {
        return ItemImbuementData.isActive(stack, ImbuementType.FREEZING_WEAPON, owner, time);
    }

    private static ItemStack findTarget(EntityPlayer player) {
        ItemStack main = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
        if (ImbuementWeapons.isWeapon(main)) {
            return main;
        }
        ItemStack off = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        if (off != main && ImbuementWeapons.isWeapon(off)) {
            return off;
        }
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.inventory.mainInventory[slot];
            if (stack != main && stack != off && ImbuementWeapons.isWeapon(stack)) {
                return stack;
            }
        }
        return null;
    }
}
