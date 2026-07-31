package org.fentanylsolutions.uraltezauber.api.spell.casting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

public class SpellCastOriginTest {

    @Test
    public void entityOriginUsesEyesLookVectorAndExplicitOwner() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        caster.setPosition(4, 12, -3);
        caster.rotationYaw = 0;
        caster.rotationPitch = 0;
        OwnerIdentity owner = OwnerIdentity.of(caster);

        SpellCastOrigin origin = SpellCastOrigin.entity(caster, owner);

        assertSame(world, origin.getWorld());
        assertSame(caster, origin.getCaster());
        assertSame(owner, origin.getOwner());
        assertTrue(origin.hasCaster());
        assertEquals(4, origin.getX(), 0);
        assertEquals(12 + caster.getEyeHeight(), origin.getY(), 0.0001);
        assertEquals(-3, origin.getZ(), 0);
        assertEquals(0, origin.getDirectionX(), 0.0001);
        assertEquals(0, origin.getDirectionY(), 0.0001);
        assertEquals(1, origin.getDirectionZ(), 0.0001);
        assertNull(origin.getCardinalDirection());
    }

    @Test
    public void positionalOriginNormalizesAimAndPreservesCardinalDirection() {
        TestWorld world = new TestWorld();
        OwnerIdentity owner = OwnerIdentity.of(new EntityZombie(world));

        SpellCastOrigin arbitrary = SpellCastOrigin.position(world, 1, 2, 3, 0, 0, 12, owner);
        SpellCastOrigin cardinal = SpellCastOrigin.position(world, 4, 5, 6, ForgeDirection.WEST, owner);
        SpellCastOrigin dispenser = SpellCastOrigin.dispenser(world, 10, 20, 30, ForgeDirection.EAST, owner);

        assertFalse(arbitrary.hasCaster());
        assertNull(arbitrary.getCaster());
        assertEquals(1, arbitrary.getDirectionZ(), 0);
        assertNull(arbitrary.getCardinalDirection());
        assertEquals(-1, cardinal.getDirectionX(), 0);
        assertEquals(ForgeDirection.WEST, cardinal.getCardinalDirection());
        assertEquals(11.2, dispenser.getX(), 0.0001);
        assertEquals(20.375, dispenser.getY(), 0.0001);
        assertEquals(30.5, dispenser.getZ(), 0.0001);
    }

    @Test
    public void rejectsClientWorldAndInvalidDirections() {
        TestWorld clientWorld = new TestWorld();
        clientWorld.isRemote = true;
        TestWorld serverWorld = new TestWorld();
        OwnerIdentity owner = OwnerIdentity.of(new EntityZombie(serverWorld));

        assertThrows(
            IllegalArgumentException.class,
            () -> SpellCastOrigin.position(clientWorld, 0, 0, 0, ForgeDirection.UP, owner));
        assertThrows(
            IllegalArgumentException.class,
            () -> SpellCastOrigin.position(serverWorld, 0, 0, 0, ForgeDirection.UNKNOWN, owner));
        assertThrows(
            IllegalArgumentException.class,
            () -> SpellCastOrigin.position(serverWorld, 0, 0, 0, 0, 0, 0, owner));
        assertThrows(
            IllegalArgumentException.class,
            () -> SpellCastOrigin.position(serverWorld, Double.NaN, 0, 0, ForgeDirection.UP, owner));
    }

    @Test
    public void behaviorsRemainEntityOnlyUnlessTheyOptIn() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        OwnerIdentity owner = OwnerIdentity.of(caster);
        SpellCastOrigin entity = SpellCastOrigin.entity(caster, owner);
        SpellCastOrigin position = SpellCastOrigin.position(world, 0, 0, 0, ForgeDirection.NORTH, owner);
        SpellBehavior legacy = context -> true;
        SpellBehavior positional = new SpellBehavior() {

            @Override
            public boolean supportsOrigin(SpellCastOrigin origin) {
                return true;
            }

            @Override
            public boolean cast(SpellCastContext context) {
                return true;
            }
        };

        assertTrue(legacy.supportsOrigin(entity));
        assertFalse(legacy.supportsOrigin(position));
        assertTrue(legacy.supportsCast(entity, SpellCastSource.NPC));
        assertFalse(legacy.supportsCast(position, SpellCastSource.DISPENSER));
        assertTrue(positional.supportsOrigin(position));
        assertTrue(positional.supportsCast(position, SpellCastSource.DISPENSER));
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "spell-cast-origin-test",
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
