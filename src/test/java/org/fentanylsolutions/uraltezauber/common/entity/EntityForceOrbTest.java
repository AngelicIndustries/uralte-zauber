package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityForceOrbTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityForceOrb original = new EntityForceOrb(null, caster, 10, 6, 5.5, 1.25F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityForceOrb decoded = new EntityForceOrb(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(6, decoded.getDamage(), 0);
        assertEquals(5.5, decoded.getBlastRadius(), 0);
        assertEquals(1.25, decoded.getBlastMultiplier(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityForceOrb original = new EntityForceOrb(null, caster, 10, 4.5F, 4, 1.5F);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityForceOrb decoded = new EntityForceOrb(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(4.5, decoded.getDamage(), 0);
        assertEquals(4, decoded.getBlastRadius(), 0);
        assertEquals(1.5, decoded.getBlastMultiplier(), 0);
    }

    @Test
    public void blastUsesSphericalBounds() {
        EntityZombie target = new EntityZombie((World) null);
        target.setPosition(2, 3, 0);
        assertTrue(EntityForceOrb.isWithinRadius(target, 0, 0, 0, 13));
        assertFalse(EntityForceOrb.isWithinRadius(target, 0, 0, 0, 12.99));
    }

    @Test
    public void officialRepulsionReplacesHorizontalMotionAndAddsVerticalMotion() {
        Vec3 repulsion = EntityForceOrb.calculateRepulsion(0, 0, 2, -1, 0.3);

        assertEquals(0.75, repulsion.xCoord, 0);
        assertEquals(0.7, repulsion.yCoord, 0.000001);
        assertEquals(-0.625, repulsion.zCoord, 0);
    }

    @Test
    public void affectedTargetIsDamagedAndRepelledButOwnerIsExcluded() {
        TestWorld world = new TestWorld();
        EntityZombie owner = new EntityZombie(world);
        OwnerIdentity identity = OwnerIdentity.of(owner);
        EntityForceOrb orb = new EntityForceOrb(world, owner, 10, 4, 4, 1);
        orb.setPosition(0, 0, 0);
        RecordingZombie target = new RecordingZombie(world);
        target.setPosition(2, 0, -1);
        target.motionY = 0.3;

        assertTrue(orb.affectTarget(identity, target));
        assertEquals(4, target.lastDamage, 0);
        assertEquals(0.75, target.motionX, 0);
        assertEquals(0.7, target.motionY, 0.000001);
        assertEquals(-0.625, target.motionZ, 0);
        assertTrue(target.velocityChanged);
        assertFalse(orb.affectTarget(identity, owner));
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
                "force-orb-entity-test",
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
