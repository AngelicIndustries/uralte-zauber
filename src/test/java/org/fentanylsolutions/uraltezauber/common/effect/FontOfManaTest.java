package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class FontOfManaTest {

    @Test
    public void cooldownBonusMultipliesExistingUpgradesAndStopsWhenRemoved() {
        int slot = 24;
        while (slot < Potion.potionTypes.length && Potion.potionTypes[slot] != null) slot++;
        assertTrue(slot < Potion.potionTypes.length);
        var previous = ModPotions.fontOfMana;
        try {
            ModPotions.fontOfMana = new PotionSynchronizedMagic(slot, false, 0, "font_of_mana");
            var caster = new EntityZombie(new SpellTestWorld());
            var definitions = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
                .load(new File("build/no-font-overrides"));
            var modifiers = SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.COOLDOWN, 0.8)
                .build();
            caster.addPotionEffect(new PotionEffect(slot, 600, 1));
            var event = new SpellCastEvent.Pre(
                SpellCastSource.NPC,
                definitions.require(SpellIds.LIGHTNING_HAMMER),
                caster,
                modifiers);
            DefensiveMagicEffectHandler.INSTANCE.onBuffModifiers(event);
            assertEquals(
                0.8 / 3,
                event.getModifiers()
                    .get(BuiltInSpellModifiers.COOLDOWN),
                0.000001);
            assertEquals(
                1,
                event.getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY),
                0);
            caster.removePotionEffect(slot);
            var unbuffed = new SpellCastEvent.Pre(
                SpellCastSource.NPC,
                definitions.require(SpellIds.LIGHTNING_HAMMER),
                caster,
                modifiers);
            DefensiveMagicEffectHandler.INSTANCE.onBuffModifiers(unbuffed);
            assertEquals(
                0.8,
                unbuffed.getModifiers()
                    .get(BuiltInSpellModifiers.COOLDOWN),
                0);
        } finally {
            ModPotions.fontOfMana = previous;
            Potion.potionTypes[slot] = null;
        }
    }
}
