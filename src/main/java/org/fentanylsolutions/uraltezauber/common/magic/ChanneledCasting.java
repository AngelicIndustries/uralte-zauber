package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Locale;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellDiscoverEvent;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.fentanylsolutions.uraltezauber.common.wand.WandProgression;

/**
 * Casting channelled spells from a wand. The client charges them; the server is told the shape and what to do with it,
 * and casts from the caster's reserve. Wand mana, tier and modifiers play no part.
 */
public final class ChanneledCasting {

    public enum Action {
        /** Only remember the shape, as when charge mode is left without casting. */
        REMEMBER,
        /** A tap: casts the shape, or lets a sustained spell that is up go. */
        TAP,
        /** Cast from charge mode: casts the shape, replacing a sustained spell that is up. */
        LAUNCH
    }

    /** Carries out a request for the channelled spell selected on the wand in {@code hand}. */
    public static SpellCastResult request(EntityPlayerMP caster, CastingHand hand, ResourceLocation spellId,
        int[] steps, Action action) {
        if (action == Action.REMEMBER) {
            // Charge mode may have ended because the wand was put away; the tuning is kept all the same
            if (!ChanneledSpells.isChanneled(spellId)) return SpellCastResult.UNKNOWN_SPELL;
            MagicStats.getOrCreate(caster)
                .rememberShape(spellId, steps);
            return SpellCastResult.SUCCESS;
        }
        ItemStack stack = hand == null ? null : PlayerHandCompat.getItem(caster, hand);
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) return SpellCastResult.INVALID_CASTING_ITEM;
        int slotCount = wand.getSpellSlotCount(stack);
        if (slotCount <= 0 || !spellId.equals(WandData.getSelectedSpell(stack, slotCount)))
            return SpellCastResult.INVALID_CASTING_ITEM;
        ChannelProfile profile = ChanneledSpells.get(spellId);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (profile == null || definition == null) return SpellCastResult.UNKNOWN_SPELL;
        int[] shape = profile.clamp(steps);
        MagicStats.getOrCreate(caster)
            .rememberShape(spellId, shape);

        if (!caster.isEntityAlive() || FrozenEntityState.isFrozen(caster)
            || caster.openContainer != caster.inventoryContainer
            || Possession.active(caster)) return SpellCastResult.CANCELED;
        if (!SpellCastSource.WAND.isEnabledFor(definition)) return SpellCastResult.SOURCE_DISABLED;
        SpellBehavior behavior = SpellCasting.behaviors()
            .get(definition.getBehaviorId());
        if (behavior == null) return SpellCastResult.UNREGISTERED_BEHAVIOR;
        if (!behavior.supportsCast(origin(caster), SpellCastSource.WAND)) return SpellCastResult.UNSUPPORTED_ORIGIN;
        if (profile.sustained() && profile.dispel(caster) && action == Action.TAP) return SpellCastResult.SUCCESS;
        int selectedSlot = WandData.getSelectedSlot(stack, slotCount);
        if (!caster.capabilities.isCreativeMode && WandData.getCooldown(stack, slotCount, selectedSlot) > 0)
            return SpellCastResult.ON_COOLDOWN;
        return cast(caster, stack, hand, wand, slotCount, selectedSlot, definition, behavior, profile, shape);
    }

    /** As {@link #request}, telling the caster why it failed. */
    public static void requestAndReport(EntityPlayerMP caster, CastingHand hand, ResourceLocation spellId, int[] steps,
        Action action) {
        SpellCastResult result = request(caster, hand, spellId, steps, action);
        if (result.shouldNotifyPlayer()) caster
            .addChatMessage(new ChatComponentTranslation("message.uraltezauber.cast." + result.getSerializedName()));
    }

    private static SpellCastResult cast(EntityPlayerMP caster, ItemStack stack, CastingHand hand, WandItem wand,
        int slotCount, int selectedSlot, SpellDefinition definition, SpellBehavior behavior, ChannelProfile profile,
        int[] steps) {
        SpellCastEvent.Pre pre = new SpellCastEvent.Pre(
            SpellCastSource.WAND,
            definition,
            caster,
            profile.modifiers(steps));
        if (MinecraftForge.EVENT_BUS.post(pre)) return SpellCastResult.CANCELED;
        ResolvedSpellProfile resolved = pre.getProfile();

        MagicStats stats = MagicStats.getOrCreate(caster);
        SpellElement element = definition.getElement();
        double chance = stats.instability(profile.instability(), profile.shaping(steps), element);
        double roll = caster.getRNG()
            .nextDouble();
        ChannelProfile.Misfire misfire = roll < chance ? profile.misfire(
            caster.getRNG()
                .nextDouble())
            : null;
        stats.noteRoll(
            String.format(
                Locale.ROOT,
                "%s %.3f < %.3f: %s",
                definition.getId()
                    .getResourcePath(),
                roll,
                chance,
                misfire == null ? "stable"
                    : misfire.name()
                        .toLowerCase(Locale.ROOT)));

        MagicDraw.Result draw = MagicChanneling.cast(
            caster,
            element,
            profile.baseCost(steps),
            definition.getId()
                .getResourcePath());
        stats.syncNow();
        if (!caster.capabilities.isCreativeMode && !profile.sustained()) WandData
            .setCooldown(stack, wand.getManaCapacity(stack), slotCount, selectedSlot, resolved.getCooldownTicks());
        if (misfire == ChannelProfile.Misfire.FIZZLE || misfire == ChannelProfile.Misfire.BACKFIRE) {
            fizzle(caster);
            if (misfire == ChannelProfile.Misfire.BACKFIRE) profile.backfire(caster, steps);
            syncInventory(caster);
            return SpellCastResult.SUCCESS;
        }
        if (misfire == ChannelProfile.Misfire.SURGE) MagicChanneling.strain(caster, draw.staminaDrain() * 2);
        if (!caster.isEntityAlive()) return SpellCastResult.SUCCESS;

        SpellCastContext context = new SpellCastContext(origin(caster), resolved, SpellCastSource.WAND);
        boolean succeeded = PlayerHandCompat
            .withHand(caster, hand, () -> profile.cast(caster, behavior, context, steps));
        caster.swingItem();
        if (!succeeded) {
            syncInventory(caster);
            return SpellCastResult.FAILED;
        }
        MinecraftForge.EVENT_BUS
            .post(new SpellCastEvent.Post(SpellCastSource.WAND, definition, caster, resolved.getModifiers()));
        WandProgression.awardSuccessfulCast(caster, stack, wand, resolved);
        SpellDiscovery.discover(caster, definition.getId(), SpellDiscoverEvent.Source.CASTING);
        UralteZauberNetwork.syncPlayerData(caster);
        syncInventory(caster);
        return SpellCastResult.SUCCESS;
    }

    private static void syncInventory(EntityPlayerMP caster) {
        caster.inventory.markDirty();
        caster.inventoryContainer.detectAndSendChanges();
    }

    private static void fizzle(EntityPlayerMP caster) {
        caster.worldObj.playSoundAtEntity(caster, "random.fizz", 0.6F, 1.4F);
        if (caster.worldObj instanceof WorldServer world) world.func_147487_a(
            "smoke",
            caster.posX,
            caster.posY + caster.getEyeHeight() - 0.3,
            caster.posZ,
            12,
            0.25,
            0.25,
            0.25,
            0.02);
    }

    private static SpellCastOrigin origin(EntityPlayerMP caster) {
        return SpellCastOrigin.entity(caster, SpellOwnership.resolve(caster));
    }

    private ChanneledCasting() {}
}
