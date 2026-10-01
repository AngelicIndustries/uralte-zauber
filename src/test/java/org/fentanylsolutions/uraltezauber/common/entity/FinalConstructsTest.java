package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.BlockSpellTestWorld;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class FinalConstructsTest {

    @Test
    public void portalCreatesOwnedCyclableMinionsAndPersistsCadence() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = new EntityPig(world);
        var portal = new EntityZombiePortal(world);
        portal.initialize(OwnerIdentity.of(owner), 2, 72, 3, 500, 4, 2, 0);
        portal.configure(20, 600);
        var minion = portal.createMinion();
        assertEquals(owner.getUniqueID(), minion.getSpellOwnerId());
        assertEquals(SpellIds.ZOMBIE_APOCALYPSE, minion.getSummoningSpellId());
        assertEquals(600, minion.getRemainingLifetimeTicks());
        assertEquals(30, minion.hurtResistantTime);
        assertEquals(72, minion.boundingBox.maxY, .0001);
        var bytes = Unpooled.buffer();
        minion.writeSpawnData(bytes);
        var client = new EntityZombieMinion(world);
        client.readSpawnData(bytes);
        assertEquals(SpellIds.ZOMBIE_APOCALYPSE, client.getSummoningSpellId());
        var tag = new NBTTagCompound();
        portal.writeEntityToNBT(tag);
        assertEquals(20, tag.getInteger("interval"));
        assertEquals(600, tag.getInteger("minionLifetime"));
        var loaded = new EntityZombiePortal(world);
        loaded.readEntityFromNBT(tag);
        world.setTotalWorldTime(200);
        assertEquals(400, loaded.remaining(0), 0);
    }

    @Test
    public void boulderIsSolidAndSavedWithMotionAndSmashBudget() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var rock = new EntitySpellBoulder(world);
        var owner = OwnerIdentity.of(new EntityPig(world));
        rock.initialize(owner, 0, 65.6, 0, 200, 1.1875, 10, 0);
        rock.configure(.33, 0, 1);
        assertFalse(rock.noClip);
        assertSame(rock.boundingBox, rock.getBoundingBox());
        assertEquals(2.375, rock.width, 0);
        var tag = new NBTTagCompound();
        rock.writeEntityToNBT(tag);
        assertEquals(.33, tag.getDouble("forwardX"), 0);
        assertEquals(5, tag.getInteger("hits"));
        var loaded = new EntitySpellBoulder(world);
        loaded.readEntityFromNBT(tag);
        assertEquals(owner.getId(), loaded.getSpellOwnerId());
        assertEquals(5, loaded.hitsRemaining());
        var buffer = Unpooled.buffer();
        rock.writeSpawnData(buffer);
        var client = new EntitySpellBoulder(world);
        client.readSpawnData(buffer);
        assertEquals(2.375, client.width, 0);
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    public void crushingRequiresFullyUnderneathNotMerelyAdjacent() {
        var rock = AxisAlignedBB.getBoundingBox(-1, 65, -1, 1, 67, 1);
        assertTrue(EntitySpellBoulder.crushes(rock, AxisAlignedBB.getBoundingBox(-.3, 64, -.3, .3, 65.5, .3)));
        assertFalse(EntitySpellBoulder.crushes(rock, AxisAlignedBB.getBoundingBox(.8, 64, 0, 1.4, 66, .6)));
        assertFalse(EntitySpellBoulder.crushes(rock, AxisAlignedBB.getBoundingBox(-.3, 65, -.3, .3, 67, .3)));
    }

    @Test
    public void tileEntitiesCannotBeCrushedIntoLostInventories() {
        var world = new BlockSpellTestWorld();
        var rock = new EntitySpellBoulder(world);
        rock.initialize(OwnerIdentity.of(new EntityPig(world)), 0, 64, 0, 200, 1.1875, 10, 0);
        var machine = new net.minecraft.block.Block(net.minecraft.block.material.Material.wood) {

            @Override
            public boolean hasTileEntity(int meta) {
                return true;
            }
        };
        world.setBlock(0, 64, 0, machine, 0, 2);
        assertTrue(rock.smash(AxisAlignedBB.getBoundingBox(0, 64, 0, 1, 65, 1), true));
        assertTrue(rock.isDead);
        assertSame(machine, world.getBlock(0, 64, 0));
    }
}
