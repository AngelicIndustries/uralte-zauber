package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellCastingAction;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class DetonateBehaviorTest {

    @Test
    public void targetingIgnoresLivingEntitiesButRequiresAConcreteBlockHit() {
        DetonateBehavior behavior = new DetonateBehavior();

        assertTrue(behavior.ignoreLivingEntities());
        assertFalse(behavior.blocksOnly());
    }

    @Test
    public void officialRadiusUsesEntityPositionAroundTargetBlockCoordinates() {
        EntityZombie target = new EntityZombie((World) null);
        target.setPosition(3, 0, 0);
        assertTrue(DetonateBehavior.isWithinRadius(target, 0, 0, 0, 9));

        target.setPosition(3.01, 0, 0);
        assertFalse(DetonateBehavior.isWithinRadius(target, 0, 0, 0, 9));
    }

    @Test
    public void casterTakesDocumentedSelfDamageWithBlastAttribution() {
        RecordingZombie caster = new RecordingZombie(new TestWorld());
        SpellCastContext context = new SpellCastContext(caster, profile(), SpellCastSource.WAND);

        assertTrue(DetonateBehavior.damageTarget(context, caster, 8));
        assertEquals(8, caster.lastDamage, 0);
        assertTrue(caster.lastSource.isExplosion());
    }

    private static ResolvedSpellProfile profile() {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellDefinition definition = new SpellDefinition(
            SpellIds.DETONATE,
            SpellIds.DETONATE,
            SpellCastingAction.POINT,
            availability,
            SpellTier.ADVANCED,
            SpellElement.FIRE,
            SpellType.ATTACK,
            45,
            0,
            50,
            SpellProperties.empty());
        return ResolvedSpellProfile.resolve(definition, SpellModifiers.empty());
    }

    private static final class RecordingZombie extends EntityZombie {

        private float lastDamage;
        private DamageSource lastSource;

        private RecordingZombie(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            lastSource = source;
            lastDamage = amount;
            return true;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "detonate-behavior-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        protected IChunkProvider createChunkProvider() {
            return null;
        }

        @Override
        protected int func_152379_p() {
            return 0;
        }

        @Override
        public Entity getEntityByID(int id) {
            return null;
        }
    }
}
