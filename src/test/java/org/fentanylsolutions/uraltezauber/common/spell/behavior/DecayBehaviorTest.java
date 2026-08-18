package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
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
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDecay;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class DecayBehaviorTest {

    private static final Block SOLID = new TestBlock(Material.rock);
    private static final Block HALF_HEIGHT = new TestBlock(Material.rock, 0.5F);
    private static final Block AIR = new TestBlock(Material.air);

    @Test
    public void nearbyFloorScanUsesOfficialLowerFirstTieBreakingAndRange() {
        TestWorld world = new TestWorld().solid(0, 62, 0)
            .solid(0, 66, 0);

        assertEquals(Double.valueOf(63), DecayBehavior.nearestFloor(world, 0, 64, 0, 6));
        assertNull(DecayBehavior.nearestFloor(new TestWorld(), 0, 64, 0, 6));
        assertNull(DecayBehavior.nearestFloor(world, 0, 64, 0, 1));
    }

    @Test
    public void nearbyFloorScanUsesTheActualTopOfPartialBlocks() {
        TestWorld world = new TestWorld().halfHeight(0, 62, 0);

        assertEquals(Double.valueOf(62.5), DecayBehavior.nearestFloor(world, 0, 64, 0, 6));
    }

    @Test
    public void patchFootprintRejectsLedgesWithOnlyCentralSupport() {
        assertTrue(DecayBehavior.supportsPatchFootprint(new TestWorld().solidLayer(63), 0.5, 64, 0.5));
        assertFalse(DecayBehavior.supportsPatchFootprint(new TestWorld().solid(0, 63, 0), 0.5, 64, 0.5));
    }

    @Test
    public void officialCastSpawnsTheAimedPatchPlusConfiguredNearbyPatches() {
        TestWorld world = new TestWorld().solidLayer(63);
        EntityZombie caster = new EntityZombie(world);
        DecayBehavior behavior = new DecayBehavior();
        MovingObjectPosition hit = new MovingObjectPosition(0, 63, 0, 1, Vec3.createVectorHelper(0.2, 64, 0.2));
        SpellRayTrace trace = new SpellRayTrace(
            Vec3.createVectorHelper(0, 65, -2),
            Vec3.createVectorHelper(0, 0, 1),
            hit,
            2);

        assertTrue(behavior.onBlockHit(new SpellCastContext(caster, profile(), SpellCastSource.WAND), trace, hit));
        assertEquals(6, world.spawned.size());
        EntityDecay primary = (EntityDecay) world.spawned.get(0);
        assertEquals(0.2, primary.posX, 0);
        assertEquals(64, primary.posY, 0);
        assertEquals(0.2, primary.posZ, 0);
        for (Entity entity : world.spawned) {
            EntityDecay patch = (EntityDecay) entity;
            assertEquals(400, patch.getLifetime());
            assertEquals(400, patch.getEffectDuration());
        }
    }

    private static ResolvedSpellProfile profile() {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellProperties properties = SpellProperties.builder()
            .put(BuiltInSpellProperties.RANGE, 12D)
            .put(BuiltInSpellProperties.DURATION, 400)
            .put(BuiltInSpellProperties.EFFECT_DURATION, 400)
            .put(BuiltInSpellProperties.DECAY_PATCHES_SPAWNED, 5)
            .build();
        SpellDefinition definition = new SpellDefinition(
            SpellIds.DECAY,
            SpellIds.DECAY,
            SpellCastingAction.POINT,
            availability,
            SpellTier.ADVANCED,
            SpellElement.NECROMANCY,
            SpellType.ATTACK,
            50,
            10,
            200,
            properties);
        return ResolvedSpellProfile.resolve(definition, SpellModifiers.empty());
    }

    private static final class TestWorld extends World {

        private final Set<String> solids = new HashSet<>();
        private final Set<String> halfHeightBlocks = new HashSet<>();
        private final List<Entity> spawned = new ArrayList<>();
        private Integer solidLayer;

        private TestWorld() {
            super(
                null,
                "decay-behavior-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        private TestWorld solid(int x, int y, int z) {
            solids.add(x + ":" + y + ":" + z);
            return this;
        }

        private TestWorld solidLayer(int y) {
            solidLayer = y;
            return this;
        }

        private TestWorld halfHeight(int x, int y, int z) {
            halfHeightBlocks.add(x + ":" + y + ":" + z);
            return this;
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            String position = x + ":" + y + ":" + z;
            if (halfHeightBlocks.contains(position)) {
                return HALF_HEIGHT;
            }
            return (solidLayer != null && solidLayer == y) || solids.contains(position) ? SOLID : AIR;
        }

        @Override
        public boolean spawnEntityInWorld(Entity entity) {
            spawned.add(entity);
            return true;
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

    private static final class TestBlock extends Block {

        private TestBlock(Material material) {
            super(material);
        }

        private TestBlock(Material material, float height) {
            this(material);
            setBlockBounds(0, 0, 0, 1, height, 1);
        }
    }
}
