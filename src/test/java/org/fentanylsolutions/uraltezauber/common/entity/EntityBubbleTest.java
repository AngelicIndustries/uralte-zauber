package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityBubbleTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeAndRidingShape() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie captive = new EntityZombie((World) null);
        captive.width = 4;
        captive.height = 4.5F;
        EntityBubble original = new EntityBubble(null, OwnerIdentity.of(owner), 200, captive);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityBubble decoded = new EntityBubble(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(200, decoded.getLifetime());
        assertEquals(4, decoded.getVisualWidth(), 0.0001);
        assertEquals(4.5, decoded.getVisualHeight(), 0.0001);
        assertEquals(0.6, decoded.width, 0.0001);
        assertEquals(1.8, decoded.height, 0.0001);
        assertEquals(0.1, decoded.getMountedYOffset(), 0);
        assertFalse(decoded.shouldRiderSit());
        assertFalse(decoded.isWandDispellable());
        assertTrue(decoded.ignoreFrustumCheck);
    }

    @Test
    public void persistentDataRetainsOwnerAndLifetime() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie captive = new EntityZombie((World) null);
        captive.width = 1.75F;
        captive.height = 2.25F;
        EntityBubble original = new EntityBubble(null, OwnerIdentity.of(owner), 320, captive);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityBubble decoded = new EntityBubble(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(320, decoded.getLifetime());
        assertEquals(1.75, decoded.getVisualWidth(), 0.0001);
        assertEquals(2.25, decoded.getVisualHeight(), 0.0001);
    }

    @Test
    public void poppingImmediatelyReleasesTheRider() {
        EntityBubble bubble = new EntityBubble(null);
        EntityZombie rider = new EntityZombie((World) null);
        rider.mountEntity(bubble);

        bubble.pop();

        assertTrue(bubble.isDead);
        assertNull(bubble.riddenByEntity);
        assertNull(rider.ridingEntity);
    }

    @Test
    public void visualCenterUsesTheCaptivesActualBoundingBox() {
        EntityBubble bubble = new EntityBubble(null);
        bubble.setPosition(0, 10, 0);
        EntityZombie rider = new EntityZombie((World) null);
        rider.mountEntity(bubble);
        rider.boundingBox.setBounds(-1, 10.6, -1, 1, 13.4, 1);

        assertEquals(2, bubble.getVisualCenterYOffset(), 0.0001);
    }

    @Test
    public void vanillaGhastUsesItsRenderedModelRatherThanItsHitbox() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityGhast ghast = new EntityGhast((World) null);
        EntityBubble original = new EntityBubble(null, OwnerIdentity.of(owner), 200, ghast);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityBubble decoded = new EntityBubble(null);
        decoded.readSpawnData(buffer);

        assertEquals(5.5, decoded.getVisualWidth(), 0.0001);
        assertEquals(8.5, decoded.getVisualHeight(), 0.0001);
        assertEquals(0.4, decoded.getVisualCenterYOffset(), 0.0001);
    }

    @Test
    public void vanillaPigCorrectsItsRenderedCenter() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityPig pig = new EntityPig((World) null);
        EntityBubble original = new EntityBubble(null, OwnerIdentity.of(owner), 200, pig);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityBubble decoded = new EntityBubble(null);
        decoded.readSpawnData(buffer);

        assertEquals(0.9, decoded.getVisualWidth(), 0.0001);
        assertEquals(0.9, decoded.getVisualHeight(), 0.0001);
        assertEquals(0.7, decoded.getVisualCenterYOffset(), 0.0001);
    }

    @Test
    public void entrapmentSpawnDataRetainsDarkOrbDamageState() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie captive = new EntityZombie((World) null);
        EntityBubble original = new EntityBubble(null, OwnerIdentity.of(owner), 200, captive, 17, 2.5F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityBubble decoded = new EntityBubble(null);
        decoded.readSpawnData(buffer);

        assertTrue(decoded.isDarkOrb());
        assertFalse(decoded.burstsWhenCaptiveIsAttacked());
        assertEquals(17, decoded.getDamageInterval());
        assertEquals(2.5, decoded.getDamageMultiplier(), 0.0001);
    }

    @Test
    public void entrapmentPersistentDataRetainsDarkOrbDamageState() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie captive = new EntityZombie((World) null);
        EntityBubble original = new EntityBubble(null, OwnerIdentity.of(owner), 240, captive, 30, 0.75F);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityBubble decoded = new EntityBubble(null);
        decoded.readEntityFromNBT(data);

        assertTrue(decoded.isDarkOrb());
        assertEquals(30, decoded.getDamageInterval());
        assertEquals(0.75, decoded.getDamageMultiplier(), 0.0001);
    }

    @Test
    public void entrapmentUsesTheCaptiveCenterInsteadOfOrdinaryBubbleShapeCorrections() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityGhast captive = new EntityGhast((World) null);
        EntityBubble bubble = new EntityBubble(null, OwnerIdentity.of(owner), 200, captive, 30, 1);

        assertEquals(captive.height / 2, bubble.getVisualCenterYOffset(), 0.0001);
        captive.mountEntity(bubble);

        assertEquals(captive.height / 2, bubble.getVisualCenterYOffset(), 0.0001);
    }

    @Test
    public void ordinaryBubbleDefaultsRemainBackwardCompatible() {
        EntityBubble bubble = new EntityBubble(null);

        assertFalse(bubble.isDarkOrb());
        assertTrue(bubble.burstsWhenCaptiveIsAttacked());
        assertEquals(30, bubble.getDamageInterval());
        assertEquals(1, bubble.getDamageMultiplier(), 0.0001);
    }

    @Test
    public void entrapmentDamageUsesTheConfiguredCaptiveAgeCadence() {
        assertTrue(EntityBubble.isDamageTick(0, 30));
        assertTrue(EntityBubble.isDamageTick(30, 30));
        assertTrue(EntityBubble.isDamageTick(60, 30));
        assertFalse(EntityBubble.isDamageTick(29, 30));
        assertFalse(EntityBubble.isDamageTick(31, 30));
    }

    @Test
    public void rejectsInvalidEntrapmentDamageState() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie captive = new EntityZombie((World) null);

        assertThrows(
            IllegalArgumentException.class,
            () -> new EntityBubble(null, OwnerIdentity.of(owner), 200, captive, 0, 1));
        assertThrows(
            IllegalArgumentException.class,
            () -> new EntityBubble(null, OwnerIdentity.of(owner), 200, captive, 30, Float.NaN));
    }
}
