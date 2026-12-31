package industries.angelic.uraltezauber.common.transportation;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.transportation.TransportationDestination;
import industries.angelic.uraltezauber.common.block.BlockTransportationStone;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;

public final class TransportationTravel {

    private static final int BLINDNESS_DURATION = 50;

    public static void tick(EntityPlayerMP player, PlayerSpellData data) {
        TransportationDestination destination = data.pendingTransportation();
        if (!data.tickTransportationCountdown() || !player.isEntityAlive()
            || destination == null
            || destination.getDimension() != player.dimension) return;
        if (!intact(player, destination)) {
            UralteZauberNetwork.sendStatusMessage(player, "spell.uraltezauber.transportation.missing");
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

    public static boolean intact(EntityPlayer player, TransportationDestination destination) {
        return BlockTransportationStone
            .testForCircle(player.worldObj, destination.getX(), destination.getY(), destination.getZ());
    }

    public static TransportationDestination mostRecentInDimension(List<TransportationDestination> destinations,
        int dimension) {
        if (destinations == null || destinations.isEmpty()) {
            return null;
        }
        TransportationDestination destination = destinations.get(destinations.size() - 1);
        return destination.getDimension() == dimension ? destination : null;
    }

    private TransportationTravel() {}
}
