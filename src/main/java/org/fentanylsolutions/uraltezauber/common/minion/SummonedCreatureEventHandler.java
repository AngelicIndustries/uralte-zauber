package org.fentanylsolutions.uraltezauber.common.minion;

import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Dismisses every loaded creature belonging to a player when that player dies. */
public final class SummonedCreatureEventHandler {

    public static final SummonedCreatureEventHandler INSTANCE = new SummonedCreatureEventHandler();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer player) || player.worldObj == null
            || player.worldObj.isRemote) {
            return;
        }

        UUID ownerId = player.getUniqueID();
        // The spirit wolf is the sole unique permanent summon. Clearing its bounded reference also makes a wolf in an
        // unloaded chunk dismiss itself the next time it is loaded.
        PlayerSpellData.getOrCreate(player)
            .setActiveSpiritWolfId(null);

        dismissInWorld(player.worldObj, ownerId);
        for (WorldServer world : DimensionManager.getWorlds()) {
            if (world != null && world != player.worldObj) {
                dismissInWorld(world, ownerId);
            }
        }
    }

    private static void dismissInWorld(World world, UUID ownerId) {
        // Dismissal marks ordinary minions dead immediately, so iterate a snapshot rather than the live entity list.
        dismissOwnedSummons(new ArrayList<>(world.loadedEntityList), ownerId);
    }

    static int dismissOwnedSummons(Iterable<?> loadedEntities, UUID ownerId) {
        Objects.requireNonNull(loadedEntities, "loadedEntities");
        Objects.requireNonNull(ownerId, "ownerId");
        int dismissed = 0;
        for (Object loaded : loadedEntities) {
            if (!(loaded instanceof ISummonedCreature creature) || !ownerId.equals(creature.getSpellOwnerId())
                || loaded instanceof Entity entity && entity.isDead) {
                continue;
            }
            creature.dismiss();
            dismissed++;
        }
        return dismissed;
    }

    private SummonedCreatureEventHandler() {}
}
