package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * How strongly each element runs through the place a mage stands: the pressure that fills their reserve, as far as
 * their influx takes it in.
 */
public final class MagicEnvironment {

    private static String[] parsedFrom;
    private static List<BiomeWeight> biomeWeights = Collections.emptyList();

    /** Fills {@code pressure} with the mana a second each element presses into this player, where they stand now. */
    static void weigh(EntityPlayer player, double[] pressure, MagicStats stats) {
        double[] weights = weights(
            player.worldObj,
            MathHelper.floor_double(player.posX),
            MathHelper.floor_double(player.posY),
            MathHelper.floor_double(player.posZ));
        for (MagicElement element : MagicElement.values())
            pressure[element.ordinal()] = MagicConfig.pressurePerWeight * weights[element.ordinal()]
                * stats.effectiveAffinity(element);
    }

    /** The weight of each element at a spot: Lys everywhere, plus its biome's types and the sky above it. */
    public static double[] weights(World world, int x, int y, int z) {
        double[] weights = new double[MagicElement.values().length];
        weights[MagicElement.LYS.ordinal()] = 1;
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        if (biome != null) {
            List<BiomeDictionary.Type> types = Arrays.asList(BiomeDictionary.getTypesForBiome(biome));
            for (BiomeWeight weight : biomeWeights())
                if (types.contains(weight.type)) weights[weight.element.ordinal()] += weight.weight;
        }
        if (!world.provider.hasNoSky) {
            if (world.isThundering() && world.canBlockSeeTheSky(x, y + 1, z))
                weights[MagicElement.ELDORN.ordinal()] += MagicConfig.thunderEldorn;
            if (world.isDaytime()) weights[MagicElement.LYS.ordinal()] += MagicConfig.dayLys;
            else weights[MagicElement.NEBEL.ordinal()] += MagicConfig.nightNebel;
        }
        return weights;
    }

    private static List<BiomeWeight> biomeWeights() {
        String[] entries = MagicConfig.biomeElements;
        if (entries != parsedFrom) {
            biomeWeights = parse(entries);
            parsedFrom = entries;
        }
        return biomeWeights;
    }

    static List<BiomeWeight> parse(String[] entries) {
        List<BiomeWeight> result = new ArrayList<>();
        for (String entry : entries) {
            try {
                String[] typeAndRest = entry.split("=", 2), elementAndWeight = typeAndRest[1].split(":", 2);
                result.add(
                    new BiomeWeight(
                        BiomeDictionary.Type.valueOf(
                            typeAndRest[0].trim()
                                .toUpperCase(Locale.ROOT)),
                        element(elementAndWeight[0]),
                        Double.parseDouble(elementAndWeight[1].trim())));
            } catch (RuntimeException e) {
                UralteZauber.LOG.warn("Ignoring malformed magic biome element entry \"{}\"", entry);
            }
        }
        return Collections.unmodifiableList(result);
    }

    /** An element by its name. */
    private static MagicElement element(String name) {
        MagicElement element = MagicElement.fromName(name);
        if (element == null) throw new IllegalArgumentException("Unknown element: " + name);
        return element;
    }

    private static final class BiomeWeight {

        private final BiomeDictionary.Type type;
        private final MagicElement element;
        private final double weight;

        private BiomeWeight(BiomeDictionary.Type type, MagicElement element, double weight) {
            this.type = type;
            this.element = element;
            this.weight = weight;
        }
    }

    private MagicEnvironment() {}
}
