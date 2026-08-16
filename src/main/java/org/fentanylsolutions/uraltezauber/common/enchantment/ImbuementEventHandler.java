package org.fentanylsolutions.uraltezauber.common.enchantment;

import java.util.Iterator;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.behavior.FreezingWeaponBehavior;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Enforces expiry and ownership for spell-applied weapon enchantments. */
public final class ImbuementEventHandler {

    public static final ImbuementEventHandler INSTANCE = new ImbuementEventHandler();
    private static final String BOW_DAMAGE_APPLIED_KEY = "uraltezauber:magic_bow_applied";
    private static final int SWORD_FROST_TICKS_PER_LEVEL = 200;
    private static final int ARROW_FROST_TICKS_PER_LEVEL = 150;

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.worldObj.isRemote || player.ticksExisted % 20 != 0) {
            return;
        }
        if (sanitizePlayer(player)) {
            sync(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onAttackEntity(AttackEntityEvent event) {
        if (!event.entityPlayer.worldObj.isRemote && sanitizeHands(event.entityPlayer)) {
            sync(event.entityPlayer);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.world.isRemote) {
            return;
        }
        if (event.entity instanceof EntityItem item) {
            ItemImbuementData.stripAll(item.getEntityItem());
            return;
        }
        if (!(event.entity instanceof EntityArrow arrow) || !(arrow.shootingEntity instanceof EntityPlayer player)) {
            return;
        }
        if (!arrow.getEntityData()
            .getBoolean(BOW_DAMAGE_APPLIED_KEY)) {
            int level = activeBowLevel(player, ImbuementType.MAGIC_BOW);
            if (level > 0) {
                arrow.setDamage(ImbuementWeapons.bowDamage(arrow.getDamage(), level));
                arrow.getEntityData()
                    .setBoolean(BOW_DAMAGE_APPLIED_KEY, true);
            }
        }
        if (activeBowLevel(player, ImbuementType.FLAMING_WEAPON) > 0) {
            arrow.setFire(100);
        }
        int freezingLevel = activeBowLevel(player, ImbuementType.FREEZING_WEAPON);
        if (freezingLevel > 0) {
            arrow.getEntityData()
                .setInteger(FreezingWeaponBehavior.FREEZING_ARROW_NBT_KEY, freezingLevel);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onLivingHurt(LivingHurtEvent event) {
        if (event.entityLiving.worldObj.isRemote) {
            return;
        }
        if (event.source.getEntity() instanceof EntityPlayer player) {
            ItemStack weapon = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
            UUID owner = player.getUniqueID();
            long time = player.worldObj.getTotalWorldTime();
            ItemImbuementData.sanitize(weapon, owner, time);
            int flamingLevel = ImbuementWeapons.isSword(weapon)
                ? ItemImbuementData.getActiveLevel(weapon, ImbuementType.FLAMING_WEAPON, owner, time)
                : 0;
            if (ignite(event.entityLiving, flamingLevel)) {
                spawnHitFlames(event.entityLiving);
            }
            int freezingLevel = ImbuementWeapons.isSword(weapon)
                ? ItemImbuementData.getActiveLevel(weapon, ImbuementType.FREEZING_WEAPON, owner, time)
                : 0;
            freeze(event.entityLiving, freezingLevel, SWORD_FROST_TICKS_PER_LEVEL);
        }
        if (event.source.getSourceOfDamage() instanceof EntityArrow arrow) {
            int freezingLevel = arrow.getEntityData()
                .getInteger(FreezingWeaponBehavior.FREEZING_ARROW_NBT_KEY);
            freeze(event.entityLiving, freezingLevel, ARROW_FROST_TICKS_PER_LEVEL);
        }
    }

    static boolean ignite(EntityLivingBase target, int level) {
        if (level <= 0 || SpellDamage.isImmune(SpellDamageType.FIRE, target)) {
            return false;
        }
        target.setFire(level * 4);
        return true;
    }

    static boolean freeze(EntityLivingBase target, int level, int ticksPerLevel) {
        if (level <= 0 || ticksPerLevel <= 0
            || ModPotions.frost == null
            || SpellDamage.isImmune(SpellDamageType.FROST, target)) {
            return false;
        }
        target.addPotionEffect(new PotionEffect(ModPotions.frost.id, level * ticksPerLevel, 0));
        return true;
    }

    private static void spawnHitFlames(EntityLivingBase target) {
        if (!(target.worldObj instanceof WorldServer server)) {
            return;
        }
        double height = Math.max(target.boundingBox.maxY - target.boundingBox.minY, target.height);
        server.func_147487_a(
            "flame",
            target.posX,
            target.boundingBox.minY + height * 0.5,
            target.posZ,
            16,
            Math.max(0.2, target.width * 0.45),
            Math.max(0.25, height * 0.4),
            Math.max(0.2, target.width * 0.45),
            0.025);
    }

    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        if (!event.player.worldObj.isRemote && event.entityItem != null) {
            ItemImbuementData.stripAll(event.entityItem.getEntityItem());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        if (!event.entityLiving.worldObj.isRemote && event.entityLiving instanceof EntityPlayer player) {
            strip(player.inventory.mainInventory);
            strip(player.inventory.armorInventory);
            ItemImbuementData.stripAll(player.inventory.getItemStack());
            stripOffhand(player);
            player.inventory.markDirty();
        }
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (event.entityLiving.worldObj.isRemote) {
            return;
        }
        Iterator<EntityItem> drops = event.drops.iterator();
        while (drops.hasNext()) {
            EntityItem drop = drops.next();
            if (drop != null) {
                ItemImbuementData.stripAll(drop.getEntityItem());
            }
        }
    }

    public static boolean sanitizePlayer(EntityPlayer player) {
        UUID owner = player.getUniqueID();
        long time = player.worldObj.getTotalWorldTime();
        boolean changed = sanitize(player.inventory.mainInventory, owner, time);
        changed |= sanitize(player.inventory.armorInventory, owner, time);
        changed |= ItemImbuementData.sanitize(player.inventory.getItemStack(), owner, time);
        ItemStack offhand = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        if (offhand != null && offhand != PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND)) {
            changed |= ItemImbuementData.sanitize(offhand, owner, time);
        }
        return changed;
    }

    private static boolean sanitizeHands(EntityPlayer player) {
        UUID owner = player.getUniqueID();
        long time = player.worldObj.getTotalWorldTime();
        boolean changed = ItemImbuementData
            .sanitize(PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND), owner, time);
        changed |= ItemImbuementData.sanitize(PlayerHandCompat.getItem(player, CastingHand.OFF_HAND), owner, time);
        return changed;
    }

    private static int activeBowLevel(EntityPlayer player, ImbuementType type) {
        UUID owner = player.getUniqueID();
        long time = player.worldObj.getTotalWorldTime();
        ItemStack main = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
        ItemStack off = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        ItemImbuementData.sanitize(main, owner, time);
        ItemImbuementData.sanitize(off, owner, time);
        return Math.max(
            ImbuementWeapons.isBow(main) ? ItemImbuementData.getActiveLevel(main, type, owner, time) : 0,
            ImbuementWeapons.isBow(off) ? ItemImbuementData.getActiveLevel(off, type, owner, time) : 0);
    }

    private static boolean sanitize(ItemStack[] stacks, UUID owner, long time) {
        boolean changed = false;
        for (ItemStack stack : stacks) {
            changed |= ItemImbuementData.sanitize(stack, owner, time);
        }
        return changed;
    }

    private static void strip(ItemStack[] stacks) {
        for (ItemStack stack : stacks) {
            ItemImbuementData.stripAll(stack);
        }
    }

    private static void stripOffhand(EntityPlayer player) {
        ItemStack offhand = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        if (offhand != null && offhand != PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND)) {
            ItemImbuementData.stripAll(offhand);
        }
    }

    private static void sync(EntityPlayer player) {
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        if (player.openContainer != player.inventoryContainer) {
            player.openContainer.detectAndSendChanges();
        }
    }

    private ImbuementEventHandler() {}
}
