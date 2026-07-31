package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.transportation.TransportationDestination;
import org.fentanylsolutions.uraltezauber.api.transportation.TransportationTargeting;
import org.fentanylsolutions.uraltezauber.common.block.BlockTransportationStone;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class TransportationBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.transportation";
    private static final int NAUSEA_DURATION = 150;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.getCaster() instanceof EntityPlayerMP;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return source != SpellCastSource.NPC && supportsOrigin(origin);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayerMP player)) {
            return false;
        }
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        if (data.getTransportationCountdown() > 0) {
            return false;
        }

        List<TransportationDestination> destinations = data.getTransportationDestinations();
        if (destinations.isEmpty()) {
            player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.transportation.undefined"));
            return false;
        }
        boolean compassActive = ArtefactAccess.isActive(player, ModItems.CHARM_TRANSPORTATION);
        TransportationDestination destination;
        if (compassActive) {
            boolean hasCurrentDimension = destinations.stream()
                .anyMatch(candidate -> candidate.getDimension() == player.dimension);
            if (!hasCurrentDimension) {
                player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.transportation.wrongdimension"));
                return false;
            }
            Vec3 eye = player.getPosition(1)
                .addVector(0, player.getEyeHeight(), 0);
            Vec3 look = player.getLook(1);
            destination = TransportationTargeting.findAimedAt(
                destinations,
                player.dimension,
                eye.xCoord,
                eye.yCoord,
                eye.zCoord,
                look.xCoord,
                look.yCoord,
                look.zCoord);
            if (destination == null) {
                return false;
            }
        } else {
            destination = destinations.get(destinations.size() - 1);
            if (destination.getDimension() != player.dimension) {
                player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.transportation.wrongdimension"));
                return false;
            }
        }
        if (!BlockTransportationStone
            .testForCircle(context.getWorld(), destination.getX(), destination.getY(), destination.getZ())) {
            player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.transportation.missing"));
            return false;
        }

        if (compassActive) {
            data.markTransportationDestinationUsed(destination);
        }
        int countdown = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.TELEPORT_COUNTDOWN);
        data.startTransportationCountdown(countdown);
        player.addPotionEffect(new PotionEffect(Potion.confusion.id, NAUSEA_DURATION, 0));
        context.getWorld()
            .playSoundAtEntity(player, CAST_SOUND, 1, 1);
        return true;
    }
}
