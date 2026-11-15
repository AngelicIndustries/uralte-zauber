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
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * Casting channelled spells from a wand. The client charges them; the server is told the shape and what to do with it,
 * and casts from the caster's reserve. Any spell can be bound to any wand. A spell beyond its caster or their reserve
 * draws nothing; one
 * beyond the wand chokes it, spending the mana for nothing, and pushed far beyond, the wand combusts. Wand mana, tier
 * and modifiers play no other part.
 */
public final class ChanneledCasting {

    /** How far ahead of the caster's eyes, and how far below them, a held wand's end is taken to be. */
    private static final double TIP_REACH = 0.8, TIP_DROP = 0.25;

    public enum Action {
        /** Only remember the shape on the wand, as each tuning step does. */
        REMEMBER,
        /** Forget the wand's tuning, so that it follows its wielder's sweet spot again. */
        RESET,
        /** A tap: casts the shape, or lets a sustained spell that is up go. */
        TAP,
        /** Cast from charge mode: casts the shape, replacing a sustained spell that is up. */
        LAUNCH
    }

    /** Carries out a request for the channelled spell selected on the wand in {@code hand}. */
    public static SpellCastResult request(EntityPlayerMP caster, CastingHand hand, ResourceLocation spellId,
        int[] steps, Action action) {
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
        // Each wand keeps its own tuning of each spell, as each tuning step leaves it
        if (action == Action.REMEMBER || action == Action.RESET) {
            if (action == Action.REMEMBER) WandShapes.remember(stack, spellId, shape);
            else WandShapes.clear(stack, spellId);
            syncInventory(caster);
            return SpellCastResult.SUCCESS;
        }

        if (!caster.isEntityAlive() || FrozenEntityState.isFrozen(caster)
            || caster.openContainer != caster.inventoryContainer
            || Possession.active(caster)) return SpellCastResult.CANCELED;
        if (!SpellCastSource.WAND.isEnabledFor(definition)) return SpellCastResult.SOURCE_DISABLED;
        SpellBehavior behavior = SpellCasting.behaviors()
            .get(definition.getBehaviorId());
        if (behavior == null) return SpellCastResult.UNREGISTERED_BEHAVIOR;
        if (!behavior.supportsCast(origin(caster), SpellCastSource.WAND)) return SpellCastResult.UNSUPPORTED_ORIGIN;
        if (profile.sustained() && profile.dispel(caster, action != Action.TAP) && action == Action.TAP)
            return SpellCastResult.SUCCESS;
        int selectedSlot = WandData.getSelectedSlot(stack, slotCount);
        if (!caster.capabilities.isCreativeMode && WandData.getCooldown(stack, slotCount, selectedSlot) > 0)
            return SpellCastResult.ON_COOLDOWN;
        MagicStats stats = MagicStats.getOrCreate(caster);
        // Outflux is a hard limit: nothing needing more mana a tick than it lets out is cast
        if (!stats.canChannel(profile, shape, definition.getElement())) return SpellCastResult.INSUFFICIENT_OUTFLUX;
        // Mana only ever comes from the reserve: stamina and health pay the strain, never the mana itself
        if (!stats.preview(profile, shape, definition.getElement())
            .covers()) return SpellCastResult.INSUFFICIENT_RESERVE;
        // So is the wand's conductivity, but pushing past it is punished: the mana is lost on the wand
        if (!conducts(stack, stats, profile, shape, definition.getElement())) {
            overload(caster, hand, stack, wand, slotCount, selectedSlot, definition, profile, shape);
            return SpellCastResult.CONDUCTIVITY_EXCEEDED;
        }
        return cast(caster, stack, hand, wand, slotCount, selectedSlot, definition, behavior, profile, shape);
    }

    /** Whether the wand's conductivity lets through the mana a tick this shape needs. */
    public static boolean conducts(ItemStack wand, MagicStats stats, ChannelProfile profile, int[] steps,
        SpellElement element) {
        return stats.flowOf(profile, steps, element) <= MagicChanneling.wandConductivity(wand) * (1 + 1.0E-9);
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
        double chance = stats.castInstability(profile, element, stats.preview(profile, steps, element));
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
            profile.cost(steps),
            profile.formationTicks(),
            definition.getId()
                .getResourcePath());
        stats.syncNow();
        if (!caster.capabilities.isCreativeMode && !profile.sustained()) WandData
            .setCooldown(stack, wand.getManaCapacity(stack), slotCount, selectedSlot, resolved.getCooldownTicks());
        if (misfire == ChannelProfile.Misfire.FIZZLE || misfire == ChannelProfile.Misfire.BACKFIRE) {
            fizzle(caster);
            UralteZauberNetwork.sendStatusMessage(
                caster,
                misfire == ChannelProfile.Misfire.FIZZLE ? "message.uraltezauber.misfire.fizzle"
                    : "message.uraltezauber.misfire.backfire");
            if (misfire == ChannelProfile.Misfire.BACKFIRE) profile.backfire(caster, steps);
            syncInventory(caster);
            return SpellCastResult.SUCCESS;
        }
        if (misfire == ChannelProfile.Misfire.SURGE) {
            UralteZauberNetwork.sendStatusMessage(caster, "message.uraltezauber.misfire.surge");
            MagicChanneling.strain(caster, draw.staminaDrain() * (MagicConfig.surgeStaminaMultiplier - 1));
        }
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

    /**
     * The mage pushes more through the wand than it conducts: the spell never forms, the mana is drawn and lost, the
     * wand smokes and chokes, and pushed far enough past its conductivity, it combusts, burning away and setting the
     * mage alight.
     */
    private static void overload(EntityPlayerMP caster, CastingHand hand, ItemStack stack, WandItem wand, int slotCount,
        int selectedSlot, SpellDefinition definition, ChannelProfile profile, int[] steps) {
        MagicStats stats = MagicStats.getOrCreate(caster);
        SpellElement element = definition.getElement();
        double over = stats.flowOf(profile, steps, element) / Math.max(1.0E-9, MagicChanneling.wandConductivity(stack));
        MagicChanneling.cast(
            caster,
            element,
            profile.cost(steps),
            profile.formationTicks(),
            definition.getId()
                .getResourcePath() + " (wand overload)");
        stats.noteRoll(String.format(Locale.ROOT, "wand overloaded x%.2f", over));
        stats.syncNow();
        if (!caster.capabilities.isCreativeMode) WandData
            .setCooldown(stack, wand.getManaCapacity(stack), slotCount, selectedSlot, definition.getCooldownTicks());
        boolean combusts = over > MagicChanneling.wandBurstsAt();
        net.minecraft.util.Vec3 tip = wandTip(caster);
        double x = tip.xCoord, y = tip.yCoord, z = tip.zCoord;
        if (caster.worldObj instanceof WorldServer world) {
            world.func_147487_a("largesmoke", x, y, z, combusts ? 24 : 12, 0.15, 0.15, 0.15, 0.03);
            if (combusts) {
                world.func_147487_a("flame", x, y, z, 30, 0.25, 0.25, 0.25, 0.06);
                world.func_147487_a("lava", x, y, z, 6, 0.1, 0.1, 0.1, 0);
                world.func_147487_a(
                    "iconcrack_" + net.minecraft.item.Item.getIdFromItem(stack.getItem()),
                    x,
                    y,
                    z,
                    16,
                    0.1,
                    0.1,
                    0.1,
                    0.08);
            }
        }
        if (combusts) {
            caster.worldObj.playSoundEffect(x, y, z, "mob.ghast.fireball", 0.8F, 0.9F);
            caster.worldObj.playSoundEffect(x, y, z, "fire.ignite", 1, 0.8F);
            caster.worldObj.playSoundEffect(x, y, z, "random.break", 0.9F, 0.8F);
            caster.setFire(MagicConfig.wandCombustionFireSeconds);
            PlayerHandCompat.setItem(caster, hand, null);
        } else caster.worldObj.playSoundEffect(x, y, z, "random.fizz", 0.9F, 0.6F);
        caster.swingItem();
        syncInventory(caster);
    }

    private static void syncInventory(EntityPlayerMP caster) {
        caster.inventory.markDirty();
        caster.inventoryContainer.detectAndSendChanges();
    }

    /** About where a held wand's end is: ahead of the caster's eyes and a little below, where they can see it. */
    private static net.minecraft.util.Vec3 wandTip(EntityPlayerMP caster) {
        net.minecraft.util.Vec3 look = caster.getLookVec();
        return net.minecraft.util.Vec3.createVectorHelper(
            caster.posX + look.xCoord * TIP_REACH,
            caster.posY + caster.getEyeHeight() - TIP_DROP + look.yCoord * TIP_REACH,
            caster.posZ + look.zCoord * TIP_REACH);
    }

    /** Smoke from the wand's end, in front of the caster where they can see it, and a fizz. */
    private static void fizzle(EntityPlayerMP caster) {
        net.minecraft.util.Vec3 tip = wandTip(caster);
        double x = tip.xCoord, y = tip.yCoord, z = tip.zCoord;
        caster.worldObj.playSoundEffect(x, y, z, "random.fizz", 0.9F, 1.2F);
        if (caster.worldObj instanceof WorldServer world)
            world.func_147487_a("largesmoke", x, y, z, 14, 0.15, 0.15, 0.15, 0.02);
    }

    private static SpellCastOrigin origin(EntityPlayerMP caster) {
        return SpellCastOrigin.entity(caster, SpellOwnership.resolve(caster));
    }

    private ChanneledCasting() {}
}
