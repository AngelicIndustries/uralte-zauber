package industries.angelic.uraltezauber.common.entity;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.testutil.BlockSpellTestWorld;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;
import io.netty.buffer.Unpooled;

public class EntityLightningHammerTest {

    @Test
    public void throwPlacementSweepsAgainstFloorAndWallAndRejectsAnObstructedOrigin() {
        var world = new CollisionWorld();
        var caster = new EntityZombie(world);
        caster.setPosition(0, 64, 0);
        var hammer = new EntityLightningHammer(world);
        // The old eye-centred launch put the bottom below y=64 when aiming straight down.
        assertTrue(hammer.positionForThrow(caster, Vec3.createVectorHelper(0, -1, 0)));
        assertEquals(64, hammer.boundingBox.minY, 0);
        assertTrue(
            world.getCollidingBoundingBoxes(hammer, hammer.boundingBox)
                .isEmpty());

        world.obstacles.add(AxisAlignedBB.getBoundingBox(1, 64, -2, 2, 68, 2));
        assertTrue(hammer.positionForThrow(caster, Vec3.createVectorHelper(1, 0, 0)));
        assertEquals(1, hammer.boundingBox.maxX, 0);
        assertTrue(
            world.getCollidingBoundingBoxes(hammer, hammer.boundingBox)
                .isEmpty());
        caster.setPosition(.75, 64, 0);
        assertFalse(hammer.positionForThrow(caster, Vec3.createVectorHelper(1, 0, 0)));
    }

    @Test
    public void heavyImpactFinishesPendingClientInterpolationAtTheBolt() {
        var world = new CollisionWorld();
        world.isRemote = true;
        var hammer = new EntityLightningHammer(world);
        hammer.setPosition(1, 71, 3);
        hammer.setPositionAndRotation2(1, 67, 3, 0, 0, 3);
        hammer.updateClientPosition();
        hammer.landOnClient(1, 64, 3);
        assertEquals(64, hammer.prevPosY, 0);
        assertEquals(64, hammer.lastTickPosY, 0);
        hammer.updateClientPosition();
        assertEquals(64, hammer.posY, 0);
        assertEquals(64, hammer.boundingBox.minY, 0);
    }

    @Test
    public void landingStopsSpinOnTrackingClientsAndTheSettledPositionDoesNotDrift() {
        var serverWorld = new CollisionWorld();
        var caster = new EntityZombie(serverWorld);
        caster.setPosition(0, 64, 0);
        var server = new EntityLightningHammer(serverWorld);
        server.initialize(OwnerIdentity.of(caster), 0, 64, 0, 600, 3, 6, 10);
        Vec3 down = Vec3.createVectorHelper(0, -1, 0);
        assertTrue(server.positionForThrow(caster, down));
        server.startThrow(down, 0, 90);

        var clientWorld = new CollisionWorld();
        clientWorld.isRemote = true;
        var client = new EntityLightningHammer(clientWorld);
        client.setLocationAndAngles(0, 64.25, 0, 0, 0);
        var buffer = Unpooled.buffer();
        server.writeSpawnData(buffer);
        client.readSpawnData(buffer);
        buffer.release();
        assertTrue(client.spinAngle(1) > 0);
        server.getDataWatcher()
            .getChanged();

        server.onUpdate();
        assertTrue(server.onGround);
        assertEquals(64, server.posY, 0);
        assertEquals(0, server.spinAngle(1), 0);
        client.getDataWatcher()
            .updateWatchedObjectsFromList(
                server.getDataWatcher()
                    .getChanged());
        client.setPositionAndRotation2(server.posX, server.posY, server.posZ, 0, 0, 3);
        client.motionY = -.75; // A late velocity packet must not restart local gravity.
        for (int tick = 0; tick < 100; tick++) {
            client.onGround = tick % 2 == 0; // Local collision flags must not control presentation.
            client.updateClientPosition();
            assertTrue(client.posY >= 64);
            assertEquals(0, client.spinAngle(.5F), 0);
        }
        assertEquals(64, client.posY, 0);
    }

    @Test
    public void referenceThrowPoseAndFifteenDegreeSpinSurviveSpawnAndReload() {
        var world = new CollisionWorld();
        var server = new EntityLightningHammer(world);
        server.initialize(OwnerIdentity.of(new EntityZombie(world)), 0, 70, 0, 600, 3, 6, 10);
        server.startThrow(Vec3.createVectorHelper(0, -.5, Math.sqrt(.75)), 45, 30);
        assertEquals(-45, server.rotationYaw, 0);
        assertEquals(210, server.spinAngle(0), 0);
        assertEquals(217.5F, server.spinAngle(.5F), 0);
        assertEquals(
            .75,
            Math.sqrt(
                server.motionX * server.motionX + server.motionY * server.motionY + server.motionZ * server.motionZ),
            .00001);
        server.ticksExisted = 8;
        assertEquals(330, server.spinAngle(0), 0);

        var buffer = Unpooled.buffer();
        server.writeSpawnData(buffer);
        var tracked = new EntityLightningHammer(world);
        tracked.readSpawnData(buffer);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
        assertEquals(server.spinAngle(.5F), tracked.spinAngle(.5F), 0);

        var saved = new NBTTagCompound();
        server.writeEntityToNBT(saved);
        var reloaded = new EntityLightningHammer(world);
        reloaded.readEntityFromNBT(saved);
        assertEquals(server.spinAngle(.5F), reloaded.spinAngle(.5F), 0);
    }

    private static final class CollisionWorld extends SpellTestWorld {

        final List<AxisAlignedBB> obstacles = new ArrayList<>();

        CollisionWorld() {
            obstacles.add(AxisAlignedBB.getBoundingBox(-10, 63, -10, 10, 64, 10));
        }

        @Override
        public List<AxisAlignedBB> getCollidingBoundingBoxes(Entity entity, AxisAlignedBB bounds) {
            var result = new ArrayList<AxisAlignedBB>();
            for (var obstacle : obstacles) if (obstacle.intersectsWith(bounds)) result.add(obstacle);
            return result;
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return BlockSpellTestWorld.AIR;
        }

        @Override
        public boolean checkChunksExist(int x1, int y1, int z1, int x2, int y2, int z2) {
            return false;
        }

        @Override
        public boolean canLightningStrikeAt(int x, int y, int z) {
            return false;
        }

        @Override
        public boolean isMaterialInBB(AxisAlignedBB bounds, Material material) {
            return false;
        }

        @Override
        public boolean func_147470_e(AxisAlignedBB bounds) {
            return false;
        }

        @Override
        public List getEntitiesWithinAABB(Class type, AxisAlignedBB bounds) {
            return Collections.emptyList();
        }
    }
}
