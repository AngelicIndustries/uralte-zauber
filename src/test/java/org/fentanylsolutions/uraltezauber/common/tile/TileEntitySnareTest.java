package org.fentanylsolutions.uraltezauber.common.tile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.junit.Test;

public class TileEntitySnareTest {

    static {
        TileEntity.addMapping(TileEntitySnare.class, "uraltezauber_test:snare");
    }

    @Test
    public void persistsOwnerAndResolvedCastValues() {
        EntityZombie caster = new EntityZombie((World) null);
        TileEntitySnare original = new TileEntitySnare();
        original.initialize(caster, 7.5F, 125, 3);
        NBTTagCompound compound = new NBTTagCompound();
        original.writeToNBT(compound);

        TileEntitySnare loaded = new TileEntitySnare();
        loaded.readFromNBT(compound);

        assertTrue(loaded.isInitialized());
        assertEquals(
            caster.getUniqueID(),
            loaded.getOwner()
                .getId());
        assertEquals(7.5F, loaded.getDamage(), 0);
        assertEquals(125, loaded.getEffectDuration());
        assertEquals(3, loaded.getEffectStrength());
    }
}
