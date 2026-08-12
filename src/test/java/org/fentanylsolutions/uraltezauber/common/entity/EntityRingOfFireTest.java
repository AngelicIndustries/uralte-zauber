package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityRingOfFireTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityRingOfFire original = new EntityRingOfFire(null, OwnerIdentity.of(owner), 900, 3.5, 2.25F, 14);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityRingOfFire decoded = new EntityRingOfFire(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(900, decoded.getLifetime());
        assertEquals(3.5, decoded.getEffectRadius(), 0);
        assertEquals(7, decoded.width, 0);
        assertEquals(1, decoded.height, 0);
        assertEquals(2.25, decoded.getDamage(), 0);
        assertEquals(14, decoded.getBurnDuration());
    }

    @Test
    public void persistentDataRetainsOwnerLifetimeAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityRingOfFire original = new EntityRingOfFire(null, OwnerIdentity.of(owner), 240, 1.75, 7.5F, 10);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityRingOfFire decoded = new EntityRingOfFire(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getLifetime());
        assertEquals(1.75, decoded.getEffectRadius(), 0);
        assertEquals(3.5, decoded.width, 0);
        assertEquals(7.5, decoded.getDamage(), 0);
        assertEquals(10, decoded.getBurnDuration());
    }

    @Test
    public void targetCylinderUsesHorizontalEntityPosition() {
        EntityZombie target = new EntityZombie((World) null);
        target.setPosition(2.5, 100, 0);
        assertTrue(EntityRingOfFire.isWithinCylinder(target, 0, 0, 2.5));

        target.setPosition(2.51, 0, 0);
        assertFalse(EntityRingOfFire.isWithinCylinder(target, 0, 0, 2.5));
    }

    @Test
    public void pulseDamagesAndBurnsValidTargetsButRejectsOwnerAndFireImmuneTargets() {
        TestWorld world = new TestWorld();
        EntityZombie owner = new EntityZombie(world);
        OwnerIdentity identity = OwnerIdentity.of(owner);
        EntityRingOfFire ring = new EntityRingOfFire(world, identity, 600, 2.5, 1, 10);
        RecordingZombie target = new RecordingZombie(world);
        EntityBlaze immune = new EntityBlaze(world);

        assertTrue(ring.affectTarget(identity, target));
        assertEquals(1, target.lastDamage, 0);
        assertTrue(target.isBurning());
        assertFalse(ring.affectTarget(identity, owner));
        assertFalse(ring.affectTarget(identity, immune));
        assertFalse(immune.isBurning());
    }

    private static final class RecordingZombie extends EntityZombie {

        private float lastDamage;

        private RecordingZombie(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            lastDamage = amount;
            return true;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "ring-of-fire-entity-test",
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
