package org.fentanylsolutions.uraltezauber.api.spell.event;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.junit.Test;

import cpw.mods.fml.common.eventhandler.Cancelable;

public class SpellCastEventTest {

    private static final SpellDefinition DEFINITION = definition();

    @Test
    public void preIsCancelableAndComposesModifiersBeforeResolution() {
        EntityZombie caster = new EntityZombie((World) null);
        SpellCastEvent.Pre event = new SpellCastEvent.Pre(
            SpellCastSource.WAND,
            DEFINITION,
            caster,
            SpellModifiers.empty());

        event.combineModifiers(
            SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.MANA_COST, 0.5)
                .build());
        ResolvedSpellProfile snapshot = event.getProfile();
        event.setModifiers(SpellModifiers.empty());

        assertTrue(SpellCastEvent.Pre.class.isAnnotationPresent(Cancelable.class));
        assertEquals(5, snapshot.getManaCost());
        assertEquals(
            10,
            event.getProfile()
                .getManaCost());
        assertSame(caster, event.getCaster());
        assertEquals(
            caster.getUniqueID(),
            event.getOwner()
                .getId());
        assertTrue(Double.isNaN(event.getX()));
    }

    @Test
    public void postAndFinishAreObservationalWhileTickCanInterrupt() {
        EntityZombie caster = new EntityZombie((World) null);
        SpellCastEvent.Post post = new SpellCastEvent.Post(
            SpellCastSource.SCROLL,
            DEFINITION,
            caster,
            SpellModifiers.empty());
        SpellCastEvent.Tick tick = new SpellCastEvent.Tick(
            SpellCastSource.SCROLL,
            DEFINITION,
            caster,
            SpellModifiers.empty(),
            7);
        SpellCastEvent.Finish finish = new SpellCastEvent.Finish(
            SpellCastSource.SCROLL,
            DEFINITION,
            caster,
            SpellModifiers.empty(),
            8);
        tick.combineModifiers(
            SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.MANA_COST, 0.5)
                .build());

        assertFalse(SpellCastEvent.Post.class.isAnnotationPresent(Cancelable.class));
        assertTrue(SpellCastEvent.Tick.class.isAnnotationPresent(Cancelable.class));
        assertFalse(SpellCastEvent.Finish.class.isAnnotationPresent(Cancelable.class));
        assertEquals(7, tick.getCount());
        assertEquals(8, finish.getCount());
        assertEquals(
            5,
            tick.getProfile()
                .getManaCost());
        assertEquals(
            10,
            finish.getProfile()
                .getManaCost());
        assertEquals(SpellCastSource.SCROLL, tick.getSource());
        assertSame(DEFINITION, finish.getDefinition());
    }

    @Test
    public void continuousCountsCannotBeNegative() {
        EntityZombie caster = new EntityZombie((World) null);

        assertThrows(
            IllegalArgumentException.class,
            () -> new SpellCastEvent.Tick(SpellCastSource.WAND, DEFINITION, caster, SpellModifiers.empty(), -1));
        assertThrows(
            IllegalArgumentException.class,
            () -> new SpellCastEvent.Finish(SpellCastSource.WAND, DEFINITION, caster, SpellModifiers.empty(), -1));
    }

    private static SpellDefinition definition() {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        ResourceLocation id = new ResourceLocation("uraltezauber", "event_test");
        return new SpellDefinition(
            id,
            id,
            availability,
            SpellTier.NOVICE,
            SpellElement.MAGIC,
            SpellType.UTILITY,
            10,
            0,
            20,
            SpellProperties.empty());
    }
}
