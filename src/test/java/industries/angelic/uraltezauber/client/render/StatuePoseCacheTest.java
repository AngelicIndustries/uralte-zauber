package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.junit.Test;

import industries.angelic.uraltezauber.common.statue.FrozenEntityInterpolationAccess;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.StatueMaterial;
import industries.angelic.uraltezauber.common.statue.StatuePose;

public class StatuePoseCacheTest {

    @Test
    public void capturesTheSameInterpolatedAnglesVanillaRendered() {
        EntityZombie zombie = new EntityZombie((World) null);
        zombie.prevRotationPitch = -20;
        zombie.rotationPitch = 20;
        zombie.prevRotationYawHead = 170;
        zombie.rotationYawHead = -170;
        zombie.prevRenderYawOffset = -170;
        zombie.renderYawOffset = 170;

        StatuePose pose = StatuePoseCache.interpolate(zombie, 4.25, 65, -8.75, 42, 0.25F);

        assertEquals(4.25, pose.x(), 0);
        assertEquals(65, pose.y(), 0);
        assertEquals(-8.75, pose.z(), 0);
        assertEquals(42, pose.yaw(), 0);
        assertEquals(-10, pose.pitch(), 0);
        assertEquals(175, pose.headYaw(), 0);
        assertEquals(-175, pose.bodyYaw(), 0);
    }

    @Test
    public void clampsInterpolationToARealRenderFrame() {
        EntityZombie zombie = new EntityZombie((World) null);
        zombie.prevRotationPitch = 10;
        zombie.rotationPitch = 30;

        assertEquals(
            10,
            StatuePoseCache.interpolate(zombie, 0, 0, 0, 0, -1)
                .pitch(),
            0);
        assertEquals(
            30,
            StatuePoseCache.interpolate(zombie, 0, 0, 0, 0, 2)
                .pitch(),
            0);
    }

    @Test
    public void thawStartsFromTheHeldVisualRotationInsteadOfAStaleServerAngle() {
        EntityZombie zombie = new EntityZombie((World) null);
        zombie.rotationYaw = zombie.prevRotationYaw = -140;
        zombie.rotationPitch = zombie.prevRotationPitch = 20;
        zombie.rotationYawHead = zombie.prevRotationYawHead = -130;
        zombie.renderYawOffset = zombie.prevRenderYawOffset = -150;
        StatuePose held = new StatuePose(0, 0, 0, 175, -5, 179, 170);

        StatuePoseCache.applyReleasedRotation(zombie, held);

        assertEquals(175, zombie.rotationYaw, 0);
        assertEquals(175, zombie.prevRotationYaw, 0);
        assertEquals(-5, zombie.rotationPitch, 0);
        assertEquals(-5, zombie.prevRotationPitch, 0);
        assertEquals(179, zombie.rotationYawHead, 0);
        assertEquals(179, zombie.prevRotationYawHead, 0);
        assertEquals(170, zombie.renderYawOffset, 0);
        assertEquals(170, zombie.prevRenderYawOffset, 0);
    }

    @Test
    public void everyStatuePinsTheSameRenderedPoseToItsAuthoritativeGroundHeight() {
        StatuePose rendered = new StatuePose(12.4, 64.125, -8.7, 42, -5, 48, 37);
        StatuePose authoritative = new StatuePose(12.25, 64, -8.5, 35, -10, 42, 30);

        StatuePose held = StatuePoseCache.resolveHeldPose(rendered, authoritative);

        assertEquals(rendered.x(), held.x(), 0);
        assertEquals(authoritative.y(), held.y(), 0);
        assertEquals(rendered.z(), held.z(), 0);
        assertEquals(rendered.yaw(), held.yaw(), 0);
        assertEquals(rendered.pitch(), held.pitch(), 0);
        assertEquals(rendered.headYaw(), held.headYaw(), 0);
        assertEquals(rendered.bodyYaw(), held.bodyYaw(), 0);
    }

    @Test
    public void petrifyKeepsTheRenderedFacingButStandsWhereTheServerCollides() {
        TestWorld world = new TestWorld();
        TestZombie live = new TestZombie(world);
        live.setEntityId(37);
        live.prevRotationPitch = -20;
        live.rotationPitch = 20;
        live.prevRotationYawHead = 170;
        live.rotationYawHead = -170;
        live.prevRenderYawOffset = -170;
        live.renderYawOffset = 170;
        StatuePose authoritative = new StatuePose(12.25, 64, -8.5, 35, -10, 42, 30);
        StatuePoseCache.capture(live, 12.4, 64.125, -8.7, 42, 0.25F);
        FrozenEntityState.Snapshot serverSnapshot = new FrozenEntityState.Snapshot(
            StatueMaterial.STONE,
            0,
            0,
            0,
            authoritative);

        FrozenEntityState.Snapshot visualSnapshot = StatuePoseCache.applyFrozenState(live, serverSnapshot);
        FrozenEntityState.applyClient(live, visualSnapshot);

        assertEquals(StatueMaterial.STONE, visualSnapshot.material());
        assertEquals(12.25, live.posX, 0);
        assertEquals(64, live.posY, 0);
        assertEquals(-8.5, live.posZ, 0);
        double[] glide = StatuePoseCache.glideOffset(live);
        assertNotNull(glide);
        // Drawn from the rendered frame back towards the entity, shrinking as the glide runs
        assertTrue(glide[0] > 0 && glide[0] <= 0.15 + 1e-9);
        assertTrue(glide[1] < 0 && glide[1] >= -0.2 - 1e-9);
        assertEquals(glide[0] / 0.15, glide[1] / -0.2, 1e-6);
        assertEquals(42, live.rotationYaw, 0);
        assertEquals(-10, live.rotationPitch, 0);
        assertEquals(175, live.rotationYawHead, 0);
        assertEquals(-175, live.renderYawOffset, 0);
    }

    @Test
    public void thawReleasesTheSameLiveEntityFromItsHeldVisualRotation() {
        TestWorld world = new TestWorld();
        TestZombie live = new TestZombie(world);
        live.setEntityId(38);
        StatuePose authoritative = new StatuePose(12.25, 64, -8.5, 35, -10, 42, 30);
        StatuePoseCache.capture(live, 12.4, 64.125, -8.7, 175, 0.25F);
        FrozenEntityState.Snapshot held = StatuePoseCache
            .applyFrozenState(live, new FrozenEntityState.Snapshot(StatueMaterial.ICE, 500, 2, 0, authoritative));
        FrozenEntityState.applyClient(live, held);
        live.rotationYaw = live.prevRotationYaw = -35;

        FrozenEntityState.Snapshot thawed = StatuePoseCache.applyFrozenState(live, FrozenEntityState.Snapshot.THAWED);

        assertSame(FrozenEntityState.Snapshot.THAWED, thawed);
        assertEquals(held.yaw(), live.rotationYaw, 0);
        assertEquals(held.yaw(), live.prevRotationYaw, 0);
        assertEquals(held.headYaw(), live.rotationYawHead, 0);
        assertEquals(held.bodyYaw(), live.renderYawOffset, 0);
        assertEquals(2, live.clearCalls);
    }

    @Test
    public void glideEasesOutToNothing() {
        assertEquals(1, StatuePoseCache.glideRemaining(0), 0);
        assertEquals(0.25, StatuePoseCache.glideRemaining(StatuePoseCache.GLIDE_NANOS / 2), 1e-9);
        assertEquals(0, StatuePoseCache.glideRemaining(StatuePoseCache.GLIDE_NANOS), 0);
    }

    @Test
    public void driftingStatueKeepsItsVisualFacingButAcceptsAuthoritativeHeight() {
        TestWorld world = new TestWorld();
        TestZombie mob = new TestZombie(world);
        StatuePose first = new StatuePose(0, 64, 0, 35, -10, 42, 30);
        StatuePose held = StatuePoseCache.hold(mob, first);
        StatuePose drift = StatuePoseCache.hold(mob, new StatuePose(0, 64.05, 0, 90, 30, 100, 110));
        assertEquals(64.05, drift.y(), 0);
        assertEquals(held.yaw(), drift.yaw(), 0);
        assertEquals(held.headYaw(), drift.headYaw(), 0);
        assertEquals(held.bodyYaw(), drift.bodyYaw(), 0);
    }

    @Test
    public void statueAnimationPartialIsHeldForBipedsCreepersHorsesAndChickensButNotTheirPosition() {
        TestWorld world = new TestWorld();
        for (StatueMaterial material : new StatueMaterial[] { StatueMaterial.ICE, StatueMaterial.STONE }) {
            for (net.minecraft.entity.EntityLivingBase mob : new net.minecraft.entity.EntityLivingBase[] {
                new net.minecraft.entity.monster.EntitySkeleton(world),
                new net.minecraft.entity.monster.EntityCreeper(world),
                new net.minecraft.entity.passive.EntityHorse(world),
                new net.minecraft.entity.passive.EntityChicken(world) }) {
                mob.setPosition(0, 70, 0);
                mob.limbSwing = 7;
                mob.prevLimbSwingAmount = .2F;
                mob.limbSwingAmount = .8F;
                StatuePoseCache.capture(mob, 0, 70, 0, 0, .35F);
                FrozenEntityState
                    .applyClient(mob, new FrozenEntityState.Snapshot(material, 1000, 3, 0, StatuePose.capture(mob)));
                for (float frame : new float[] { 0, .4F, .99F, .1F }) {
                    assertEquals(.35F, StatuePoseCache.animationPartial(mob, frame), 0);
                }
                StatuePoseCache.hold(mob, new StatuePose(0, 65, 0, 0, 0, 0, 0));
                assertEquals(.35F, StatuePoseCache.animationPartial(mob, .8F), 0);
                FrozenEntityState.applyClient(mob, FrozenEntityState.Snapshot.THAWED);
                StatuePoseCache.release(mob);
                assertEquals(.8F, StatuePoseCache.animationPartial(mob, .8F), 0);
            }
        }
    }

    private static final class TestZombie extends EntityZombie implements FrozenEntityInterpolationAccess {

        private int clearCalls;

        private TestZombie(World world) {
            super(world);
        }

        @Override
        public int uraltezauber$getPendingInterpolationSteps() {
            return 3;
        }

        @Override
        public double uraltezauber$getPendingX() {
            return 0;
        }

        @Override
        public double uraltezauber$getPendingY() {
            return 0;
        }

        @Override
        public double uraltezauber$getPendingZ() {
            return 0;
        }

        @Override
        public double uraltezauber$getPendingYaw() {
            return 0;
        }

        @Override
        public double uraltezauber$getPendingPitch() {
            return 0;
        }

        @Override
        public void uraltezauber$clearPendingInterpolation(double x, double y, double z, float yaw, float pitch) {
            clearCalls++;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "statue-pose-cache-test",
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
