package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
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

public class EntityTornadoTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityTornado original = new EntityTornado(null, OwnerIdentity.of(owner), 900, 5.5, 2.25F, 0.35, 0.2, -0.3);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityTornado decoded = new EntityTornado(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(900, decoded.getLifetime());
        assertEquals(5.5, decoded.getEffectRadius(), 0);
        assertEquals(5.5, decoded.width, 0);
        assertEquals(EntityTornado.HEIGHT, decoded.height, 0);
        assertEquals(2.25, decoded.getDamage(), 0);
        assertEquals(0.35, decoded.getUpwardAcceleration(), 0);
        assertEquals(0.2, decoded.getHorizontalVelocityX(), 0);
        assertEquals(-0.3, decoded.getHorizontalVelocityZ(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerLifetimeAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityTornado original = new EntityTornado(null, OwnerIdentity.of(owner), 240, 3.5, 1.5F, 0.25, -0.1, 0.4);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityTornado decoded = new EntityTornado(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getLifetime());
        assertEquals(3.5, decoded.getEffectRadius(), 0);
        assertEquals(1.5, decoded.getDamage(), 0);
        assertEquals(0.25, decoded.getUpwardAcceleration(), 0);
        assertEquals(-0.1, decoded.getHorizontalVelocityX(), 0);
        assertEquals(0.4, decoded.getHorizontalVelocityZ(), 0);
    }

    @Test
    public void officialEffectRadiusIsTheConstructDiameter() {
        EntityZombie target = new EntityZombie((World) null);
        target.setPosition(2, 0, 0);
        assertTrue(EntityTornado.isWithinRadius(target, 0, 0, 0, 2));

        target.setPosition(2.01, 0, 0);
        assertFalse(EntityTornado.isWithinRadius(target, 0, 0, 0, 2));
    }

    @Test
    public void targetIsPulledInwardLiftedDamagedAndIgnited() {
        TestWorld world = new TestWorld();
        EntityZombie owner = new EntityZombie(world);
        OwnerIdentity identity = OwnerIdentity.of(owner);
        EntityTornado tornado = new EntityTornado(world, identity, 200, 4, 1.25F, 0.2, 0.33, 0);
        tornado.setPosition(0, 0, 0);
        tornado.setFire(5);
        RecordingZombie target = new RecordingZombie(world);
        target.setPosition(1, 0, 0);
        target.motionY = 0.3;

        assertTrue(tornado.affectTarget(identity, target));
        assertEquals(1.25, target.lastDamage, 0);
        assertEquals(-0.375, target.motionX, 0);
        assertEquals(0.5, target.motionY, 0);
        assertEquals(-0.5, target.motionZ, 0);
        assertTrue(target.isBurning());
        assertFalse(tornado.affectTarget(identity, owner));
    }

    @Test
    public void surfaceScanPrefersTheEquidistantLowerSurface() {
        TestWorld world = new TestWorld(4, 6);

        assertEquals(Integer.valueOf(5), EntityTornado.nearestSurfaceY(world, 0, 5, 0, 5));
        assertNull(EntityTornado.nearestSurfaceY(new TestWorld(), 0, 5, 0, 5));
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

        private final int[] solidY;

        private TestWorld(int... solidY) {
            super(
                null,
                "tornado-entity-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
            this.solidY = solidY;
        }

        @Override
        public boolean isAirBlock(int x, int y, int z) {
            for (int solid : solidY) {
                if (y == solid) {
                    return false;
                }
            }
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
}
