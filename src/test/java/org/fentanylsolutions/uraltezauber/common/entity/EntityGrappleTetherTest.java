package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class EntityGrappleTetherTest {

    @Test
    public void growthAndLockedEndpointRoundTripWithoutPersistentChannel() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = new EntityPig(world);
        var direction = Vec3.createVectorHelper(0, 0, 1);
        var origin = SpellCastOrigin.position(world, 2, 64, 3, 0, 0, 1, OwnerIdentity.of(owner));
        var definition = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
            .load(new File("build/no-grapple-overrides"))
            .require(SpellIds.GRAPPLE);
        var context = new ContinuousSpellCastContext(
            origin,
            ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()),
            SpellCastSource.COMMAND,
            0);
        var tether = new EntityGrappleTether(world);
        tether.configure(context, new SpellRayTrace(Vec3.createVectorHelper(2, 64, 3), direction, null, 20));
        assertEquals(3.5, tether.extendedLength(0), 0);
        assertFalse(tether.isAttached());
        assertEquals(23, tether.endpoint(0).zCoord, 0);
        var buffer = Unpooled.buffer();
        tether.writeSpawnData(buffer);
        var copy = new EntityGrappleTether(world);
        // Position comes from the vanilla spawn header, not the mod's additional payload.
        copy.setPosition(tether.posX, tether.posY, tether.posZ);
        copy.readSpawnData(buffer);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
        assertEquals(owner.getUniqueID(), copy.getSpellOwnerId());
        assertEquals(tether.endpoint(0).zCoord, copy.endpoint(0).zCoord, 0);
        world.setTotalWorldTime(110);
        assertEquals(20, copy.extendedLength(0), 0);
        assertFalse(tether.writeToNBTOptional(new NBTTagCompound()));
    }

    @Test
    public void pullingUsesDampedVelocityAndCancelsUpwardFallDamage() {
        var pig = new EntityPig(new SpellTestWorld());
        pig.fallDistance = 8;
        var from = Vec3.createVectorHelper(0, 0, 0);
        var to = Vec3.createVectorHelper(0, 10, 0);
        EntityGrappleTether.pull(pig, from, to, 1);
        assertEquals(.3, pig.motionY, 1e-9);
        assertEquals(0, pig.fallDistance, 0);
        EntityGrappleTether.pull(pig, from, to, 1);
        assertEquals(.51, pig.motionY, 1e-9);
        assertTrue(pig.velocityChanged);
    }

    @Test
    public void invalidProfilesCannotCreateUnboundedTethers() {
        assertTrue(EntityGrappleTether.supported(20, 3.5, 1));
        assertFalse(EntityGrappleTether.supported(Double.NaN, 3.5, 1));
        assertFalse(EntityGrappleTether.supported(20, 0, 1));
        assertFalse(EntityGrappleTether.supported(20, 3.5, 10));
    }
}
