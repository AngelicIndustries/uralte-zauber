package industries.angelic.uraltezauber.common.player;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.effect.SoulbindingEffectHandler;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.transportation.TransportationTravel;

public final class PlayerSpellEventHandler {

    public static final PlayerSpellEventHandler INSTANCE = new PlayerSpellEventHandler();

    @SubscribeEvent
    public void onEntityConstructing(EntityEvent.EntityConstructing event) {
        if (event.entity instanceof EntityPlayer player) {
            PlayerSpellData.register(player);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        PlayerSpellData original = PlayerSpellData.get(event.original);
        PlayerSpellData clone = PlayerSpellData.getOrCreate(event.entityPlayer);
        if (original != null) {
            clone.copyDurableFrom(original);
            if (!event.wasDeath) {
                clone.copyDimensionPersistentFrom(original);
            }
        }
        if (!event.wasDeath) {
            SoulbindingEffectHandler.copyDimensionTargetState(event.original, event.entityPlayer);
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.player);
    }

    @SubscribeEvent
    public void onPlayerRespawn(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent event) {
        stopContinuousCast(event.player);
        sync(event.player);
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event) {
        stopContinuousCast(event.player);
        sync(event.player);
    }

    @SubscribeEvent
    public void onPlayerLogout(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof net.minecraft.entity.player.EntityPlayerMP player) {
            SpellCasting.stopContinuousHeldItem(player);
        }
        PlayerSpellData data = PlayerSpellData.get(event.player);
        if (data != null) {
            data.clearTransientState();
        }
    }

    // Inventory-screen drops do not always carry a vanilla thrower name. Forge knows who tossed them.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onItemToss(ItemTossEvent event) {
        if (event.player.worldObj.isRemote) return;
        PlayerSpellData data = PlayerSpellData.get(event.player);
        if (data != null) data.offerToCrow(event.entityItem);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SpellCasting.validateHeldItemCast(event.player);
            PlayerSpellData data = PlayerSpellData.get(event.player);
            if (data != null) {
                if (event.player instanceof net.minecraft.entity.player.EntityPlayerMP serverPlayer) {
                    TransportationTravel.tick(serverPlayer, data);
                    data.tickCrow();
                }
                data.tick();
            }
        }
    }

    private static void sync(EntityPlayer player) {
        if (player.worldObj != null && !player.worldObj.isRemote) {
            UralteZauberNetwork.syncPlayerData(player);
            UralteZauberNetwork.syncSpellGlyphData(player);
            if (player instanceof net.minecraft.entity.player.EntityPlayerMP serverPlayer
                && FrozenEntityState.isFrozen(serverPlayer)) {
                UralteZauberNetwork.syncFrozenEntityTo(serverPlayer, serverPlayer);
            }
        }
    }

    private static void stopContinuousCast(EntityPlayer player) {
        if (player instanceof net.minecraft.entity.player.EntityPlayerMP serverPlayer) {
            SpellCasting.stopContinuousHeldItem(serverPlayer);
        }
    }

    private PlayerSpellEventHandler() {}
}
