package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

public class EntitySkeletonMinionCombatTest {

    @Test
    public void legionSwordsmanStartsMeleeAndHitsHostileMob() throws Exception {
        var world = new CombatWorld();
        var owner = new EntityZombie(world);
        var minion = new EntitySkeletonMinion(world, OwnerIdentity.of(owner), 600, 1, 1);
        equipTestSword(minion);
        assertMeleeHitsMob(world, minion);
        assertFalse(minion.attackEntityAsMob(owner));
    }

    @Test
    public void witherSkeletonUsesTheSameMobCapableMeleeTask() throws Exception {
        var world = new CombatWorld();
        var minion = new EntitySkeletonMinion(
            world,
            OwnerIdentity.of(new EntityZombie(world)),
            600,
            1,
            1,
            EntitySkeletonMinion.Variant.WITHER);
        equipTestSword(minion);
        assertMeleeHitsMob(world, minion);
    }

    @Test
    public void repeatedEquipmentChangesKeepExactlyOneAppropriateCombatTask() {
        var world = new CombatWorld();
        var minion = new EntitySkeletonMinion(world);
        for (int i = 0; i < 3; i++) {
            equipTestSword(minion);
            minion.setCombatTask();
            assertEquals(1, meleeTasks(minion).size());
            assertEquals(0, arrowTaskCount(minion));
            minion.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
            minion.setCombatTask();
            assertTrue(meleeTasks(minion).isEmpty());
            assertEquals(1, arrowTaskCount(minion));
        }
    }

    private static void equipTestSword(EntitySkeletonMinion minion) {
        // Vanilla item IDs are not bootstrapped in the unit runtime; use a real sword instead of null Items.iron_sword.
        minion.setCurrentItemOrArmor(0, new ItemStack(new ItemSword(Item.ToolMaterial.IRON)));
        minion.setCombatTask();
    }

    private static void assertMeleeHitsMob(CombatWorld world, EntitySkeletonMinion minion) throws Exception {
        var target = new Target(world);
        minion.setPosition(0, 64, 0);
        minion.onGround = true;
        target.setPosition(0, 64, 1);
        assertTrue(minion.isValidMinionTarget(target));
        // Bypass only Forge's target-change event: its static tool registry requires full game bootstrap.
        var targetField = EntityLiving.class.getDeclaredField("attackTarget");
        targetField.setAccessible(true);
        targetField.set(minion, target);
        assertSame(target, minion.getAttackTarget());
        assertFalse(new EntityAIAttackOnCollide(minion, EntityPlayer.class, 1.2, false).shouldExecute());
        var tasks = meleeTasks(minion);
        assertEquals(1, tasks.size());
        var melee = tasks.get(0);
        assertTrue("Melee must accept a non-player hostile target", melee.shouldExecute());
        melee.startExecuting();
        melee.updateTask();
        assertTrue("Melee must actually deliver damage", target.damage > 0);
    }

    private static List<EntityAIAttackOnCollide> meleeTasks(EntitySkeletonMinion minion) {
        var result = new ArrayList<EntityAIAttackOnCollide>();
        for (Object object : minion.tasks.taskEntries) {
            var entry = (EntityAITasks.EntityAITaskEntry) object;
            if (entry.action instanceof EntityAIAttackOnCollide melee) result.add(melee);
        }
        return result;
    }

    private static int arrowTaskCount(EntitySkeletonMinion minion) {
        int count = 0;
        for (Object object : minion.tasks.taskEntries)
            if (((EntityAITasks.EntityAITaskEntry) object).action instanceof EntityAIArrowAttack) count++;
        return count;
    }

    private static final class Target extends EntityZombie {

        private float damage;

        private Target(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            damage += amount;
            return true;
        }
    }

    private static final class CombatWorld extends World {

        private CombatWorld() {
            super(
                null,
                "skeleton-combat-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        public PathEntity getPathEntityToEntity(Entity from, Entity to, float range, boolean openDoors,
            boolean closedDoors, boolean avoidsWater, boolean swims) {
            return new PathEntity(new PathPoint[] { new PathPoint(0, 64, 0), new PathPoint(0, 64, 1) });
        }

        @Override
        public MovingObjectPosition rayTraceBlocks(Vec3 from, Vec3 to) {
            return null;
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
