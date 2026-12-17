package industries.angelic.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.block.Block;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.junit.Test;

import industries.angelic.uraltezauber.config.GameplayConfig;
import industries.angelic.uraltezauber.testutil.BlockSpellTestWorld;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

public class VanillaFireballReplacementTest {

    @Test
    public void summonedBlazeFireballsAreNotReplacedAgain() {
        assertTrue(VanillaFireballReplacement.shouldReplace(new EntitySmallFireball(null)));
        assertFalse(VanillaFireballReplacement.shouldReplace(new EntityBlazeMinionFireball(null)));
    }

    @Test
    public void smallReplacementCopiesShooterAndConvertsAccelerationToVelocity() {
        EntityZombie shooter = new EntityZombie((World) null);
        EntitySmallFireball vanilla = new EntitySmallFireball(null);
        vanilla.shootingEntity = shooter;
        vanilla.setPosition(1, 2, 3);
        vanilla.accelerationX = 0.1;
        vanilla.accelerationY = -0.05;
        vanilla.accelerationZ = 0.025;

        EntityMagicFireball replacement = VanillaFireballReplacement.fromVanilla(vanilla);

        assertEquals(shooter.getUniqueID(), replacement.getSpellOwnerId());
        assertEquals(1, replacement.posX, 0);
        assertEquals(2, replacement.posY, 0);
        assertEquals(3, replacement.posZ, 0);
        assertEquals(1, replacement.motionX, 0);
        assertEquals(-0.5, replacement.motionY, 0);
        assertEquals(0.25, replacement.motionZ, 0);
        assertEquals(5, replacement.getSpellDamage(), 0);
        assertEquals(5, replacement.getBurnDuration());
        assertEquals(40, replacement.getLifetime());
    }

    @Test
    public void largeReplacementRetainsExplosionPowerWithoutDirectBurning() {
        EntityLargeFireball vanilla = new EntityLargeFireball(null);
        vanilla.field_92057_e = 4;
        vanilla.accelerationZ = 0.1;

        EntityLargeMagicFireball replacement = VanillaFireballReplacement.fromVanilla(vanilla);

        assertEquals(6, replacement.getSpellDamage(), 0);
        assertEquals(0, replacement.getBurnDuration());
        assertEquals(4, replacement.getExplosionPower(), 0);
        assertEquals(75, replacement.getLifetime());
        assertEquals(1, replacement.motionZ, 0);
        assertNull(replacement.getSpellOwnerEntity());
    }

    @Test
    public void dispensedFireballResumesAtFirstStepAfterAnOvershoot() {
        EntityMagicFireball shot = launch(false);
        // A mod can advance the position many steps between updates without changing velocity.
        shot.posX += 20 * shot.motionX;
        shot.posZ += 20 * shot.motionZ;
        tick(shot);
        assertEquals(10 + 0.6 * 1.99, shot.posX, 1e-6);
        assertEquals(30 - 0.8 * 1.99, shot.posZ, 1e-6);

        shot.setPosition(40, 64, -10);
        tick(shot);
        assertTrue(shot.posX > 40);
    }

    @Test
    public void otherMovementIsPreserved() {
        EntityMagicFireball mobShot = launch(true);
        mobShot.setPosition(22, 64, 14);
        tick(mobShot);
        assertTrue(mobShot.posX > 22);

        EntityMagicFireball offCourse = launch(false);
        offCourse.setPosition(22, 65, 14);
        tick(offCourse);
        assertTrue(offCourse.posX > 22);

        EntityMagicFireball redirected = launch(false);
        redirected.setPosition(22, 64, 14);
        redirected.motionX = -1;
        tick(redirected);
        assertEquals(21, redirected.posX, 1e-6);
    }

    private static EntityMagicFireball launch(boolean withShooter) {
        var world = new SpellTestWorld() {

            @Override
            protected boolean chunkExists(int x, int z) {
                return false;
            }

            @Override
            public Block getBlock(int x, int y, int z) {
                return BlockSpellTestWorld.AIR;
            }

            @Override
            public MovingObjectPosition rayTraceBlocks(Vec3 start, Vec3 end) {
                return null;
            }
        };
        var vanilla = new EntitySmallFireball(world, 10, 64, 30, 3, 0, -4);
        if (withShooter) vanilla.shootingEntity = new EntityZombie(world);
        EntityMagicFireball shot = VanillaFireballReplacement.fromVanilla(vanilla);
        tick(shot);
        assertFalse("Fireball should still be in flight", shot.isDead);
        assertEquals(10.6, shot.posX, 1e-6);
        assertEquals(29.2, shot.posZ, 1e-6);
        return shot;
    }

    private static void tick(EntityMagicFireball shot) {
        // The chunk-free test world has no Forge fluid registry.
        String[] fluids = GameplayConfig.fireballReactionFluids;
        try {
            GameplayConfig.fireballReactionFluids = new String[0];
            shot.ticksExisted++;
            shot.onUpdate();
        } finally {
            GameplayConfig.fireballReactionFluids = fluids;
        }
    }
}
