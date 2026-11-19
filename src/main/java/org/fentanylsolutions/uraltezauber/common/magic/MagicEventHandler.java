package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Keeps each player's magic: attaches, copies and syncs it, lets it recover, and wears the mind down or eases it as the
 * player lives.
 */
public final class MagicEventHandler {

    public static final MagicEventHandler INSTANCE = new MagicEventHandler();

    private static final int MIND_INTERVAL = 600;
    private static final double DEATH_RADIUS = 16, MUSIC_RADIUS = 12;
    private static final int DARK_LIGHT = 3, DARK_BELOW_Y = 40;
    private static final int HARVESTS_PER_MINUTE = 5;
    private static final int PETTING_COOLDOWN = 20 * 60 * 5;

    private final List<Record> playing = new ArrayList<>();
    private final Map<Entity, Long> lastPetted = new WeakHashMap<>();
    private final Map<EntityPlayer, Harvests> harvests = new WeakHashMap<>();

    @SubscribeEvent
    public void onEntityConstructing(EntityEvent.EntityConstructing event) {
        if (event.entity instanceof EntityPlayer player) MagicStats.register(player);
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone event) {
        MagicStats original = MagicStats.get(event.original);
        if (original != null) MagicStats.getOrCreate(event.entityPlayer)
            .copyFrom(original, event.wasDeath);
    }

    @SubscribeEvent
    public void onLogin(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        MagicStats.getOrCreate(event.player)
            .syncNow();
    }

    @SubscribeEvent
    public void onRespawn(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent event) {
        MagicStats.getOrCreate(event.player)
            .syncNow();
    }

    @SubscribeEvent
    public void onChangedDimension(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event) {
        MagicStats.getOrCreate(event.player)
            .syncNow();
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.worldObj.isRemote) return;
        MagicStats stats = MagicStats.get(event.player);
        if (stats == null) return;
        // Resent now and then, in case the client was not ready for an earlier copy, as just after joining
        if (event.player.ticksExisted % 100 == 0) stats.markDirty();
        stats.tick();
        if (event.player.ticksExisted % MIND_INTERVAL == 0 && event.player.isEntityAlive()) mind(event.player, stats);
    }

    /** Every 30 seconds: the dark deep below wears at the mind, music within earshot eases it. */
    private void mind(EntityPlayer player, MagicStats stats) {
        World world = player.worldObj;
        int x = MathHelper.floor_double(player.posX), y = MathHelper.floor_double(player.posY),
            z = MathHelper.floor_double(player.posZ);
        if (y < DARK_BELOW_Y && world.getBlockLightValue(x, y + 1, z) <= DARK_LIGHT)
            stats.loseComposure(MagicConfig.darknessComposureLoss);
        long now = world.getTotalWorldTime();
        playing.removeIf(record -> record.endsAt <= now);
        for (Record record : playing) if (record.dimension == world.provider.dimensionId
            && player.getDistanceSq(record.x + 0.5, record.y + 0.5, record.z + 0.5) <= MUSIC_RADIUS * MUSIC_RADIUS) {
                stats.gainComposure(MagicConfig.musicComposureGain);
                break;
            }
    }

    /** Someone who comes to see a mage learns at once what can be sensed of them. */
    @SubscribeEvent
    public void onStartTracking(net.minecraftforge.event.entity.player.PlayerEvent.StartTracking event) {
        if (!(event.entityPlayer instanceof net.minecraft.entity.player.EntityPlayerMP viewer)) return;
        if (event.target instanceof EntityPlayer mage) UralteZauberNetwork.syncMagicPresenceTo(mage, viewer);
        else if (event.target instanceof net.minecraft.entity.EntityLivingBase creature && MobMagic.isSet(creature))
            UralteZauberNetwork.syncMobMagicTo(creature, viewer);
    }

    @SubscribeEvent
    public void onWakeUp(PlayerWakeUpEvent event) {
        EntityPlayer player = event.entityPlayer;
        if (event.wakeImmediatly || player.worldObj.isRemote) return;
        // Only a night slept through: skipped by everyone's sleep, or ended by daylight in bed. Leaving the bed early
        // wakes the player the same way, but at night
        if (!event.updateWorld || player.worldObj.isDaytime()) MagicStats.getOrCreate(player)
            .slept();
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer dead) || dead.worldObj.isRemote) return;
        for (Object other : dead.worldObj.playerEntities) if (other instanceof EntityPlayer witness && witness != dead
            && witness.getDistanceSqToEntity(dead) <= DEATH_RADIUS * DEATH_RADIUS)
            MagicStats.getOrCreate(witness)
                .loseComposure(MagicConfig.nearbyDeathComposureLoss);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onHurt(LivingHurtEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer player) || player.worldObj.isRemote
            || event.source == MagicChanneling.STRAIN
            || event.ammount <= 0) return;
        if (event.source.isMagicDamage() || event.source instanceof ISpellDamageSource) MagicStats.getOrCreate(player)
            .loseComposure(event.ammount * MagicConfig.magicHitComposureLoss);
    }

    @SubscribeEvent
    public void onHarvest(BlockEvent.HarvestDropsEvent event) {
        EntityPlayer player = event.harvester;
        if (player == null || event.world.isRemote
            || event.isSilkTouching
            || !isGrownCrop(event.block, event.blockMetadata)) return;
        Harvests counted = harvests.computeIfAbsent(player, ignored -> new Harvests());
        long now = event.world.getTotalWorldTime();
        if (now - counted.since >= 1200) {
            counted.since = now;
            counted.count = 0;
        }
        if (counted.count++ < HARVESTS_PER_MINUTE) MagicStats.getOrCreate(player)
            .gainComposure(MagicConfig.harvestComposureGain);
    }

    private static boolean isGrownCrop(Block block, int meta) {
        return block instanceof BlockCrops && meta >= 7 || block instanceof BlockNetherWart && meta >= 3;
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.world.isRemote || event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK
            || event.world.getBlock(event.x, event.y, event.z) != Blocks.jukebox) return;
        int dimension = event.world.provider.dimensionId;
        playing.removeIf(
            record -> record.dimension == dimension && record.x == event.x
                && record.y == event.y
                && record.z == event.z);
        ItemStack held = event.entityPlayer.getHeldItem();
        // An empty jukebox takes the record; a full one ejects its own.
        if (event.world.getBlockMetadata(event.x, event.y, event.z) == 0 && held != null
            && held.getItem() instanceof ItemRecord)
            playing.add(
                new Record(
                    dimension,
                    event.x,
                    event.y,
                    event.z,
                    event.world.getTotalWorldTime() + MagicConfig.recordSeconds * 20L));
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (event.block != Blocks.jukebox) return;
        int dimension = event.world.provider.dimensionId;
        playing.removeIf(
            record -> record.dimension == dimension && record.x == event.x
                && record.y == event.y
                && record.z == event.z);
    }

    @SubscribeEvent
    public void onEntityInteract(EntityInteractEvent event) {
        EntityPlayer player = event.entityPlayer;
        if (player.worldObj.isRemote || !player.isSneaking()
            || player.getHeldItem() != null
            || !(event.target instanceof EntityAnimal animal)
            || animal.isDead) return;
        long now = player.worldObj.getTotalWorldTime();
        Long last = lastPetted.get(animal);
        if (!(animal instanceof EntityHorse)) event.setCanceled(true);
        player.swingItem();
        if (player.worldObj instanceof WorldServer world)
            world.func_147487_a("heart", animal.posX, animal.posY + animal.height, animal.posZ, 2, 0.3, 0.2, 0.3, 0);
        if (last != null && now - last < PETTING_COOLDOWN) return;
        lastPetted.put(animal, now);
        MagicStats.getOrCreate(player)
            .gainComposure(MagicConfig.pettingComposureGain);
    }

    private static final class Record {

        private final int dimension, x, y, z;
        private final long endsAt;

        private Record(int dimension, int x, int y, int z, long endsAt) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.endsAt = endsAt;
        }
    }

    private static final class Harvests {

        private long since = Long.MIN_VALUE / 2;
        private int count;
    }

    private MagicEventHandler() {}
}
