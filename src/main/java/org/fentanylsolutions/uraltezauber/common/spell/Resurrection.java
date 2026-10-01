package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S06PacketUpdateHealth;
import net.minecraft.network.play.server.S1FPacketSetExperience;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.fentanylsolutions.uraltezauber.api.spell.event.ResurrectionEvent;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Death records outlive removal from loadedEntityList, but never a normal respawn or logout. */
public final class Resurrection {

    public static final Resurrection INSTANCE = new Resurrection();
    private static final Map<EntityPlayerMP, Death> DEAD = new WeakHashMap<>();

    @com.github.bsideup.jabel.Desugar
    public record Death(int dimension, long time, double x, double y, double z, float yaw, float pitch) {

        public boolean ready(long now, int wait) {
            return now > time && now - time > wait;
        }

        public double distanceSq(double px, double py, double pz) {
            return (px - x) * (px - x) + (py - y) * (py - y) + (pz - z) * (pz - z);
        }
    }

    public static int waitTicks(int base, double potency) {
        if (!Double.isFinite(potency) || potency <= 0) return Integer.MAX_VALUE;
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, base / potency));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void died(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP player) remember(player);
    }

    private static void remember(EntityPlayerMP player) {
        DEAD.put(
            player,
            new Death(
                player.dimension,
                player.worldObj.getTotalWorldTime(),
                player.posX,
                player.boundingBox.minY,
                player.posZ,
                player.rotationYaw,
                player.rotationPitch));
    }

    public static boolean cast(EntityPlayerMP caster, double radius, int wait) {
        if (!Double.isFinite(radius) || radius <= 0 || radius > 128 || !caster.isEntityAlive()) return false;
        EntityPlayerMP nearest = null;
        double best = radius * radius;
        for (Object object : MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) {
            if (!(object instanceof EntityPlayerMP target) || target == caster
                || target.isEntityAlive()
                || target.worldObj != caster.worldObj
                || !SpellRelations.isAllied(caster, target)) continue;
            Death death = DEAD.get(target);
            if (death == null || death.dimension != caster.dimension
                || !death.ready(caster.worldObj.getTotalWorldTime(), wait)) continue;
            double distance = death.distanceSq(caster.posX, caster.boundingBox.minY, caster.posZ);
            if (distance < best) {
                best = distance;
                nearest = target;
            }
        }
        if (nearest == null || MinecraftForge.EVENT_BUS.post(new ResurrectionEvent(nearest, caster))) return false;
        Death death = DEAD.remove(nearest);
        var manager = MinecraftServer.getServer()
            .getConfigurationManager();
        // Let vanilla/Forge clone capabilities and apply keepInventory exactly once. Never copy a death inventory.
        EntityPlayerMP revived = manager.respawnPlayer(nearest, death.dimension, false);
        revived.playerNetServerHandler.playerEntity = revived;
        if (revived.dimension != death.dimension) manager.transferPlayerToDimension(revived, death.dimension);
        revived.experience = 0;
        revived.experienceLevel = 0;
        revived.experienceTotal = 0;
        revived.getEntityData()
            .removeTag("Potion Core - Health Fix");
        revived.setHealth(revived.getMaxHealth() / 2);
        revived.playerNetServerHandler.setPlayerLocation(death.x, death.y, death.z, death.yaw, death.pitch);
        revived.playerNetServerHandler.sendPacket(new S1FPacketSetExperience(0, 0, 0));
        revived.playerNetServerHandler.sendPacket(
            new S06PacketUpdateHealth(
                revived.getHealth(),
                revived.getFoodStats()
                    .getFoodLevel(),
                revived.getFoodStats()
                    .getSaturationLevel()));
        manager.syncPlayerInventory(revived);
        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.RESURRECTION, revived.worldObj, death.x, death.y, death.z, 1);
        revived.worldObj.playSoundAtEntity(revived, "uraltezauber:spell.resurrection", 1, 1);
        manager.sendChatMsg(
            new ChatComponentTranslation(
                "spell.uraltezauber.resurrection.resurrect_ally",
                revived.getCommandSenderName(),
                caster.getCommandSenderName()));
        return true;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = MinecraftServer.getServer();
        if (server == null) return;
        var players = server.getConfigurationManager().playerEntityList;
        DEAD.keySet()
            .removeIf(player -> player.isEntityAlive() || !players.contains(player));
        for (Object object : players)
            if (object instanceof EntityPlayerMP player && !player.isEntityAlive() && !DEAD.containsKey(player))
                remember(player);
        for (Object object : players) if (object instanceof EntityPlayerMP observer && observer.isEntityAlive()
            && observer.worldObj.getTotalWorldTime() % 10 == 0) {
                var stack = observer.getHeldItem();
                if (stack == null || !(stack.getItem() instanceof WandItem wand)
                    || !SpellIds.RESURRECTION.equals(WandData.getSelectedSpell(stack, wand.getSpellSlotCount(stack))))
                    continue;
                int wait = SpellDataManager.current()
                    .require(SpellIds.RESURRECTION)
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.WAIT_TIME);
                for (var entry : DEAD.entrySet()) {
                    var death = entry.getValue();
                    if (death.dimension != observer.dimension || entry.getKey().worldObj != observer.worldObj
                        || death.distanceSq(observer.posX, observer.posY, observer.posZ) > 32 * 32
                        || !SpellRelations.isAllied(observer, entry.getKey())) continue;
                    UralteZauberNetwork.sendSpellAreaEffectTo(
                        observer,
                        death.ready(observer.worldObj.getTotalWorldTime(), wait) ? SpellEffectIds.RESURRECTION_READY
                            : SpellEffectIds.RESURRECTION_WAIT,
                        death.x,
                        death.y,
                        death.z,
                        .5);
                }
            }
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
        DEAD.keySet()
            .removeIf(
                p -> p.getUniqueID()
                    .equals(event.player.getUniqueID()));
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        DEAD.remove(event.player);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (!event.world.isRemote) DEAD.keySet()
            .removeIf(p -> p.worldObj == event.world);
    }

    private Resurrection() {}
}
