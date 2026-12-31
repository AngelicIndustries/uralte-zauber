package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.storage.WorldInfo;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Toggles Overworld rain for the official randomized five-to-fifteen-minute interval. */
public final class InvokeWeatherBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    static final int MIN_WEATHER_TICKS = 300 * 20;
    static final int VARIABLE_WEATHER_SECONDS = 600;

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.invoke_weather";
    private static final String RAIN_MESSAGE = "spell.uraltezauber.invoke_weather.rain";
    private static final String SUN_MESSAGE = "spell.uraltezauber.invoke_weather.sun";
    private static final String STORM_MESSAGE = "spell.uraltezauber.invoke_weather.storm";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player) || context.getWorld().provider.dimensionId != 0) {
            return false;
        }
        double thunderstormChance = context.getProfile()
            .base(BuiltInSpellProperties.THUNDERSTORM_CHANCE);
        if (!Double.isFinite(thunderstormChance) || thunderstormChance < 0 || thunderstormChance > 1) {
            return false;
        }

        // A Bottled Thundercloud makes any rain it calls a thunderstorm
        if (ArtefactAccess.isActive(player, ModItems.CHARM_STORM)) thunderstormChance = 1;
        boolean startedRaining = toggleWeather(
            context.getWorld()
                .getWorldInfo(),
            context.getWorld().rand,
            thunderstormChance);
        if (player instanceof EntityPlayerMP serverPlayer) {
            UralteZauberNetwork.sendStatusMessage(
                serverPlayer,
                !startedRaining ? SUN_MESSAGE
                    : context.getWorld()
                        .getWorldInfo()
                        .isThundering() ? STORM_MESSAGE : RAIN_MESSAGE);
        }
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.INVOKE_WEATHER, player);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.5F, 1);
        return true;
    }

    static boolean toggleWeather(WorldInfo worldInfo, Random random, double thunderstormChance) {
        int duration = randomWeatherDuration(random);
        boolean startedRaining = !worldInfo.isRaining();
        worldInfo.setRainTime(duration);
        worldInfo.setThunderTime(duration);
        worldInfo.setRaining(startedRaining);
        worldInfo.setThundering(startedRaining && random.nextDouble() < thunderstormChance);
        return startedRaining;
    }

    static int randomWeatherDuration(Random random) {
        return MIN_WEATHER_TICKS + random.nextInt(VARIABLE_WEATHER_SECONDS) * 20;
    }

    /** Only the Overworld has weather to call, known before anything is drawn. */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        return caster.worldObj.provider.dimensionId == 0 ? Price.DIAL
            : Price.refused("message.uraltezauber.cast.overworld_only");
    }
}
