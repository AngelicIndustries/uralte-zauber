package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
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

public class ChainLightningBehaviorTest {

    @Test
    public void selectsNearestValidLivingTargetsInsideTheSphere() {
        EntityZombie excluded = zombie(0, 0, 0);
        EntityZombie nearest = zombie(1, 0, 0);
        EntityZombie second = zombie(2, 0, 0);
        EntityZombie rejected = zombie(0.5, 0, 0);
        EntityZombie outside = zombie(5.01, 0, 0);
        EntityZombie dead = zombie(0.25, 0, 0);
        dead.setDead();
        Set<EntityLivingBase> exclusions = Collections.newSetFromMap(new IdentityHashMap<>());
        exclusions.add(excluded);

        List<EntityLivingBase> selected = ChainLightningBehavior.selectTargets(
            Arrays.asList(outside, second, dead, excluded, nearest, rejected),
            0,
            0,
            0,
            5,
            exclusions,
            target -> target != rejected,
            2);

        assertEquals(Arrays.asList(nearest, second), selected);
    }

    @Test
    public void eachTertiaryBranchMaySelectTheSameOtherwiseValidTarget() {
        EntityZombie tertiary = zombie(1, 0, 0);
        Set<EntityLivingBase> exclusions = Collections.newSetFromMap(new IdentityHashMap<>());

        List<EntityLivingBase> firstBranch = ChainLightningBehavior
            .selectTargets(Collections.singletonList(tertiary), 0, 0, 0, 5, exclusions, target -> true, 2);
        List<EntityLivingBase> secondBranch = ChainLightningBehavior
            .selectTargets(Collections.singletonList(tertiary), 0, 0, 0, 5, exclusions, target -> true, 2);

        assertEquals(Collections.singletonList(tertiary), firstBranch);
        assertEquals(Collections.singletonList(tertiary), secondBranch);
    }

    @Test
    public void zeroTargetLimitAndInvalidBoundsAreSafe() {
        EntityZombie target = zombie(1, 0, 0);
        assertTrue(
            ChainLightningBehavior
                .selectTargets(Collections.singletonList(target), 0, 0, 0, 5, Collections.emptySet(), entity -> true, 0)
                .isEmpty());
        assertThrowsSelection(-1, 1);
        assertThrowsSelection(1, -1);
    }

    @Test
    public void usesOfficialAimAssist() {
        assertEquals(0.6, new ChainLightningBehavior().aimAssist(), 0.0001);
    }

    @Test
    public void electrocutesWithAttributedShockDamage() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        RecordingZombie target = new RecordingZombie(world);
        SpellCastContext context = new SpellCastContext(caster, profile(), SpellCastSource.WAND);

        assertTrue(ChainLightningBehavior.electrocute(context, target, 8));
        assertEquals(8, target.damage, 0);
        assertTrue(target.source instanceof ISpellDamageSource);
        ISpellDamageSource spellSource = (ISpellDamageSource) target.source;
        assertEquals(SpellIds.CHAIN_LIGHTNING, spellSource.getSpellId());
        assertEquals(SpellDamageType.SHOCK, spellSource.getSpellDamageType());
    }

    private static void assertThrowsSelection(double range, int limit) {
        boolean threw = false;
        try {
            ChainLightningBehavior
                .selectTargets(Collections.emptyList(), 0, 0, 0, range, Collections.emptySet(), entity -> true, limit);
        } catch (IllegalArgumentException exception) {
            threw = true;
        }
        assertTrue(threw);
    }

    private static EntityZombie zombie(double x, double y, double z) {
        EntityZombie zombie = new EntityZombie(null);
        zombie.setPosition(x, y, z);
        return zombie;
    }

    private static ResolvedSpellProfile profile() {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) {
            availability.put(source, true);
        }
        SpellDefinition definition = new SpellDefinition(
            SpellIds.CHAIN_LIGHTNING,
            SpellIds.CHAIN_LIGHTNING,
            SpellCastingAction.POINT,
            availability,
            SpellTier.ADVANCED,
            SpellElement.LIGHTNING,
            SpellType.ATTACK,
            25,
            5,
            50,
            SpellProperties.empty());
        return ResolvedSpellProfile.resolve(definition, SpellModifiers.empty());
    }

    private static final class RecordingZombie extends EntityZombie {

        private DamageSource source;
        private float damage;

        private RecordingZombie(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            this.source = source;
            damage = amount;
            return true;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "chain-lightning-behavior-test",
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
