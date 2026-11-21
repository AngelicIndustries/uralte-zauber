package org.fentanylsolutions.uraltezauber.common.spell;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellCastingAction;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellPropertyRegistry;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SpellDataLoaderTest {

    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void loadsVerticalSliceDefinitions() throws Exception {
        SpellSnapshot snapshot = load(temporaryFolder.newFolder("empty"));

        Assert.assertEquals(188, snapshot.size());
        for (SpellDefinition definition : snapshot.values()) {
            if (definition.getType() == SpellType.MINION) {
                Assert.assertEquals(
                    definition.getId() + " summon charge-up",
                    definition.getTier() == SpellTier.MASTER ? 20 : 10,
                    definition.getChargeUpTicks());
            }
        }
        SpellDefinition magicMissile = snapshot.require(id("magic_missile"));
        Assert.assertEquals(SpellTier.NOVICE, magicMissile.getTier());
        Assert.assertEquals(SpellElement.MAGIC, magicMissile.getElement());
        Assert.assertEquals(SpellCastingAction.POINT, magicMissile.getCastingAction());
        Assert.assertEquals(5, magicMissile.getManaCost());
        Assert.assertEquals(
            Double.valueOf(3),
            magicMissile.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(18),
            magicMissile.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertTrue(magicMissile.isAvailableFrom(SpellAvailability.WANDS));

        SpellDefinition smokeBomb = snapshot.require(id("smoke_bomb"));
        Assert.assertEquals(SpellTier.NOVICE, smokeBomb.getTier());
        Assert.assertEquals(SpellElement.FIRE, smokeBomb.getElement());
        Assert.assertEquals(
            Double.valueOf(3),
            smokeBomb.getBaseProperties()
                .require(BuiltInSpellProperties.BLAST_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(120),
            smokeBomb.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));

        SpellDefinition snowball = snapshot.require(id("snowball"));
        Assert.assertEquals(SpellTier.NOVICE, snowball.getTier());
        Assert.assertEquals(SpellElement.ICE, snowball.getElement());
        Assert.assertEquals(1, snowball.getManaCost());
        Assert.assertEquals(1, snowball.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(15),
            snowball.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));

        SpellDefinition thunderbolt = snapshot.require(id("thunderbolt"));
        Assert.assertEquals(SpellTier.NOVICE, thunderbolt.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, thunderbolt.getElement());
        Assert.assertEquals(10, thunderbolt.getManaCost());
        Assert.assertEquals(15, thunderbolt.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(12),
            thunderbolt.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(3),
            thunderbolt.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(0.2),
            thunderbolt.getBaseProperties()
                .require(BuiltInSpellProperties.KNOCKBACK_STRENGTH));

        SpellDefinition mindTrick = snapshot.require(id("mind_trick"));
        Assert.assertEquals(SpellTier.NOVICE, mindTrick.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, mindTrick.getElement());
        Assert.assertEquals(10, mindTrick.getManaCost());
        Assert.assertEquals(40, mindTrick.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(8),
            mindTrick.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(300),
            mindTrick.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));

        SpellDefinition snare = snapshot.require(id("snare"));
        Assert.assertEquals(SpellTier.NOVICE, snare.getTier());
        Assert.assertEquals(SpellElement.EARTH, snare.getElement());
        Assert.assertEquals(10, snare.getManaCost());
        Assert.assertEquals(10, snare.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(6),
            snare.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(100),
            snare.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(2),
            snare.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));

        SpellDefinition dart = snapshot.require(id("dart"));
        Assert.assertEquals(SpellTier.NOVICE, dart.getTier());
        Assert.assertEquals(SpellElement.EARTH, dart.getElement());
        Assert.assertEquals(5, dart.getManaCost());
        Assert.assertEquals(10, dart.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(15),
            dart.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(4),
            dart.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            dart.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            dart.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));

        SpellDefinition iceShard = snapshot.require(id("ice_shard"));
        Assert.assertEquals(SpellTier.APPRENTICE, iceShard.getTier());
        Assert.assertEquals(SpellElement.ICE, iceShard.getElement());
        Assert.assertEquals(10, iceShard.getManaCost());
        Assert.assertEquals(10, iceShard.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(15),
            iceShard.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(6),
            iceShard.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            iceShard.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            iceShard.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));

        SpellDefinition iceStatue = snapshot.require(id("ice_statue"));
        Assert.assertEquals(SpellTier.APPRENTICE, iceStatue.getTier());
        Assert.assertEquals(SpellElement.ICE, iceStatue.getElement());
        Assert.assertEquals(15, iceStatue.getManaCost());
        Assert.assertEquals(40, iceStatue.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            iceStatue.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(400),
            iceStatue.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));

        SpellDefinition frostSigil = snapshot.require(id("frost_sigil"));
        Assert.assertEquals(SpellTier.APPRENTICE, frostSigil.getTier());
        Assert.assertEquals(SpellElement.ICE, frostSigil.getElement());
        Assert.assertEquals(10, frostSigil.getManaCost());
        Assert.assertEquals(20, frostSigil.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            frostSigil.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(1),
            frostSigil.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Double.valueOf(8),
            frostSigil.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            frostSigil.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            frostSigil.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(frostSigil.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(frostSigil.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition leap = snapshot.require(id("leap"));
        Assert.assertEquals(SpellTier.NOVICE, leap.getTier());
        Assert.assertEquals(SpellElement.EARTH, leap.getElement());
        Assert.assertEquals(10, leap.getManaCost());
        Assert.assertEquals(20, leap.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(0.3),
            leap.getBaseProperties()
                .require(BuiltInSpellProperties.HORIZONTAL_SPEED));
        Assert.assertEquals(
            Double.valueOf(0.65),
            leap.getBaseProperties()
                .require(BuiltInSpellProperties.VERTICAL_SPEED));

        SpellDefinition light = snapshot.require(id("light"));
        Assert.assertEquals(SpellTier.NOVICE, light.getTier());
        // Light is Lys's in the new magic, which the old "magic" element maps to
        Assert.assertEquals(SpellElement.MAGIC, light.getElement());
        Assert.assertEquals(5, light.getManaCost());
        Assert.assertEquals(15, light.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(4),
            light.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(600),
            light.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertTrue(light.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition flameRay = snapshot.require(id("flame_ray"));
        Assert.assertEquals(SpellTier.APPRENTICE, flameRay.getTier());
        Assert.assertEquals(0, flameRay.getCooldownTicks());

        SpellDefinition cureEffects = snapshot.require(id("cure_effects"));
        Assert.assertEquals(SpellTier.APPRENTICE, cureEffects.getTier());
        Assert.assertEquals(SpellCastingAction.POINT_UP, cureEffects.getCastingAction());
        Assert.assertEquals(10, cureEffects.getChargeUpTicks());
        Assert.assertEquals(25, cureEffects.getManaCost());

        SpellDefinition transportation = snapshot.require(id("transportation"));
        Assert.assertEquals(SpellTier.ADVANCED, transportation.getTier());
        Assert.assertEquals(SpellElement.SORCERY, transportation.getElement());
        Assert.assertEquals(100, transportation.getManaCost());
        Assert.assertEquals(20, transportation.getChargeUpTicks());
        Assert.assertEquals(100, transportation.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(75),
            transportation.getBaseProperties()
                .require(BuiltInSpellProperties.TELEPORT_COUNTDOWN));

        SpellDefinition fireball = snapshot.require(id("fireball"));
        Assert.assertEquals(SpellTier.APPRENTICE, fireball.getTier());
        Assert.assertEquals(SpellElement.FIRE, fireball.getElement());
        Assert.assertEquals(SpellCastingAction.NONE, fireball.getCastingAction());
        Assert.assertEquals(10, fireball.getManaCost());
        Assert.assertEquals(15, fireball.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(20),
            fireball.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(5),
            fireball.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(5),
            fireball.getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
        Assert.assertTrue(fireball.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition firebomb = snapshot.require(id("firebomb"));
        Assert.assertEquals(SpellTier.APPRENTICE, firebomb.getTier());
        Assert.assertEquals(SpellElement.FIRE, firebomb.getElement());
        Assert.assertEquals(15, firebomb.getManaCost());
        Assert.assertEquals(25, firebomb.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            firebomb.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(5),
            firebomb.getBaseProperties()
                .require(BuiltInSpellProperties.DIRECT_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(3),
            firebomb.getBaseProperties()
                .require(BuiltInSpellProperties.SPLASH_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(3),
            firebomb.getBaseProperties()
                .require(BuiltInSpellProperties.BLAST_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(7),
            firebomb.getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
        Assert.assertTrue(firebomb.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition fireSigil = snapshot.require(id("fire_sigil"));
        Assert.assertEquals(SpellTier.APPRENTICE, fireSigil.getTier());
        Assert.assertEquals(SpellElement.FIRE, fireSigil.getElement());
        Assert.assertEquals(10, fireSigil.getManaCost());
        Assert.assertEquals(20, fireSigil.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            fireSigil.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(1),
            fireSigil.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Double.valueOf(6),
            fireSigil.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(10),
            fireSigil.getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
        Assert.assertTrue(fireSigil.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(fireSigil.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition firebolt = snapshot.require(id("firebolt"));
        Assert.assertEquals(SpellTier.APPRENTICE, firebolt.getTier());
        Assert.assertEquals(SpellElement.FIRE, firebolt.getElement());
        Assert.assertEquals(10, firebolt.getManaCost());
        Assert.assertEquals(10, firebolt.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(15),
            firebolt.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(5),
            firebolt.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(5),
            firebolt.getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
        Assert.assertTrue(firebolt.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(firebolt.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition pocketFurnace = snapshot.require(id("pocket_furnace"));
        Assert.assertEquals(SpellTier.APPRENTICE, pocketFurnace.getTier());
        Assert.assertEquals(SpellElement.FIRE, pocketFurnace.getElement());
        Assert.assertEquals(30, pocketFurnace.getManaCost());
        Assert.assertEquals(40, pocketFurnace.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            pocketFurnace.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(0.75),
            pocketFurnace.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(5),
            pocketFurnace.getBaseProperties()
                .require(BuiltInSpellProperties.ITEMS_SMELTED));
        Assert.assertEquals(
            Integer.valueOf(600),
            pocketFurnace.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertEquals(
            Integer.valueOf(60),
            pocketFurnace.getBaseProperties()
                .require(BuiltInSpellProperties.COOK_TIME));
        Assert.assertTrue(pocketFurnace.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(pocketFurnace.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition frostRay = snapshot.require(id("frost_ray"));
        Assert.assertEquals(SpellTier.APPRENTICE, frostRay.getTier());
        Assert.assertEquals(SpellElement.ICE, frostRay.getElement());
        Assert.assertEquals(5, frostRay.getManaCost());
        Assert.assertEquals(0, frostRay.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            frostRay.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(3),
            frostRay.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            frostRay.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            frostRay.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(frostRay.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(frostRay.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition lightningRay = snapshot.require(id("lightning_ray"));
        Assert.assertEquals(SpellTier.APPRENTICE, lightningRay.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, lightningRay.getElement());
        Assert.assertEquals(5, lightningRay.getManaCost());
        Assert.assertEquals(0, lightningRay.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            lightningRay.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(3),
            lightningRay.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertTrue(lightningRay.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(lightningRay.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition sparkBomb = snapshot.require(id("spark_bomb"));
        Assert.assertEquals(SpellTier.APPRENTICE, sparkBomb.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, sparkBomb.getElement());
        Assert.assertEquals(15, sparkBomb.getManaCost());
        Assert.assertEquals(25, sparkBomb.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            sparkBomb.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(6),
            sparkBomb.getBaseProperties()
                .require(BuiltInSpellProperties.DIRECT_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(5),
            sparkBomb.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(4),
            sparkBomb.getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_MAX_TARGETS));
        Assert.assertEquals(
            Double.valueOf(5),
            sparkBomb.getBaseProperties()
                .require(BuiltInSpellProperties.SPLASH_DAMAGE));
        Assert.assertTrue(sparkBomb.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(sparkBomb.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition homingSpark = snapshot.require(id("homing_spark"));
        Assert.assertEquals(SpellTier.APPRENTICE, homingSpark.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, homingSpark.getElement());
        Assert.assertEquals(10, homingSpark.getManaCost());
        Assert.assertEquals(20, homingSpark.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(25),
            homingSpark.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(6),
            homingSpark.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(5),
            homingSpark.getBaseProperties()
                .require(BuiltInSpellProperties.SEEKING_STRENGTH));
        Assert.assertTrue(homingSpark.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(homingSpark.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition lightningSigil = snapshot.require(id("lightning_sigil"));
        Assert.assertEquals(SpellTier.APPRENTICE, lightningSigil.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, lightningSigil.getElement());
        Assert.assertEquals(10, lightningSigil.getManaCost());
        Assert.assertEquals(20, lightningSigil.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            lightningSigil.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(1),
            lightningSigil.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Double.valueOf(6),
            lightningSigil.getBaseProperties()
                .require(BuiltInSpellProperties.DIRECT_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(1),
            lightningSigil.getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_RANGE));
        Assert.assertEquals(
            Integer.valueOf(3),
            lightningSigil.getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_MAX_TARGETS));
        Assert.assertEquals(
            Double.valueOf(4),
            lightningSigil.getBaseProperties()
                .require(BuiltInSpellProperties.SPLASH_DAMAGE));
        Assert.assertTrue(lightningSigil.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(lightningSigil.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition lightningArrow = snapshot.require(id("lightning_arrow"));
        Assert.assertEquals(SpellTier.APPRENTICE, lightningArrow.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, lightningArrow.getElement());
        Assert.assertEquals(15, lightningArrow.getManaCost());
        Assert.assertEquals(20, lightningArrow.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(25),
            lightningArrow.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(7),
            lightningArrow.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertTrue(lightningArrow.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(lightningArrow.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition lifeDrain = snapshot.require(id("life_drain"));
        Assert.assertEquals(SpellTier.APPRENTICE, lifeDrain.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, lifeDrain.getElement());
        Assert.assertEquals(10, lifeDrain.getManaCost());
        Assert.assertEquals(0, lifeDrain.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            lifeDrain.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(2),
            lifeDrain.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(0.35),
            lifeDrain.getBaseProperties()
                .require(BuiltInSpellProperties.HEAL_FACTOR));
        Assert.assertTrue(lifeDrain.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(lifeDrain.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition summonSkeleton = snapshot.require(id("summon_skeleton"));
        Assert.assertEquals(SpellTier.APPRENTICE, summonSkeleton.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, summonSkeleton.getElement());
        Assert.assertEquals(15, summonSkeleton.getManaCost());
        Assert.assertEquals(10, summonSkeleton.getChargeUpTicks());
        Assert.assertEquals(50, summonSkeleton.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            summonSkeleton.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_LIFETIME));
        Assert.assertEquals(
            Integer.valueOf(1),
            summonSkeleton.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_COUNT));
        Assert.assertEquals(
            Double.valueOf(2),
            summonSkeleton.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertTrue(summonSkeleton.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(summonSkeleton.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition metamorphosis = snapshot.require(id("metamorphosis"));
        Assert.assertEquals(SpellTier.APPRENTICE, metamorphosis.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, metamorphosis.getElement());
        Assert.assertEquals(15, metamorphosis.getManaCost());
        Assert.assertEquals(30, metamorphosis.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            metamorphosis.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertFalse(metamorphosis.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(metamorphosis.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition wither = snapshot.require(id("wither"));
        Assert.assertEquals(SpellTier.APPRENTICE, wither.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, wither.getElement());
        Assert.assertEquals(10, wither.getManaCost());
        Assert.assertEquals(0, wither.getChargeUpTicks());
        Assert.assertEquals(20, wither.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            wither.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(1),
            wither.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            wither.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            wither.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(wither.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(wither.isAvailableFrom(SpellAvailability.DISPENSERS));

        SpellDefinition intimidate = snapshot.require(id("intimidate"));
        Assert.assertEquals(SpellTier.APPRENTICE, intimidate.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, intimidate.getElement());
        Assert.assertEquals(20, intimidate.getManaCost());
        Assert.assertEquals(0, intimidate.getChargeUpTicks());
        Assert.assertEquals(100, intimidate.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(8),
            intimidate.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(600),
            intimidate.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            intimidate.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(intimidate.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(intimidate.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(intimidate.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition banish = snapshot.require(id("banish"));
        Assert.assertEquals(SpellTier.APPRENTICE, banish.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, banish.getElement());
        Assert.assertEquals(15, banish.getManaCost());
        Assert.assertEquals(0, banish.getChargeUpTicks());
        Assert.assertEquals(40, banish.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            banish.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(8),
            banish.getBaseProperties()
                .require(BuiltInSpellProperties.MINIMUM_TELEPORT_DISTANCE));
        Assert.assertEquals(
            Double.valueOf(16),
            banish.getBaseProperties()
                .require(BuiltInSpellProperties.MAXIMUM_TELEPORT_DISTANCE));
        Assert.assertTrue(banish.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(banish.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(banish.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition poison = snapshot.require(id("poison"));
        Assert.assertEquals(SpellTier.APPRENTICE, poison.getTier());
        Assert.assertEquals(SpellElement.EARTH, poison.getElement());
        Assert.assertEquals(10, poison.getManaCost());
        Assert.assertEquals(0, poison.getChargeUpTicks());
        Assert.assertEquals(20, poison.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            poison.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(1),
            poison.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            poison.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            poison.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(poison.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(poison.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(poison.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition growthAura = snapshot.require(id("growth_aura"));
        Assert.assertEquals(SpellTier.APPRENTICE, growthAura.getTier());
        Assert.assertEquals(SpellElement.EARTH, growthAura.getElement());
        Assert.assertEquals(20, growthAura.getManaCost());
        Assert.assertEquals(0, growthAura.getChargeUpTicks());
        Assert.assertEquals(50, growthAura.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(2),
            growthAura.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertFalse(growthAura.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(growthAura.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(growthAura.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition bubble = snapshot.require(id("bubble"));
        Assert.assertEquals(SpellTier.APPRENTICE, bubble.getTier());
        Assert.assertEquals(SpellElement.EARTH, bubble.getElement());
        Assert.assertEquals(15, bubble.getManaCost());
        Assert.assertEquals(0, bubble.getChargeUpTicks());
        Assert.assertEquals(20, bubble.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            bubble.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            bubble.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertTrue(bubble.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(bubble.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(bubble.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition whirlwind = snapshot.require(id("whirlwind"));
        Assert.assertEquals(SpellTier.APPRENTICE, whirlwind.getTier());
        Assert.assertEquals(SpellElement.EARTH, whirlwind.getElement());
        Assert.assertEquals(10, whirlwind.getManaCost());
        Assert.assertEquals(0, whirlwind.getChargeUpTicks());
        Assert.assertEquals(15, whirlwind.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            whirlwind.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(1.5),
            whirlwind.getBaseProperties()
                .require(BuiltInSpellProperties.REPULSION_VELOCITY));
        Assert.assertTrue(whirlwind.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(whirlwind.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(whirlwind.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition poisonBomb = snapshot.require(id("poison_bomb"));
        Assert.assertEquals(SpellTier.APPRENTICE, poisonBomb.getTier());
        Assert.assertEquals(SpellElement.EARTH, poisonBomb.getElement());
        Assert.assertEquals(15, poisonBomb.getManaCost());
        Assert.assertEquals(0, poisonBomb.getChargeUpTicks());
        Assert.assertEquals(25, poisonBomb.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            poisonBomb.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(5),
            poisonBomb.getBaseProperties()
                .require(BuiltInSpellProperties.DIRECT_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(3),
            poisonBomb.getBaseProperties()
                .require(BuiltInSpellProperties.SPLASH_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(3),
            poisonBomb.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(120),
            poisonBomb.getBaseProperties()
                .require(BuiltInSpellProperties.DIRECT_EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            poisonBomb.getBaseProperties()
                .require(BuiltInSpellProperties.DIRECT_EFFECT_STRENGTH));
        Assert.assertEquals(
            Integer.valueOf(100),
            poisonBomb.getBaseProperties()
                .require(BuiltInSpellProperties.SPLASH_EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            poisonBomb.getBaseProperties()
                .require(BuiltInSpellProperties.SPLASH_EFFECT_STRENGTH));
        Assert.assertTrue(poisonBomb.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(poisonBomb.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(poisonBomb.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition summonSpiritWolf = snapshot.require(id("summon_spirit_wolf"));
        Assert.assertEquals(SpellTier.APPRENTICE, summonSpiritWolf.getTier());
        Assert.assertEquals(SpellElement.EARTH, summonSpiritWolf.getElement());
        Assert.assertEquals(25, summonSpiritWolf.getManaCost());
        Assert.assertEquals(10, summonSpiritWolf.getChargeUpTicks());
        Assert.assertEquals(100, summonSpiritWolf.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(2),
            summonSpiritWolf.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertFalse(summonSpiritWolf.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(summonSpiritWolf.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(summonSpiritWolf.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition sixthSense = snapshot.require(id("sixth_sense"));
        Assert.assertEquals(SpellTier.APPRENTICE, sixthSense.getTier());
        Assert.assertEquals(SpellElement.EARTH, sixthSense.getElement());
        Assert.assertEquals(20, sixthSense.getManaCost());
        Assert.assertEquals(0, sixthSense.getChargeUpTicks());
        Assert.assertEquals(100, sixthSense.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(400),
            sixthSense.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Double.valueOf(20),
            sixthSense.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertFalse(sixthSense.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(sixthSense.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(sixthSense.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition darkvision = snapshot.require(id("darkvision"));
        Assert.assertEquals(SpellTier.APPRENTICE, darkvision.getTier());
        Assert.assertEquals(SpellElement.EARTH, darkvision.getElement());
        Assert.assertEquals(20, darkvision.getManaCost());
        Assert.assertEquals(0, darkvision.getChargeUpTicks());
        Assert.assertEquals(40, darkvision.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(900),
            darkvision.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            darkvision.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertFalse(darkvision.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(darkvision.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(darkvision.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition blink = snapshot.require(id("blink"));
        Assert.assertEquals(SpellTier.APPRENTICE, blink.getTier());
        Assert.assertEquals(SpellElement.SORCERY, blink.getElement());
        Assert.assertEquals(15, blink.getManaCost());
        Assert.assertEquals(0, blink.getChargeUpTicks());
        Assert.assertEquals(25, blink.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(25),
            blink.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertTrue(blink.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(blink.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(blink.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition agility = snapshot.require(id("agility"));
        Assert.assertEquals(SpellTier.APPRENTICE, agility.getTier());
        Assert.assertEquals(SpellElement.SORCERY, agility.getElement());
        Assert.assertEquals(20, agility.getManaCost());
        Assert.assertEquals(0, agility.getChargeUpTicks());
        Assert.assertEquals(40, agility.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            agility.getBaseProperties()
                .require(BuiltInSpellProperties.SPEED_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            agility.getBaseProperties()
                .require(BuiltInSpellProperties.SPEED_STRENGTH));
        Assert.assertEquals(
            Integer.valueOf(600),
            agility.getBaseProperties()
                .require(BuiltInSpellProperties.JUMP_BOOST_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            agility.getBaseProperties()
                .require(BuiltInSpellProperties.JUMP_BOOST_STRENGTH));
        Assert.assertTrue(agility.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(agility.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(agility.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition conjureSword = snapshot.require(id("conjure_sword"));
        Assert.assertEquals(SpellTier.APPRENTICE, conjureSword.getTier());
        Assert.assertEquals(SpellElement.SORCERY, conjureSword.getElement());
        Assert.assertEquals(SpellCastingAction.IMBUE, conjureSword.getCastingAction());
        Assert.assertEquals(25, conjureSword.getManaCost());
        Assert.assertEquals(10, conjureSword.getChargeUpTicks());
        Assert.assertEquals(50, conjureSword.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(1200),
            conjureSword.getBaseProperties()
                .require(BuiltInSpellProperties.ITEM_LIFETIME));
        Assert.assertFalse(conjureSword.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(conjureSword.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(conjureSword.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition conjurePickaxe = snapshot.require(id("conjure_pickaxe"));
        Assert.assertEquals(SpellTier.APPRENTICE, conjurePickaxe.getTier());
        Assert.assertEquals(SpellElement.SORCERY, conjurePickaxe.getElement());
        Assert.assertEquals(SpellCastingAction.IMBUE, conjurePickaxe.getCastingAction());
        Assert.assertEquals(25, conjurePickaxe.getManaCost());
        Assert.assertEquals(10, conjurePickaxe.getChargeUpTicks());
        Assert.assertEquals(50, conjurePickaxe.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(1200),
            conjurePickaxe.getBaseProperties()
                .require(BuiltInSpellProperties.ITEM_LIFETIME));
        Assert.assertFalse(conjurePickaxe.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(conjurePickaxe.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(conjurePickaxe.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition conjureBow = snapshot.require(id("conjure_bow"));
        Assert.assertEquals(SpellTier.APPRENTICE, conjureBow.getTier());
        Assert.assertEquals(SpellElement.SORCERY, conjureBow.getElement());
        Assert.assertEquals(SpellCastingAction.IMBUE, conjureBow.getCastingAction());
        Assert.assertEquals(40, conjureBow.getManaCost());
        Assert.assertEquals(10, conjureBow.getChargeUpTicks());
        Assert.assertEquals(50, conjureBow.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(1200),
            conjureBow.getBaseProperties()
                .require(BuiltInSpellProperties.ITEM_LIFETIME));
        Assert.assertFalse(conjureBow.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(conjureBow.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(conjureBow.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition forceArrow = snapshot.require(id("force_arrow"));
        Assert.assertEquals(SpellTier.APPRENTICE, forceArrow.getTier());
        Assert.assertEquals(SpellElement.SORCERY, forceArrow.getElement());
        Assert.assertEquals(SpellCastingAction.POINT, forceArrow.getCastingAction());
        Assert.assertEquals(15, forceArrow.getManaCost());
        Assert.assertEquals(0, forceArrow.getChargeUpTicks());
        Assert.assertEquals(20, forceArrow.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(20),
            forceArrow.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(7),
            forceArrow.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertTrue(forceArrow.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(forceArrow.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(forceArrow.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition clairvoyance = snapshot.require(id("clairvoyance"));
        Assert.assertEquals(SpellTier.APPRENTICE, clairvoyance.getTier());
        Assert.assertEquals(SpellElement.SORCERY, clairvoyance.getElement());
        Assert.assertEquals(SpellCastingAction.POINT_UP, clairvoyance.getCastingAction());
        Assert.assertEquals(20, clairvoyance.getManaCost());
        Assert.assertEquals(10, clairvoyance.getChargeUpTicks());
        Assert.assertEquals(100, clairvoyance.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(256),
            clairvoyance.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(1800),
            clairvoyance.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertTrue(clairvoyance.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(clairvoyance.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(clairvoyance.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition pocketWorkbench = snapshot.require(id("pocket_workbench"));
        Assert.assertEquals(SpellTier.APPRENTICE, pocketWorkbench.getTier());
        Assert.assertEquals(SpellElement.SORCERY, pocketWorkbench.getElement());
        Assert.assertEquals(SpellCastingAction.IMBUE, pocketWorkbench.getCastingAction());
        Assert.assertEquals(30, pocketWorkbench.getManaCost());
        Assert.assertEquals(0, pocketWorkbench.getChargeUpTicks());
        Assert.assertEquals(40, pocketWorkbench.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            pocketWorkbench.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertFalse(pocketWorkbench.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(pocketWorkbench.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(pocketWorkbench.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition imbueWeapon = snapshot.require(id("imbue_weapon"));
        Assert.assertEquals(SpellTier.APPRENTICE, imbueWeapon.getTier());
        Assert.assertEquals(SpellElement.SORCERY, imbueWeapon.getElement());
        Assert.assertEquals(SpellCastingAction.IMBUE, imbueWeapon.getCastingAction());
        Assert.assertEquals(20, imbueWeapon.getManaCost());
        Assert.assertEquals(0, imbueWeapon.getChargeUpTicks());
        Assert.assertEquals(50, imbueWeapon.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(900),
            imbueWeapon.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertFalse(imbueWeapon.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(imbueWeapon.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(imbueWeapon.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition shield = snapshot.require(id("shield"));
        Assert.assertEquals(SpellTier.APPRENTICE, shield.getTier());
        Assert.assertEquals(SpellElement.HEALING, shield.getElement());
        Assert.assertEquals(SpellType.DEFENCE, shield.getType());
        Assert.assertEquals(SpellCastingAction.BLOCK, shield.getCastingAction());
        Assert.assertEquals(5, shield.getManaCost());
        Assert.assertEquals(0, shield.getChargeUpTicks());
        Assert.assertEquals(0, shield.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(0),
            shield.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(shield.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(shield.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(shield.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition replenishHunger = snapshot.require(id("replenish_hunger"));
        Assert.assertEquals(SpellTier.APPRENTICE, replenishHunger.getTier());
        Assert.assertEquals(SpellElement.HEALING, replenishHunger.getElement());
        Assert.assertEquals(SpellType.BUFF, replenishHunger.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, replenishHunger.getCastingAction());
        Assert.assertEquals(10, replenishHunger.getManaCost());
        Assert.assertEquals(0, replenishHunger.getChargeUpTicks());
        Assert.assertEquals(30, replenishHunger.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(6),
            replenishHunger.getBaseProperties()
                .require(BuiltInSpellProperties.HUNGER_POINTS));
        Assert.assertEquals(
            Double.valueOf(0.1),
            replenishHunger.getBaseProperties()
                .require(BuiltInSpellProperties.SATURATION_MODIFIER));
        Assert.assertTrue(replenishHunger.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(replenishHunger.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(replenishHunger.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition healAlly = snapshot.require(id("heal_ally"));
        Assert.assertEquals(SpellTier.APPRENTICE, healAlly.getTier());
        Assert.assertEquals(SpellElement.HEALING, healAlly.getElement());
        Assert.assertEquals(SpellType.DEFENCE, healAlly.getType());
        Assert.assertEquals(SpellCastingAction.POINT, healAlly.getCastingAction());
        Assert.assertEquals(10, healAlly.getManaCost());
        Assert.assertEquals(0, healAlly.getChargeUpTicks());
        Assert.assertEquals(20, healAlly.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            healAlly.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(5),
            healAlly.getBaseProperties()
                .require(BuiltInSpellProperties.HEALTH));
        Assert.assertTrue(healAlly.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(healAlly.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(healAlly.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition invigoratingPresence = snapshot.require(id("invigorating_presence"));
        Assert.assertEquals(SpellTier.APPRENTICE, invigoratingPresence.getTier());
        Assert.assertEquals(SpellElement.HEALING, invigoratingPresence.getElement());
        Assert.assertEquals(SpellType.BUFF, invigoratingPresence.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, invigoratingPresence.getCastingAction());
        Assert.assertEquals(30, invigoratingPresence.getManaCost());
        Assert.assertEquals(0, invigoratingPresence.getChargeUpTicks());
        Assert.assertEquals(60, invigoratingPresence.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(5),
            invigoratingPresence.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(900),
            invigoratingPresence.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            invigoratingPresence.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(invigoratingPresence.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(invigoratingPresence.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(invigoratingPresence.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition oakflesh = snapshot.require(id("oakflesh"));
        Assert.assertEquals(SpellTier.APPRENTICE, oakflesh.getTier());
        Assert.assertEquals(SpellElement.HEALING, oakflesh.getElement());
        Assert.assertEquals(SpellType.DEFENCE, oakflesh.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, oakflesh.getCastingAction());
        Assert.assertEquals(20, oakflesh.getManaCost());
        Assert.assertEquals(0, oakflesh.getChargeUpTicks());
        Assert.assertEquals(50, oakflesh.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            oakflesh.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            oakflesh.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(oakflesh.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(oakflesh.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(oakflesh.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition summonBlaze = snapshot.require(id("summon_blaze"));
        Assert.assertEquals(SpellTier.ADVANCED, summonBlaze.getTier());
        Assert.assertEquals(SpellElement.FIRE, summonBlaze.getElement());
        Assert.assertEquals(SpellType.MINION, summonBlaze.getType());
        Assert.assertEquals(SpellCastingAction.SUMMON, summonBlaze.getCastingAction());
        Assert.assertEquals(40, summonBlaze.getManaCost());
        Assert.assertEquals(10, summonBlaze.getChargeUpTicks());
        Assert.assertEquals(200, summonBlaze.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            summonBlaze.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_LIFETIME));
        Assert.assertEquals(
            Integer.valueOf(1),
            summonBlaze.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_COUNT));
        Assert.assertEquals(
            Double.valueOf(2),
            summonBlaze.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertTrue(summonBlaze.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(summonBlaze.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(summonBlaze.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition ringOfFire = snapshot.require(id("ring_of_fire"));
        Assert.assertEquals(SpellTier.ADVANCED, ringOfFire.getTier());
        Assert.assertEquals(SpellElement.FIRE, ringOfFire.getElement());
        Assert.assertEquals(SpellType.CONSTRUCT, ringOfFire.getType());
        Assert.assertEquals(SpellCastingAction.POINT_DOWN, ringOfFire.getCastingAction());
        Assert.assertEquals(30, ringOfFire.getManaCost());
        Assert.assertEquals(10, ringOfFire.getChargeUpTicks());
        Assert.assertEquals(100, ringOfFire.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            ringOfFire.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertEquals(
            Double.valueOf(2.5),
            ringOfFire.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Double.valueOf(1),
            ringOfFire.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(10),
            ringOfFire.getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
        Assert.assertTrue(ringOfFire.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(ringOfFire.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(ringOfFire.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition detonate = snapshot.require(id("detonate"));
        Assert.assertEquals(SpellTier.ADVANCED, detonate.getTier());
        Assert.assertEquals(SpellElement.FIRE, detonate.getElement());
        Assert.assertEquals(SpellType.ATTACK, detonate.getType());
        Assert.assertEquals(SpellCastingAction.POINT, detonate.getCastingAction());
        Assert.assertEquals(45, detonate.getManaCost());
        Assert.assertEquals(0, detonate.getChargeUpTicks());
        Assert.assertEquals(50, detonate.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(16),
            detonate.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(12),
            detonate.getBaseProperties()
                .require(BuiltInSpellProperties.MAX_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(3),
            detonate.getBaseProperties()
                .require(BuiltInSpellProperties.BLAST_RADIUS));
        Assert.assertTrue(detonate.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(detonate.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(detonate.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition fireResistance = snapshot.require(id("fire_resistance"));
        Assert.assertEquals(SpellTier.ADVANCED, fireResistance.getTier());
        Assert.assertEquals(SpellElement.FIRE, fireResistance.getElement());
        Assert.assertEquals(SpellType.DEFENCE, fireResistance.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, fireResistance.getCastingAction());
        Assert.assertEquals(20, fireResistance.getManaCost());
        Assert.assertEquals(15, fireResistance.getChargeUpTicks());
        Assert.assertEquals(80, fireResistance.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            fireResistance.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            fireResistance.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(fireResistance.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(fireResistance.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(fireResistance.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition fireskin = snapshot.require(id("fireskin"));
        Assert.assertEquals(SpellTier.ADVANCED, fireskin.getTier());
        Assert.assertEquals(SpellElement.FIRE, fireskin.getElement());
        Assert.assertEquals(SpellType.DEFENCE, fireskin.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, fireskin.getCastingAction());
        Assert.assertEquals(40, fireskin.getManaCost());
        Assert.assertEquals(0, fireskin.getChargeUpTicks());
        Assert.assertEquals(250, fireskin.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            fireskin.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            fireskin.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertEquals(
            Integer.valueOf(5),
            fireskin.getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
        Assert.assertTrue(fireskin.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(fireskin.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(fireskin.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition flamingAxe = snapshot.require(id("flaming_axe"));
        Assert.assertEquals(SpellTier.ADVANCED, flamingAxe.getTier());
        Assert.assertEquals(SpellElement.FIRE, flamingAxe.getElement());
        Assert.assertEquals(SpellType.UTILITY, flamingAxe.getType());
        Assert.assertEquals(SpellCastingAction.IMBUE, flamingAxe.getCastingAction());
        Assert.assertEquals(45, flamingAxe.getManaCost());
        Assert.assertEquals(10, flamingAxe.getChargeUpTicks());
        Assert.assertEquals(50, flamingAxe.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(1200),
            flamingAxe.getBaseProperties()
                .require(BuiltInSpellProperties.ITEM_LIFETIME));
        Assert.assertEquals(
            Double.valueOf(8),
            flamingAxe.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(8),
            flamingAxe.getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
        Assert.assertFalse(flamingAxe.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(flamingAxe.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(flamingAxe.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition greaterFireball = snapshot.require(id("greater_fireball"));
        Assert.assertEquals(SpellTier.ADVANCED, greaterFireball.getTier());
        Assert.assertEquals(SpellElement.FIRE, greaterFireball.getElement());
        Assert.assertEquals(SpellType.PROJECTILE, greaterFireball.getType());
        Assert.assertEquals(SpellCastingAction.NONE, greaterFireball.getCastingAction());
        Assert.assertEquals(20, greaterFireball.getManaCost());
        Assert.assertEquals(5, greaterFireball.getChargeUpTicks());
        Assert.assertEquals(30, greaterFireball.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(20),
            greaterFireball.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(6),
            greaterFireball.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(5),
            greaterFireball.getBaseProperties()
                .require(BuiltInSpellProperties.BURN_DURATION));
        Assert.assertEquals(
            Double.valueOf(1),
            greaterFireball.getBaseProperties()
                .require(BuiltInSpellProperties.EXPLOSION_POWER));
        Assert.assertTrue(greaterFireball.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(greaterFireball.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(greaterFireball.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition flamingWeapon = snapshot.require(id("flaming_weapon"));
        Assert.assertEquals(SpellTier.ADVANCED, flamingWeapon.getTier());
        Assert.assertEquals(SpellElement.FIRE, flamingWeapon.getElement());
        Assert.assertEquals(SpellType.UTILITY, flamingWeapon.getType());
        Assert.assertEquals(SpellCastingAction.IMBUE, flamingWeapon.getCastingAction());
        Assert.assertEquals(35, flamingWeapon.getManaCost());
        Assert.assertEquals(0, flamingWeapon.getChargeUpTicks());
        Assert.assertEquals(70, flamingWeapon.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(900),
            flamingWeapon.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertFalse(flamingWeapon.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(flamingWeapon.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(flamingWeapon.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition blizzard = snapshot.require(id("blizzard"));
        Assert.assertEquals(SpellTier.ADVANCED, blizzard.getTier());
        Assert.assertEquals(SpellElement.ICE, blizzard.getElement());
        Assert.assertEquals(SpellType.CONSTRUCT, blizzard.getType());
        Assert.assertEquals(SpellCastingAction.POINT, blizzard.getCastingAction());
        Assert.assertEquals(40, blizzard.getManaCost());
        Assert.assertEquals(10, blizzard.getChargeUpTicks());
        Assert.assertEquals(100, blizzard.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            blizzard.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertEquals(
            Double.valueOf(20),
            blizzard.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(3),
            blizzard.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertTrue(blizzard.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(blizzard.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(blizzard.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition summonIceWraith = snapshot.require(id("summon_ice_wraith"));
        Assert.assertEquals(SpellTier.ADVANCED, summonIceWraith.getTier());
        Assert.assertEquals(SpellElement.ICE, summonIceWraith.getElement());
        Assert.assertEquals(SpellType.MINION, summonIceWraith.getType());
        Assert.assertEquals(SpellCastingAction.SUMMON, summonIceWraith.getCastingAction());
        Assert.assertEquals(40, summonIceWraith.getManaCost());
        Assert.assertEquals(10, summonIceWraith.getChargeUpTicks());
        Assert.assertEquals(200, summonIceWraith.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            summonIceWraith.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_LIFETIME));
        Assert.assertEquals(
            Integer.valueOf(1),
            summonIceWraith.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_COUNT));
        Assert.assertEquals(
            Double.valueOf(2),
            summonIceWraith.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertTrue(summonIceWraith.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(summonIceWraith.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(summonIceWraith.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition iceShroud = snapshot.require(id("ice_shroud"));
        Assert.assertEquals(SpellTier.ADVANCED, iceShroud.getTier());
        Assert.assertEquals(SpellElement.ICE, iceShroud.getElement());
        Assert.assertEquals(SpellType.DEFENCE, iceShroud.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, iceShroud.getCastingAction());
        Assert.assertEquals(40, iceShroud.getManaCost());
        Assert.assertEquals(0, iceShroud.getChargeUpTicks());
        Assert.assertEquals(250, iceShroud.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            iceShroud.getBaseProperties()
                .require(BuiltInSpellProperties.ICE_SHROUD_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            iceShroud.getBaseProperties()
                .require(BuiltInSpellProperties.ICE_SHROUD_STRENGTH));
        Assert.assertEquals(
            Integer.valueOf(100),
            iceShroud.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            iceShroud.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(iceShroud.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(iceShroud.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(iceShroud.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition iceCharge = snapshot.require(id("ice_charge"));
        Assert.assertEquals(SpellTier.ADVANCED, iceCharge.getTier());
        Assert.assertEquals(SpellElement.ICE, iceCharge.getElement());
        Assert.assertEquals(SpellType.PROJECTILE, iceCharge.getType());
        Assert.assertEquals(SpellCastingAction.NONE, iceCharge.getCastingAction());
        Assert.assertEquals(20, iceCharge.getManaCost());
        Assert.assertEquals(0, iceCharge.getChargeUpTicks());
        Assert.assertEquals(30, iceCharge.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(15),
            iceCharge.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(4),
            iceCharge.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(3),
            iceCharge.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(10),
            iceCharge.getBaseProperties()
                .require(BuiltInSpellProperties.ICE_SHARDS));
        Assert.assertTrue(iceCharge.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(iceCharge.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(iceCharge.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition frostAxe = snapshot.require(id("frost_axe"));
        Assert.assertEquals(SpellTier.ADVANCED, frostAxe.getTier());
        Assert.assertEquals(SpellElement.ICE, frostAxe.getElement());
        Assert.assertEquals(SpellType.UTILITY, frostAxe.getType());
        Assert.assertEquals(SpellCastingAction.IMBUE, frostAxe.getCastingAction());
        Assert.assertEquals(45, frostAxe.getManaCost());
        Assert.assertEquals(10, frostAxe.getChargeUpTicks());
        Assert.assertEquals(50, frostAxe.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(1200),
            frostAxe.getBaseProperties()
                .require(BuiltInSpellProperties.ITEM_LIFETIME));
        Assert.assertEquals(
            Double.valueOf(8),
            frostAxe.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(160),
            frostAxe.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            frostAxe.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertFalse(frostAxe.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(frostAxe.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(frostAxe.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition iceLance = snapshot.require(id("ice_lance"));
        Assert.assertEquals(SpellTier.ADVANCED, iceLance.getTier());
        Assert.assertEquals(SpellElement.ICE, iceLance.getElement());
        Assert.assertEquals(SpellType.PROJECTILE, iceLance.getType());
        Assert.assertEquals(SpellCastingAction.POINT, iceLance.getCastingAction());
        Assert.assertEquals(20, iceLance.getManaCost());
        Assert.assertEquals(5, iceLance.getChargeUpTicks());
        Assert.assertEquals(20, iceLance.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(15),
            iceLance.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(10),
            iceLance.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(300),
            iceLance.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            iceLance.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertEquals(
            Double.valueOf(1),
            iceLance.getBaseProperties()
                .require(BuiltInSpellProperties.KNOCKBACK_STRENGTH));
        Assert.assertTrue(iceLance.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(iceLance.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(iceLance.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition freezingWeapon = snapshot.require(id("freezing_weapon"));
        Assert.assertEquals(SpellTier.ADVANCED, freezingWeapon.getTier());
        Assert.assertEquals(SpellElement.ICE, freezingWeapon.getElement());
        Assert.assertEquals(SpellType.UTILITY, freezingWeapon.getType());
        Assert.assertEquals(SpellCastingAction.IMBUE, freezingWeapon.getCastingAction());
        Assert.assertEquals(35, freezingWeapon.getManaCost());
        Assert.assertEquals(0, freezingWeapon.getChargeUpTicks());
        Assert.assertEquals(70, freezingWeapon.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(900),
            freezingWeapon.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertFalse(freezingWeapon.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(freezingWeapon.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(freezingWeapon.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition iceSpikes = snapshot.require(id("ice_spikes"));
        Assert.assertEquals(SpellTier.ADVANCED, iceSpikes.getTier());
        Assert.assertEquals(SpellElement.ICE, iceSpikes.getElement());
        Assert.assertEquals(SpellType.ATTACK, iceSpikes.getType());
        Assert.assertEquals(SpellCastingAction.POINT, iceSpikes.getCastingAction());
        Assert.assertEquals(30, iceSpikes.getManaCost());
        Assert.assertEquals(0, iceSpikes.getChargeUpTicks());
        Assert.assertEquals(75, iceSpikes.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(20),
            iceSpikes.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(2.5),
            iceSpikes.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(18),
            iceSpikes.getBaseProperties()
                .require(BuiltInSpellProperties.ICE_SPIKE_COUNT));
        Assert.assertEquals(
            Double.valueOf(5),
            iceSpikes.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(100),
            iceSpikes.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            iceSpikes.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(iceSpikes.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(iceSpikes.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(iceSpikes.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition invokeWeather = snapshot.require(id("invoke_weather"));
        Assert.assertEquals(SpellTier.ADVANCED, invokeWeather.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, invokeWeather.getElement());
        Assert.assertEquals(SpellType.UTILITY, invokeWeather.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, invokeWeather.getCastingAction());
        Assert.assertEquals(30, invokeWeather.getManaCost());
        Assert.assertEquals(15, invokeWeather.getChargeUpTicks());
        Assert.assertEquals(100, invokeWeather.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(0.2),
            invokeWeather.getBaseProperties()
                .require(BuiltInSpellProperties.THUNDERSTORM_CHANCE));
        Assert.assertFalse(invokeWeather.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(invokeWeather.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(invokeWeather.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition chainLightning = snapshot.require(id("chain_lightning"));
        Assert.assertEquals(SpellTier.ADVANCED, chainLightning.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, chainLightning.getElement());
        Assert.assertEquals(SpellType.ATTACK, chainLightning.getType());
        Assert.assertEquals(SpellCastingAction.POINT, chainLightning.getCastingAction());
        Assert.assertEquals(25, chainLightning.getManaCost());
        Assert.assertEquals(5, chainLightning.getChargeUpTicks());
        Assert.assertEquals(50, chainLightning.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            chainLightning.getBaseProperties()
                .require(BuiltInSpellProperties.PRIMARY_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(8),
            chainLightning.getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(6),
            chainLightning.getBaseProperties()
                .require(BuiltInSpellProperties.TERTIARY_DAMAGE));
        Assert.assertEquals(
            Double.valueOf(10),
            chainLightning.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(5),
            chainLightning.getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_RANGE));
        Assert.assertEquals(
            Double.valueOf(5),
            chainLightning.getBaseProperties()
                .require(BuiltInSpellProperties.TERTIARY_RANGE));
        Assert.assertEquals(
            Integer.valueOf(5),
            chainLightning.getBaseProperties()
                .require(BuiltInSpellProperties.SECONDARY_MAX_TARGETS));
        Assert.assertEquals(
            Integer.valueOf(2),
            chainLightning.getBaseProperties()
                .require(BuiltInSpellProperties.TERTIARY_MAX_TARGETS));
        Assert.assertTrue(chainLightning.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(chainLightning.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(chainLightning.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition lightningBolt = snapshot.require(id("lightning_bolt"));
        Assert.assertEquals(SpellTier.ADVANCED, lightningBolt.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, lightningBolt.getElement());
        Assert.assertEquals(SpellType.ATTACK, lightningBolt.getType());
        Assert.assertEquals(SpellCastingAction.POINT, lightningBolt.getCastingAction());
        Assert.assertEquals(40, lightningBolt.getManaCost());
        Assert.assertEquals(10, lightningBolt.getChargeUpTicks());
        Assert.assertEquals(80, lightningBolt.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(40),
            lightningBolt.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(5),
            lightningBolt.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertTrue(lightningBolt.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(lightningBolt.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(lightningBolt.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition summonLightningWraith = snapshot.require(id("summon_lightning_wraith"));
        Assert.assertEquals(SpellTier.ADVANCED, summonLightningWraith.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, summonLightningWraith.getElement());
        Assert.assertEquals(SpellType.MINION, summonLightningWraith.getType());
        Assert.assertEquals(SpellCastingAction.SUMMON, summonLightningWraith.getCastingAction());
        Assert.assertEquals(40, summonLightningWraith.getManaCost());
        Assert.assertEquals(10, summonLightningWraith.getChargeUpTicks());
        Assert.assertEquals(200, summonLightningWraith.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            summonLightningWraith.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_LIFETIME));
        Assert.assertEquals(
            Integer.valueOf(1),
            summonLightningWraith.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_COUNT));
        Assert.assertEquals(
            Double.valueOf(2),
            summonLightningWraith.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertTrue(summonLightningWraith.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(summonLightningWraith.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(summonLightningWraith.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition staticAura = snapshot.require(id("static_aura"));
        Assert.assertEquals(SpellTier.ADVANCED, staticAura.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, staticAura.getElement());
        Assert.assertEquals(SpellType.DEFENCE, staticAura.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, staticAura.getCastingAction());
        Assert.assertEquals(40, staticAura.getManaCost());
        Assert.assertEquals(0, staticAura.getChargeUpTicks());
        Assert.assertEquals(250, staticAura.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            staticAura.getBaseProperties()
                .require(BuiltInSpellProperties.STATIC_AURA_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            staticAura.getBaseProperties()
                .require(BuiltInSpellProperties.STATIC_AURA_STRENGTH));
        Assert.assertEquals(
            Double.valueOf(4),
            staticAura.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertTrue(staticAura.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(staticAura.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(staticAura.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition lightningDisc = snapshot.require(id("lightning_disc"));
        Assert.assertEquals(SpellTier.ADVANCED, lightningDisc.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, lightningDisc.getElement());
        Assert.assertEquals(SpellType.PROJECTILE, lightningDisc.getType());
        Assert.assertEquals(SpellCastingAction.NONE, lightningDisc.getCastingAction());
        Assert.assertEquals(25, lightningDisc.getManaCost());
        Assert.assertEquals(5, lightningDisc.getChargeUpTicks());
        Assert.assertEquals(60, lightningDisc.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(30),
            lightningDisc.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(12),
            lightningDisc.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(5),
            lightningDisc.getBaseProperties()
                .require(BuiltInSpellProperties.SEEKING_STRENGTH));
        Assert.assertTrue(lightningDisc.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(lightningDisc.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(lightningDisc.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition lightningPulse = snapshot.require(id("lightning_pulse"));
        Assert.assertEquals(SpellTier.ADVANCED, lightningPulse.getTier());
        Assert.assertEquals(SpellElement.LIGHTNING, lightningPulse.getElement());
        Assert.assertEquals(SpellType.ATTACK, lightningPulse.getType());
        Assert.assertEquals(SpellCastingAction.POINT_DOWN, lightningPulse.getCastingAction());
        Assert.assertEquals(25, lightningPulse.getManaCost());
        Assert.assertEquals(0, lightningPulse.getChargeUpTicks());
        Assert.assertEquals(75, lightningPulse.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(3),
            lightningPulse.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Double.valueOf(8),
            lightningPulse.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(0.8),
            lightningPulse.getBaseProperties()
                .require(BuiltInSpellProperties.REPULSION_VELOCITY));
        Assert.assertTrue(lightningPulse.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(lightningPulse.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(lightningPulse.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition mindControl = snapshot.require(id("mind_control"));
        Assert.assertEquals(SpellTier.ADVANCED, mindControl.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, mindControl.getElement());
        Assert.assertEquals(SpellType.ATTACK, mindControl.getType());
        Assert.assertEquals(SpellCastingAction.POINT, mindControl.getCastingAction());
        Assert.assertEquals(40, mindControl.getManaCost());
        Assert.assertEquals(10, mindControl.getChargeUpTicks());
        Assert.assertEquals(150, mindControl.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(8),
            mindControl.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(600),
            mindControl.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertFalse(mindControl.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(mindControl.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(mindControl.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition summonWitherSkeleton = snapshot.require(id("summon_wither_skeleton"));
        Assert.assertEquals(SpellTier.ADVANCED, summonWitherSkeleton.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, summonWitherSkeleton.getElement());
        Assert.assertEquals(SpellType.MINION, summonWitherSkeleton.getType());
        Assert.assertEquals(SpellCastingAction.SUMMON, summonWitherSkeleton.getCastingAction());
        Assert.assertEquals(35, summonWitherSkeleton.getManaCost());
        Assert.assertEquals(10, summonWitherSkeleton.getChargeUpTicks());
        Assert.assertEquals(150, summonWitherSkeleton.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            summonWitherSkeleton.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_LIFETIME));
        Assert.assertEquals(
            Integer.valueOf(1),
            summonWitherSkeleton.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_COUNT));
        Assert.assertEquals(
            Double.valueOf(2),
            summonWitherSkeleton.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertTrue(summonWitherSkeleton.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(summonWitherSkeleton.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(summonWitherSkeleton.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition entrapment = snapshot.require(id("entrapment"));
        Assert.assertEquals(SpellTier.ADVANCED, entrapment.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, entrapment.getElement());
        Assert.assertEquals(SpellType.ATTACK, entrapment.getType());
        Assert.assertEquals(SpellCastingAction.POINT, entrapment.getCastingAction());
        Assert.assertEquals(35, entrapment.getManaCost());
        Assert.assertEquals(10, entrapment.getChargeUpTicks());
        Assert.assertEquals(75, entrapment.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            entrapment.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            entrapment.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(30),
            entrapment.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE_INTERVAL));
        Assert.assertTrue(entrapment.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(entrapment.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(entrapment.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition witherSkull = snapshot.require(id("wither_skull"));
        Assert.assertEquals(SpellTier.ADVANCED, witherSkull.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, witherSkull.getElement());
        Assert.assertEquals(SpellType.ATTACK, witherSkull.getType());
        Assert.assertEquals(SpellCastingAction.NONE, witherSkull.getCastingAction());
        Assert.assertEquals(20, witherSkull.getManaCost());
        Assert.assertEquals(5, witherSkull.getChargeUpTicks());
        Assert.assertEquals(30, witherSkull.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(0.1),
            witherSkull.getBaseProperties()
                .require(BuiltInSpellProperties.ACCELERATION));
        Assert.assertTrue(witherSkull.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(witherSkull.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(witherSkull.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition darknessOrb = snapshot.require(id("darkness_orb"));
        Assert.assertEquals(SpellTier.ADVANCED, darknessOrb.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, darknessOrb.getElement());
        Assert.assertEquals(SpellType.PROJECTILE, darknessOrb.getType());
        Assert.assertEquals(SpellCastingAction.NONE, darknessOrb.getCastingAction());
        Assert.assertEquals(20, darknessOrb.getManaCost());
        Assert.assertEquals(0, darknessOrb.getChargeUpTicks());
        Assert.assertEquals(20, darknessOrb.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(30),
            darknessOrb.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(8),
            darknessOrb.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Integer.valueOf(150),
            darknessOrb.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(1),
            darknessOrb.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(darknessOrb.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(darknessOrb.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(darknessOrb.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition shadowWard = snapshot.require(id("shadow_ward"));
        Assert.assertEquals(SpellTier.ADVANCED, shadowWard.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, shadowWard.getElement());
        Assert.assertEquals(SpellType.DEFENCE, shadowWard.getType());
        Assert.assertEquals(SpellCastingAction.BLOCK, shadowWard.getCastingAction());
        Assert.assertEquals(10, shadowWard.getManaCost());
        Assert.assertEquals(0, shadowWard.getChargeUpTicks());
        Assert.assertEquals(0, shadowWard.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(0.5),
            shadowWard.getBaseProperties()
                .require(BuiltInSpellProperties.REFLECTED_FRACTION));
        Assert.assertTrue(shadowWard.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(shadowWard.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(shadowWard.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition decay = snapshot.require(id("decay"));
        Assert.assertEquals(SpellTier.ADVANCED, decay.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, decay.getElement());
        Assert.assertEquals(SpellType.ATTACK, decay.getType());
        Assert.assertEquals(SpellCastingAction.POINT, decay.getCastingAction());
        Assert.assertEquals(50, decay.getManaCost());
        Assert.assertEquals(10, decay.getChargeUpTicks());
        Assert.assertEquals(200, decay.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(12),
            decay.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(400),
            decay.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertEquals(
            Integer.valueOf(400),
            decay.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(5),
            decay.getBaseProperties()
                .require(BuiltInSpellProperties.DECAY_PATCHES_SPAWNED));
        Assert.assertTrue(decay.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(decay.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(decay.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition soulbinding = snapshot.require(id("curse_of_soulbinding"));
        Assert.assertEquals(SpellTier.ADVANCED, soulbinding.getTier());
        Assert.assertEquals(SpellElement.NECROMANCY, soulbinding.getElement());
        Assert.assertEquals(SpellType.ALTERATION, soulbinding.getType());
        Assert.assertEquals(SpellCastingAction.POINT, soulbinding.getCastingAction());
        Assert.assertEquals(35, soulbinding.getManaCost());
        Assert.assertEquals(10, soulbinding.getChargeUpTicks());
        Assert.assertEquals(100, soulbinding.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            soulbinding.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertFalse(soulbinding.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertFalse(soulbinding.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(soulbinding.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition waterBreathing = snapshot.require(id("water_breathing"));
        Assert.assertEquals(SpellTier.ADVANCED, waterBreathing.getTier());
        Assert.assertEquals(SpellElement.EARTH, waterBreathing.getElement());
        Assert.assertEquals(SpellType.BUFF, waterBreathing.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, waterBreathing.getCastingAction());
        Assert.assertEquals(30, waterBreathing.getManaCost());
        Assert.assertEquals(15, waterBreathing.getChargeUpTicks());
        Assert.assertEquals(250, waterBreathing.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(1200),
            waterBreathing.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            waterBreathing.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertFalse(waterBreathing.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(waterBreathing.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(waterBreathing.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition tornado = snapshot.require(id("tornado"));
        Assert.assertEquals(SpellTier.ADVANCED, tornado.getTier());
        Assert.assertEquals(SpellElement.EARTH, tornado.getElement());
        Assert.assertEquals(SpellType.ATTACK, tornado.getType());
        Assert.assertEquals(SpellCastingAction.POINT, tornado.getCastingAction());
        Assert.assertEquals(35, tornado.getManaCost());
        Assert.assertEquals(10, tornado.getChargeUpTicks());
        Assert.assertEquals(80, tornado.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(200),
            tornado.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertEquals(
            Double.valueOf(0.33),
            tornado.getBaseProperties()
                .require(BuiltInSpellProperties.SPEED));
        Assert.assertEquals(
            Double.valueOf(4),
            tornado.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Double.valueOf(1),
            tornado.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(0.2),
            tornado.getBaseProperties()
                .require(BuiltInSpellProperties.UPWARD_ACCELERATION));
        Assert.assertTrue(tornado.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(tornado.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(tornado.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition glide = snapshot.require(id("glide"));
        Assert.assertEquals(SpellTier.ADVANCED, glide.getTier());
        Assert.assertEquals(SpellElement.EARTH, glide.getElement());
        Assert.assertEquals(SpellType.UTILITY, glide.getType());
        Assert.assertEquals(SpellCastingAction.POINT_DOWN, glide.getCastingAction());
        Assert.assertEquals(5, glide.getManaCost());
        Assert.assertEquals(0, glide.getChargeUpTicks());
        Assert.assertEquals(0, glide.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(0.4),
            glide.getBaseProperties()
                .require(BuiltInSpellProperties.SPEED));
        Assert.assertEquals(
            Double.valueOf(0.1),
            glide.getBaseProperties()
                .require(BuiltInSpellProperties.FALL_SPEED));
        Assert.assertEquals(
            Double.valueOf(0.1),
            glide.getBaseProperties()
                .require(BuiltInSpellProperties.ACCELERATION));
        Assert.assertTrue(glide.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(glide.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(glide.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition summonSpiritHorse = snapshot.require(id("summon_spirit_horse"));
        Assert.assertEquals(SpellTier.ADVANCED, summonSpiritHorse.getTier());
        Assert.assertEquals(SpellElement.EARTH, summonSpiritHorse.getElement());
        Assert.assertEquals(SpellType.MINION, summonSpiritHorse.getType());
        Assert.assertEquals(SpellCastingAction.SUMMON, summonSpiritHorse.getCastingAction());
        Assert.assertEquals(50, summonSpiritHorse.getManaCost());
        Assert.assertEquals(10, summonSpiritHorse.getChargeUpTicks());
        Assert.assertEquals(150, summonSpiritHorse.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(2),
            summonSpiritHorse.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertTrue(summonSpiritHorse.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(summonSpiritHorse.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(summonSpiritHorse.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition spiderSwarm = snapshot.require(id("spider_swarm"));
        Assert.assertEquals(SpellTier.ADVANCED, spiderSwarm.getTier());
        Assert.assertEquals(SpellElement.EARTH, spiderSwarm.getElement());
        Assert.assertEquals(SpellType.MINION, spiderSwarm.getType());
        Assert.assertEquals(SpellCastingAction.SUMMON, spiderSwarm.getCastingAction());
        Assert.assertEquals(45, spiderSwarm.getManaCost());
        Assert.assertEquals(10, spiderSwarm.getChargeUpTicks());
        Assert.assertEquals(200, spiderSwarm.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            spiderSwarm.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_LIFETIME));
        Assert.assertEquals(
            Integer.valueOf(5),
            spiderSwarm.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_COUNT));
        Assert.assertEquals(
            Double.valueOf(3),
            spiderSwarm.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertTrue(spiderSwarm.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(spiderSwarm.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(spiderSwarm.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition slime = snapshot.require(id("slime"));
        Assert.assertEquals(SpellTier.ADVANCED, slime.getTier());
        Assert.assertEquals(SpellElement.EARTH, slime.getElement());
        Assert.assertEquals(SpellType.ATTACK, slime.getType());
        Assert.assertEquals(SpellCastingAction.POINT, slime.getCastingAction());
        Assert.assertEquals(20, slime.getManaCost());
        Assert.assertEquals(0, slime.getChargeUpTicks());
        Assert.assertEquals(50, slime.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(8),
            slime.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(200),
            slime.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertTrue(slime.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(slime.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(slime.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition cobwebs = snapshot.require(id("cobwebs"));
        Assert.assertEquals(SpellTier.ADVANCED, cobwebs.getTier());
        Assert.assertEquals(SpellElement.EARTH, cobwebs.getElement());
        Assert.assertEquals(SpellType.ATTACK, cobwebs.getType());
        Assert.assertEquals(SpellCastingAction.POINT, cobwebs.getCastingAction());
        Assert.assertEquals(30, cobwebs.getManaCost());
        Assert.assertEquals(0, cobwebs.getChargeUpTicks());
        Assert.assertEquals(70, cobwebs.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(12),
            cobwebs.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(1.23),
            cobwebs.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_RADIUS));
        Assert.assertEquals(
            Integer.valueOf(400),
            cobwebs.getBaseProperties()
                .require(BuiltInSpellProperties.DURATION));
        Assert.assertTrue(cobwebs.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(cobwebs.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(cobwebs.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition petrify = snapshot.require(id("petrify"));
        Assert.assertEquals(SpellTier.ADVANCED, petrify.getTier());
        Assert.assertEquals(SpellElement.SORCERY, petrify.getElement());
        Assert.assertEquals(SpellType.ATTACK, petrify.getType());
        Assert.assertEquals(SpellCastingAction.POINT, petrify.getCastingAction());
        Assert.assertEquals(40, petrify.getManaCost());
        Assert.assertEquals(20, petrify.getChargeUpTicks());
        Assert.assertEquals(100, petrify.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            petrify.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Integer.valueOf(900),
            petrify.getBaseProperties()
                .require(BuiltInSpellProperties.MINIMUM_EFFECT_DURATION));
        Assert.assertTrue(petrify.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(petrify.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(petrify.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition invisibility = snapshot.require(id("invisibility"));
        Assert.assertEquals(SpellTier.ADVANCED, invisibility.getTier());
        Assert.assertEquals(SpellElement.SORCERY, invisibility.getElement());
        Assert.assertEquals(SpellType.BUFF, invisibility.getType());
        Assert.assertEquals(SpellCastingAction.POINT_UP, invisibility.getCastingAction());
        Assert.assertEquals(35, invisibility.getManaCost());
        Assert.assertEquals(15, invisibility.getChargeUpTicks());
        Assert.assertEquals(200, invisibility.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            invisibility.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_DURATION));
        Assert.assertEquals(
            Integer.valueOf(0),
            invisibility.getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH));
        Assert.assertTrue(invisibility.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(invisibility.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(invisibility.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition levitation = snapshot.require(id("levitation"));
        Assert.assertEquals(SpellTier.ADVANCED, levitation.getTier());
        Assert.assertEquals(SpellElement.SORCERY, levitation.getElement());
        Assert.assertEquals(SpellType.UTILITY, levitation.getType());
        Assert.assertEquals(SpellCastingAction.POINT_DOWN, levitation.getCastingAction());
        Assert.assertEquals(10, levitation.getManaCost());
        Assert.assertEquals(0, levitation.getChargeUpTicks());
        Assert.assertEquals(0, levitation.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(0.5),
            levitation.getBaseProperties()
                .require(BuiltInSpellProperties.SPEED));
        Assert.assertEquals(
            Double.valueOf(0.1),
            levitation.getBaseProperties()
                .require(BuiltInSpellProperties.ACCELERATION));
        Assert.assertTrue(levitation.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(levitation.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(levitation.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition forceOrb = snapshot.require(id("force_orb"));
        Assert.assertEquals(SpellTier.ADVANCED, forceOrb.getTier());
        Assert.assertEquals(SpellElement.SORCERY, forceOrb.getElement());
        Assert.assertEquals(SpellType.PROJECTILE, forceOrb.getType());
        Assert.assertEquals(SpellCastingAction.POINT, forceOrb.getCastingAction());
        Assert.assertEquals(20, forceOrb.getManaCost());
        Assert.assertEquals(0, forceOrb.getChargeUpTicks());
        Assert.assertEquals(20, forceOrb.getCooldownTicks());
        Assert.assertEquals(
            Double.valueOf(10),
            forceOrb.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
        Assert.assertEquals(
            Double.valueOf(4),
            forceOrb.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(4),
            forceOrb.getBaseProperties()
                .require(BuiltInSpellProperties.BLAST_RADIUS));
        Assert.assertTrue(forceOrb.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(forceOrb.isAvailableFrom(SpellAvailability.DISPENSERS));
        Assert.assertTrue(forceOrb.isAvailableFrom(SpellAvailability.COMMANDS));

        SpellDefinition summonSnowGolem = snapshot.require(id("summon_snow_golem"));
        Assert.assertEquals(SpellTier.APPRENTICE, summonSnowGolem.getTier());
        Assert.assertEquals(SpellElement.ICE, summonSnowGolem.getElement());
        Assert.assertEquals(SpellCastingAction.SUMMON, summonSnowGolem.getCastingAction());
        Assert.assertEquals(15, summonSnowGolem.getManaCost());
        Assert.assertEquals(10, summonSnowGolem.getChargeUpTicks());
        Assert.assertEquals(20, summonSnowGolem.getCooldownTicks());
        Assert.assertEquals(
            Integer.valueOf(600),
            summonSnowGolem.getBaseProperties()
                .require(BuiltInSpellProperties.MINION_LIFETIME));
        Assert.assertEquals(
            Double.valueOf(2),
            summonSnowGolem.getBaseProperties()
                .require(BuiltInSpellProperties.SUMMON_RADIUS));
        Assert.assertTrue(summonSnowGolem.isAvailableFrom(SpellAvailability.NPCS));
        Assert.assertTrue(summonSnowGolem.isAvailableFrom(SpellAvailability.DISPENSERS));
    }

    @Test
    public void canonicalHashDoesNotDependOnOverrideDirectory() throws Exception {
        SpellSnapshot first = load(temporaryFolder.newFolder("first"));
        SpellSnapshot second = load(temporaryFolder.newFolder("second"));

        Assert.assertEquals(first.getCanonicalJson(), second.getCanonicalJson());
        Assert.assertEquals(first.getHash(), second.getHash());
        // Reviewed defaults including the placed slow/speed time bubbles, Light moved to the magic element, and
        // Greater Ward merged into Ward.
        Assert.assertEquals("cbff9b2e8170f991e5fbe7bb45a56d2d155f6114287a6946e73ecbd279868a4b", first.getHash());
    }

    @Test
    public void leavesOutSpellsWhoseRequiredModsAreMissing() throws Exception {
        File directory = temporaryFolder.newFolder("required");
        write(new File(directory, "spectral_warp_door.json"), """
            {
              "cost": 90
            }
            """);
        SpellPropertyRegistry registry = BuiltInSpellProperties.createRegistry();
        registry.freeze();
        ClassLoader classLoader = SpellDataLoaderTest.class.getClassLoader();

        SpellSnapshot without = new SpellDataLoader(classLoader, registry, modId -> false).load(directory);
        SpellSnapshot with = new SpellDataLoader(classLoader, registry, "dimdoors"::equals).load(directory);

        Assert.assertNull(
            "a spell needing Dimensional Doors is left out without it, its override unused",
            without.get(id("spectral_warp_door")));
        // The Dimensional Doors spell family
        for (String spell : new String[] { "spectral_warp_door", "spectral_pocket_door", "cleanse_rift",
            "stabilize_rift", "rift_wormhole" }) {
            Assert.assertNull(spell + " needs Dimensional Doors", without.get(id(spell)));
            Assert.assertNotNull(spell + " exists with Dimensional Doors", with.get(id(spell)));
        }
        Assert.assertEquals(without.size() + 5, with.size());
        Assert.assertEquals(
            90,
            with.require(id("spectral_warp_door"))
                .getManaCost());
    }

    @Test
    public void appliesSparseBalanceAndAvailabilityOverrides() throws Exception {
        File directory = temporaryFolder.newFolder("overrides");
        write(new File(directory, "magic_missile.json"), """
            {
              "cost": 7,
              "enabled": {
                "trades": false
              },
              "base_properties": {
                "damage": 4.5
              }
            }
            """);

        SpellDefinition definition = load(directory).require(id("magic_missile"));

        Assert.assertEquals(7, definition.getManaCost());
        Assert.assertFalse(definition.isAvailableFrom(SpellAvailability.TRADES));
        Assert.assertTrue(definition.isAvailableFrom(SpellAvailability.WANDS));
        Assert.assertEquals(
            Double.valueOf(4.5),
            definition.getBaseProperties()
                .require(BuiltInSpellProperties.DAMAGE));
        Assert.assertEquals(
            Double.valueOf(18),
            definition.getBaseProperties()
                .require(BuiltInSpellProperties.RANGE));
    }

    @Test
    public void rejectsIdentityOverrides() throws Exception {
        File directory = temporaryFolder.newFolder("identity");
        write(new File(directory, "magic_missile.json"), "{\"behavior\":\"test:replacement\"}");

        IllegalArgumentException exception = Assert.assertThrows(IllegalArgumentException.class, () -> load(directory));

        Assert.assertTrue(
            exception.getMessage(),
            exception.getMessage()
                .contains("Unknown spell override"));
    }

    @Test
    public void rejectsUnknownSpellAndPropertyOverrides() throws Exception {
        File unknownSpellDirectory = temporaryFolder.newFolder("unknown-spell");
        write(new File(unknownSpellDirectory, "not_registered.json"), "{\"cost\":1}");
        Assert.assertThrows(IllegalArgumentException.class, () -> load(unknownSpellDirectory));

        File unknownPropertyDirectory = temporaryFolder.newFolder("unknown-property");
        write(new File(unknownPropertyDirectory, "magic_missile.json"), "{\"base_properties\":{\"typo_damage\":4}}");
        Assert.assertThrows(IllegalArgumentException.class, () -> load(unknownPropertyDirectory));
    }

    @Test
    public void configuresInvokeWeatherThunderChanceWithinProbabilityBounds() throws Exception {
        File configuredDirectory = temporaryFolder.newFolder("invoke-weather-configured");
        write(
            new File(configuredDirectory, "invoke_weather.json"),
            "{\"base_properties\":{\"thunderstorm_chance\":0.75}}");
        Assert.assertEquals(
            Double.valueOf(0.75),
            load(configuredDirectory).require(id("invoke_weather"))
                .getBaseProperties()
                .require(BuiltInSpellProperties.THUNDERSTORM_CHANCE));

        File invalidDirectory = temporaryFolder.newFolder("invoke-weather-invalid");
        write(
            new File(invalidDirectory, "invoke_weather.json"),
            "{\"base_properties\":{\"thunderstorm_chance\":1.01}}");
        Assert.assertThrows(IllegalArgumentException.class, () -> load(invalidDirectory));
    }

    @Test
    public void configuresShadowWardReflectionWithinProbabilityBounds() throws Exception {
        File configuredDirectory = temporaryFolder.newFolder("shadow-ward-configured");
        write(new File(configuredDirectory, "shadow_ward.json"), "{\"base_properties\":{\"reflected_fraction\":0.75}}");
        Assert.assertEquals(
            Double.valueOf(0.75),
            load(configuredDirectory).require(id("shadow_ward"))
                .getBaseProperties()
                .require(BuiltInSpellProperties.REFLECTED_FRACTION));

        File invalidDirectory = temporaryFolder.newFolder("shadow-ward-invalid");
        write(new File(invalidDirectory, "shadow_ward.json"), "{\"base_properties\":{\"reflected_fraction\":-0.01}}");
        Assert.assertThrows(IllegalArgumentException.class, () -> load(invalidDirectory));
    }

    @Test
    public void configuresDecayPatchCountAsANonNegativeInteger() throws Exception {
        File configuredDirectory = temporaryFolder.newFolder("decay-configured");
        write(new File(configuredDirectory, "decay.json"), "{\"base_properties\":{\"decay_patches_spawned\":8}}");
        Assert.assertEquals(
            Integer.valueOf(8),
            load(configuredDirectory).require(id("decay"))
                .getBaseProperties()
                .require(BuiltInSpellProperties.DECAY_PATCHES_SPAWNED));

        File invalidDirectory = temporaryFolder.newFolder("decay-invalid");
        write(new File(invalidDirectory, "decay.json"), "{\"base_properties\":{\"decay_patches_spawned\":-1}}");
        Assert.assertThrows(IllegalArgumentException.class, () -> load(invalidDirectory));
    }

    @Test
    public void rejectsDuplicateDefinitions() throws Exception {
        SpellDefinition definition = load(temporaryFolder.newFolder("duplicate-source")).require(id("heal"));

        IllegalArgumentException exception = Assert.assertThrows(
            IllegalArgumentException.class,
            () -> SpellSnapshot.create(java.util.Arrays.asList(definition, definition)));

        Assert.assertTrue(
            exception.getMessage(),
            exception.getMessage()
                .contains("Duplicate spell ID"));
    }

    private static SpellSnapshot load(File overrideDirectory) {
        SpellPropertyRegistry registry = BuiltInSpellProperties.createRegistry();
        registry.freeze();
        return new SpellDataLoader(SpellDataLoaderTest.class.getClassLoader(), registry).load(overrideDirectory);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("uraltezauber", path);
    }

    private static void write(File file, String value) throws Exception {
        Files.write(file.toPath(), value.getBytes(StandardCharsets.UTF_8));
    }
}
