package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Vec3;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.transportation.TransportationDestination;
import industries.angelic.uraltezauber.api.transportation.TransportationTargeting;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.CastPayment;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.transportation.TransportationTravel;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

public final class TransportationBehavior implements SpellBehavior, PricedSpell {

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
        Way way = way(player);
        if (way.refusal() != null) {
            UralteZauberNetwork.sendStatusMessage(player, way.refusal());
            return false;
        }
        // The way to the circle costs by its length, on top of the dial
        if (!CastPayment.atLeast(CastPayment.paid() + wayCost(player, way.destination()), "transportation")) {
            return false;
        }
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        if (way.compass()) {
            data.markTransportationDestinationUsed(way.destination());
        }
        int countdown = context.getProfile()
            .base(BuiltInSpellProperties.TELEPORT_COUNTDOWN);
        data.startTransportationCountdown(countdown);
        player.addPotionEffect(new PotionEffect(Potion.confusion.id, NAUSEA_DURATION, 0));
        context.getWorld()
            .playSoundAtEntity(player, CAST_SOUND, 1, 1);
        return true;
    }

    /** Both sides know the remembered circles. Only the server checks the blocks at the destination. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        Way way = way(caster);
        if (way.refusal() != null) return Price.refused(way.refusal());
        return Price.of(profile.cost(notch) + wayCost(caster, way.destination()));
    }

    private static double wayCost(EntityPlayer player, TransportationDestination destination) {
        double dx = destination.getX() + .5 - player.posX, dy = destination.getY() - player.boundingBox.minY,
            dz = destination.getZ() + .5 - player.posZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz) * MagicConfig.transportationManaPerBlock
            * MagicKnobsConfig.spellCost;
    }

    /**
     * Where a cast now would carry its caster: the circle the Ancient Compass is aimed at, or else the last one
     * remembered; or why nowhere, as a message key.
     */
    @Desugar
    private record Way(TransportationDestination destination, boolean compass, String refusal) {}

    private static Way way(EntityPlayer player) {
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        if (data.getTransportationCountdown() > 0) {
            return new Way(null, false, "spell.uraltezauber.transportation.underway");
        }
        List<TransportationDestination> destinations = data.getTransportationDestinations();
        if (destinations.isEmpty()) {
            return new Way(null, false, "spell.uraltezauber.transportation.undefined");
        }
        boolean compassActive = ArtefactAccess.isActive(player, ModItems.CHARM_TRANSPORTATION);
        TransportationDestination destination;
        if (compassActive) {
            boolean hasCurrentDimension = destinations.stream()
                .anyMatch(candidate -> candidate.getDimension() == player.dimension);
            if (!hasCurrentDimension) {
                return new Way(null, true, "spell.uraltezauber.transportation.wrongdimension");
            }
            Vec3 eye = player.getPosition(1);
            // EntityPlayerSP.getPosition already includes the eye offset.
            if (!player.worldObj.isRemote) eye = eye.addVector(0, player.getEyeHeight(), 0);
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
                return new Way(null, true, "spell.uraltezauber.transportation.not_aimed");
            }
        } else {
            destination = TransportationTravel.mostRecentInDimension(destinations, player.dimension);
            if (destination == null) {
                return new Way(null, false, "spell.uraltezauber.transportation.wrongdimension");
            }
        }
        if (!player.worldObj.isRemote && !TransportationTravel.intact(player, destination)) {
            return new Way(null, compassActive, "spell.uraltezauber.transportation.missing");
        }
        return new Way(destination, compassActive, null);
    }
}
