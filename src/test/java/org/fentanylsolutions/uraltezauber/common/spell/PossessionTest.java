package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class PossessionTest {

    @Test
    public void flightHasEqualAxesAndCanDescendAlongView() {
        assertEquals(1, PossessionMovement.flightDirection(1, 0, 0, 0, false).zCoord, 1e-6);
        assertEquals(1, PossessionMovement.flightDirection(0, 1, 0, 0, false).xCoord, 1e-6);
        assertEquals(1, PossessionMovement.flightDirection(0, 0, 0, 0, true).yCoord, 1e-6);
        assertEquals(-1, PossessionMovement.flightDirection(1, 0, 0, 90, false).yCoord, 1e-6);
        assertEquals(
            1,
            PossessionMovement.flightDirection(1, 1, 0, -45, true)
                .lengthVector(),
            1e-6);
    }

    @Test
    public void controllerDirectionsKeepNativeMobSpeedAndNormalizeDiagonals() {
        var mob = new EntityPig(new SpellTestWorld());
        mob.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed)
            .setBaseValue(.23);
        assertEquals(.23 * .98, PossessionMovement.inputScale(mob, 1, 0), 1e-6);
        assertEquals(.23 * .98, PossessionMovement.inputScale(mob, 1, 1) * Math.sqrt(2), 1e-6);
        mob.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        assertEquals(0, PossessionMovement.inputScale(mob, 1, 0), 0);
    }

    @Test
    public void nativeMobSpeedSetterCannotOverwritePlayerDirections() {
        var mob = new EntityPig(new SpellTestWorld());
        Possession.applyMovementInput(mob, 0, 0);
        assertEquals(0, mob.moveForward, 0);
        assertEquals(0, mob.moveStrafing, 0);
        Possession.applyMovementInput(mob, 0, 1);
        assertEquals(0, mob.moveForward, 0);
        assertEquals(1, mob.moveStrafing, 0);
        Possession.applyMovementInput(mob, -1, -1);
        assertEquals(-1, mob.moveForward, 0);
        assertEquals(-1, mob.moveStrafing, 0);
    }

    @Test
    public void ordinaryMobsDoNotGetInventedInventorySlots() {
        var pig = new EntityPig(new SpellTestWorld());
        var sword = new net.minecraft.item.ItemStack(
            new net.minecraft.item.ItemSword(net.minecraft.item.Item.ToolMaterial.IRON));
        pig.setCurrentItemOrArmor(0, sword);
        assertNull(PossessionInventory.storage(pig));
        assertSame(sword, pig.getHeldItem());
    }

    @Test
    public void cannotStealAnOccupiedMobOrControlADeadOne() {
        var world = new SpellTestWorld();
        var pig = new EntityPig(world);
        assertTrue(Possession.canPossess(pig));
        pig.riddenByEntity = new EntityPig(world);
        assertFalse(Possession.canPossess(pig));
        pig.riddenByEntity = null;
        pig.ridingEntity = new EntityPig(world);
        assertTrue(Possession.canPossess(pig)); // Taking control dismounts a seated mob; passengers still block it.
        pig.ridingEntity = null;
        pig.setHealth(0);
        assertFalse(Possession.canPossess(pig));
    }

    @Test
    public void damageSharingCannotKillControllerAndDoesNotShareHealing() {
        assertEquals(16, Possession.sharedHealth(20, 8, 1), 0);
        assertEquals(1, Possession.sharedHealth(3, 100, 1), 0);
        assertEquals(12, Possession.sharedHealth(12, -4, 1), 0);
    }

    @Test
    public void synchronizationIsWorldScopedRefreshableAndFailsSafeOnMissingEnd() {
        var world = new SpellTestWorld();
        var other = new SpellTestWorld();
        Possession.receive(world, 1, 2);
        assertEquals(2, Possession.clientBodyId(world, 1));
        assertEquals(-1, Possession.clientBodyId(other, 1));
        world.setTotalWorldTime(40);
        Possession.receive(world, 1, 2);
        world.setTotalWorldTime(80);
        assertEquals(2, Possession.clientBodyId(world, 1));
        world.setTotalWorldTime(86);
        assertEquals(-1, Possession.clientBodyId(world, 1));
        Possession.receive(world, 1, 2);
        Possession.receive(world, 1, -1);
        assertEquals(-1, Possession.clientBodyId(world, 1));
    }

    @Test
    public void shootingDownClearsWholeBodyNotJustItsHorizontalWidth() {
        var box = AxisAlignedBB.getBoundingBox(-.3, 64, -.3, .3, 66, .3);
        var eye = Vec3.createVectorHelper(0, 65.7, 0);
        assertEquals(1.7, PossessionAbilities.exitDistance(box, eye, Vec3.createVectorHelper(0, -1, 0)), 1e-5);
        assertEquals(.3, PossessionAbilities.exitDistance(box, eye, Vec3.createVectorHelper(0, 0, 1)), 1e-5);
        assertEquals(.3, PossessionAbilities.exitDistance(box, eye, Vec3.createVectorHelper(0, 1, 0)), 1e-5);
        var ghast = AxisAlignedBB.getBoundingBox(-2, 64, -2, 2, 68, 2)
            .expand(.85, 1.35, .85);
        var ghastEye = Vec3.createVectorHelper(0, 67.4, 0);
        var diagonal = Vec3.createVectorHelper(1, -1, 1)
            .normalize();
        double distance = PossessionAbilities.exitDistance(ghast, ghastEye, diagonal) + .05;
        var muzzle = ghastEye
            .addVector(diagonal.xCoord * distance, diagonal.yCoord * distance, diagonal.zCoord * distance);
        assertFalse(ghast.isVecInside(muzzle));
    }
}
