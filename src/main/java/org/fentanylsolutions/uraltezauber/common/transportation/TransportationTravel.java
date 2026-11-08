package org.fentanylsolutions.uraltezauber.common.transportation;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.transportation.TransportationDestination;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;

public final class TransportationTravel {

    private static final int BLINDNESS_DURATION = 50;

    public static void tick(EntityPlayerMP player, PlayerSpellData data) {
        if (!data.tickTransportationCountdown() || !player.isEntityAlive()) {
            return;
        }
        TransportationDestination destination = mostRecentInDimension(
            data.getTransportationDestinations(),
            player.dimension);
        if (destination == null) {
            return;
        }

        Entity mount = TetheredTeleport.mount(player);
        Vec3 target = Vec3.createVectorHelper(destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5);
        Vec3 spot = mount == null ? target : TetheredTeleport.find(player, mount, target);
        if (spot == null) {
            mount = null;
            spot = target;
        }
        boolean dismounts = player.ridingEntity != null && mount == null;
        TetheredTeleport.move(player, mount, spot.xCoord, spot.yCoord, spot.zCoord);
        player.addPotionEffect(new PotionEffect(Potion.blindness.id, BLINDNESS_DURATION, 0));
        UralteZauberNetwork.sendTransportationEffect(destination, dismounts ? player.getEntityId() : -1);
    }

    static TransportationDestination mostRecentInDimension(List<TransportationDestination> destinations,
        int dimension) {
        if (destinations == null || destinations.isEmpty()) {
            return null;
        }
        TransportationDestination destination = destinations.get(destinations.size() - 1);
        return destination.getDimension() == dimension ? destination : null;
    }

    private TransportationTravel() {}
}
