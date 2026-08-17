package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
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
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellLightningBolt;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class LightningBoltBehaviorTest {

    @Test
    public void ignoresLivingEntitiesButRetainsOfficialNonLivingRayCollisions() {
        LightningBoltBehavior behavior = new LightningBoltBehavior();

        assertTrue(behavior.ignoreLivingEntities());
        assertFalse(behavior.blocksOnly());
    }

    @Test
    public void strikesTheTargetBlockOnlyWhenTheBlockAboveSeesTheSky() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        LightningBoltBehavior behavior = new LightningBoltBehavior();
        MovingObjectPosition hit = new MovingObjectPosition(4, 5, 6, 1, Vec3.createVectorHelper(4.5, 6, 6.5));
        SpellRayTrace trace = new SpellRayTrace(
            Vec3.createVectorHelper(0, 5, 0),
            Vec3.createVectorHelper(0, 0, 1),
            hit,
            6);

        world.skyVisible = true;
        assertTrue(behavior.onBlockHit(new SpellCastContext(caster, profile(2), SpellCastSource.WAND), trace, hit));
        assertEquals(4, world.skyX);
        assertEquals(6, world.skyY);
        assertEquals(6, world.skyZ);
        assertEquals(1, world.weatherEffects.size());
        EntitySpellLightningBolt lightning = (EntitySpellLightningBolt) world.weatherEffects.get(0);
        assertEquals(4, lightning.posX, 0);
        assertEquals(5, lightning.posY, 0);
        assertEquals(6, lightning.posZ, 0);
        assertEquals(10, lightning.getSpellDamage(), 0);

        TestWorld coveredWorld = new TestWorld();
        coveredWorld.skyVisible = false;
        EntityZombie coveredCaster = new EntityZombie(coveredWorld);
        assertFalse(
            behavior.onBlockHit(new SpellCastContext(coveredCaster, profile(1), SpellCastSource.WAND), trace, hit));
        assertTrue(coveredWorld.weatherEffects.isEmpty());
    }

    private static ResolvedSpellProfile profile(double potency) {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.RANGE, 40D)
            .put(BuiltInSpellProperties.DAMAGE, 5D)
            .build();
        SpellDefinition definition = new SpellDefinition(
            SpellIds.LIGHTNING_BOLT,
            SpellIds.LIGHTNING_BOLT,
            SpellCastingAction.POINT,
            availability,
            SpellTier.ADVANCED,
            SpellElement.LIGHTNING,
            SpellType.ATTACK,
            40,
            10,
            80,
            properties);
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, potency)
            .build();
        return ResolvedSpellProfile.resolve(definition, modifiers);
    }

    private static final class TestWorld extends World {

        private boolean skyVisible;
        private int skyX;
        private int skyY;
        private int skyZ;

        private TestWorld() {
            super(
                null,
                "lightning-bolt-behavior-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        public boolean canBlockSeeTheSky(int x, int y, int z) {
            skyX = x;
            skyY = y;
            skyZ = z;
            return skyVisible;
        }

        @Override
        public boolean doChunksNearChunkExist(int x, int y, int z, int radius) {
            return false;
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
