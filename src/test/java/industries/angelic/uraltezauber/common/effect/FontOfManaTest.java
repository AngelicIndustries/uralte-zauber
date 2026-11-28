package industries.angelic.uraltezauber.common.effect;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.event.SpellCastEvent;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataLoader;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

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
