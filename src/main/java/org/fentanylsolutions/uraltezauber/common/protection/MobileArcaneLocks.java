package org.fentanylsolutions.uraltezauber.common.protection;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Server-authoritative Arcane Lock state for chest minecarts and optional chest boats. */
public final class MobileArcaneLocks {

    public static final MobileArcaneLocks INSTANCE = new MobileArcaneLocks();

    public static final int ACTION_STATE_UNLOCKED = 0;
    public static final int ACTION_STATE_LOCKED = 1;
    public static final int ACTION_PULSE = 2;
    public static final int ACTION_LOCK = 3;
    public static final int ACTION_UNLOCK = 4;
    public static final int ACTION_OPEN = 5;
    public static final int ACTION_CLOSE = 6;

    private static final String OWNER_KEY = "uraltezauberMobileArcaneLockOwner";
    /** This bit is deliberately not authoritative; it is populated by the S2C packet on clients. */
    public static final String CLIENT_LOCKED_KEY = "uraltezauberMobileArcaneLockClientLocked";
    private static final String EFR_CHEST_BOAT = "ganymedes01.etfuturum.entities.EntityNewBoatWithChest";
    private static final Map<Entity, Long> DENIAL_PULSES = new WeakHashMap<>();

    public static boolean supports(Entity entity) {
        if (entity == null || !(entity instanceof IInventory)) return false;
        if (entity instanceof EntityMinecartChest) return true;
        // Keep Et Futurum Requiem optional: subclasses are accepted by name without a class reference.
        Class<?> type = entity.getClass();
        while (type != null && type != Entity.class) {
            if (EFR_CHEST_BOAT.equals(type.getName())) return true;
            type = type.getSuperclass();
        }
        return false;
    }

    public static UUID owner(Entity entity) {
        if (!supports(entity)) return null;
        String value = entity.getEntityData()
            .getString(OWNER_KEY);
        if (value == null || value.isEmpty()) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException invalid) {
            // Corrupt locks fail closed, matching ArcaneLocks tile semantics.
            return new UUID(0L, 0L);
        }
    }

    public static boolean isLocked(Entity entity) {
        if (!supports(entity)) return false;
        if (entity.worldObj != null && entity.worldObj.isRemote) return entity.getEntityData()
            .getBoolean(CLIENT_LOCKED_KEY);
        return owner(entity) != null;
    }

    /** Applies an S2C state/action to the client-side entity data after the proxy validates its UUID. */
    public static void receiveClientAction(Entity entity, int action) {
        if (entity == null || !supports(entity) || entity.worldObj == null || !entity.worldObj.isRemote) return;
        if (action == ACTION_STATE_LOCKED || action == ACTION_LOCK) entity.getEntityData()
            .setBoolean(CLIENT_LOCKED_KEY, true);
        else if (action == ACTION_STATE_UNLOCKED || action == ACTION_UNLOCK) entity.getEntityData()
            .setBoolean(CLIENT_LOCKED_KEY, false);
    }

    public static boolean bypass(EntityPlayer player) {
        return player != null && player.capabilities.isCreativeMode
            && (GameplayConfig.creativeBypassesArcaneLock || player.canCommandSenderUseCommand(2, "gamemode"));
    }

    public static boolean canAccess(EntityPlayer player, Entity entity) {
        if (player == null || !supports(entity) || player.worldObj != entity.worldObj) return false;
        if (bypass(player)) return true;
        UUID id = owner(entity);
        if (id == null || id.equals(player.getUniqueID())) return true;
        EntityPlayer online = entity.worldObj.func_152378_a(id);
        return online != null && SpellRelations.isAllied(OwnerIdentity.of(online), OwnerIdentity.of(player));
    }

    public static boolean isArcaneLockSelected(EntityPlayer player) {
        if (player == null) return false;
        net.minecraft.item.ItemStack stack = PlayerHandCompat.getPreferredWand(player);
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) return false;
        return SpellIds.ARCANE_LOCK.equals(WandData.getSelectedSpell(stack, wand.getSpellSlotCount(stack)));
    }

    public static boolean canBreak(OwnerIdentity actor, Entity entity) {
        if (!supports(entity)) return true;
        UUID id = owner(entity);
        if (id == null) return true;
        if (actor == null) return false;
        if (actor.getEntity() instanceof EntityPlayer player && bypass(player)) return true;
        return id.equals(actor.getId());
    }

    public static boolean canBreak(Entity actor, Entity entity) {
        return actor == null ? canBreak((OwnerIdentity) null, entity) : canBreak(OwnerIdentity.of(actor), entity);
    }

    public static boolean canBreak(DamageSource source, Entity entity) {
        return canBreak(source == null ? null : source.getEntity(), entity);
    }

    /** Toggles a mobile lock. This method is server-only and performs no client prediction. */
    public static boolean toggle(EntityPlayer player, Entity entity) {
        if (player == null || entity == null
            || entity.worldObj == null
            || entity.worldObj.isRemote
            || !supports(entity)
            || player.worldObj != entity.worldObj) return false;
        UUID current = owner(entity);
        if (current != null && !current.equals(player.getUniqueID()) && !bypass(player)) return false;
        if (!SpellProtections.canDamage(OwnerIdentity.of(player), entity)) return false;
        boolean locked = current == null;
        if (locked) entity.getEntityData()
            .setString(
                OWNER_KEY,
                player.getUniqueID()
                    .toString());
        else entity.getEntityData()
            .removeTag(OWNER_KEY);
        entity.getEntityData()
            .setBoolean(CLIENT_LOCKED_KEY, locked);
        UralteZauberNetwork
            .broadcastMobileArcaneLockAction(entity.worldObj, entity, locked ? ACTION_LOCK : ACTION_UNLOCK);
        return true;
    }

    /** Called from inventory open/close hooks after vanilla has accepted the container. */
    public static void inventoryOpened(IInventory inventory) {
        if (inventory instanceof Entity entity && supports(entity)
            && entity.worldObj != null
            && !entity.worldObj.isRemote)
            UralteZauberNetwork.broadcastMobileArcaneLockAction(entity.worldObj, entity, ACTION_OPEN);
    }

    public static void inventoryClosed(IInventory inventory) {
        if (inventory instanceof Entity entity && supports(entity)
            && entity.worldObj != null
            && !entity.worldObj.isRemote)
            UralteZauberNetwork.broadcastMobileArcaneLockAction(entity.worldObj, entity, ACTION_CLOSE);
    }

    public static void denialPulse(Entity entity) {
        if (entity == null || !supports(entity) || entity.worldObj == null || entity.worldObj.isRemote) return;
        long now = entity.worldObj.getTotalWorldTime();
        Long previous = DENIAL_PULSES.get(entity);
        if (previous == null || now - previous >= 10L) {
            DENIAL_PULSES.put(entity, now);
            UralteZauberNetwork.broadcastMobileArcaneLockAction(entity.worldObj, entity, ACTION_PULSE);
        }
    }

    /** Sends the persisted state to a player as soon as tracking starts (including after a reload). */
    @SubscribeEvent
    public void startTracking(StartTracking event) {
        if (!(event.entityPlayer instanceof net.minecraft.entity.player.EntityPlayerMP player) || event.target == null
            || !supports(event.target)
            || event.target.worldObj.isRemote) return;
        UralteZauberNetwork.sendMobileArcaneLockState(player, event.target);
    }

    @SubscribeEvent
    public void interact(EntityInteractEvent event) {
        Entity target = event.target;
        if (!supports(target)) return;
        // A chest normally consumes right click before the wand gets a chance to ray-cast.
        // Cancel only for the selected Arcane Lock spell, preserving ordinary chest use.
        if (isArcaneLockSelected(event.entityPlayer)) {
            event.setCanceled(true);
            return;
        }
        if (!canAccess(event.entityPlayer, target)) {
            event.setCanceled(true);
            denialPulse(target);
        }
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        if (event.target != null && supports(event.target) && !canBreak(event.entityPlayer, event.target))
            event.setCanceled(true);
    }

    private MobileArcaneLocks() {}
}
