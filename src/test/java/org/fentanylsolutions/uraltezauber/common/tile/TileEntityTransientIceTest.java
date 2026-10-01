package org.fentanylsolutions.uraltezauber.common.tile;

import static org.junit.Assert.*;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import org.fentanylsolutions.uraltezauber.common.block.BlockTransientIce;
import org.junit.Test;

public class TileEntityTransientIceTest {

    static {
        TileEntity.addMapping(TileEntityTransientIce.class, "uraltezauber_test:transient_ice");
    }

    @Test
    public void ownerDamageAndExpiryRoundTripTogether() {
        var original = new TileEntityTransientIce();
        original.initializeAt(100, 600);
        var data = new NBTTagCompound();
        original.writeToNBT(data);
        var owner = UUID.randomUUID();
        data.setLong("ownerMost", owner.getMostSignificantBits());
        data.setLong("ownerLeast", owner.getLeastSignificantBits());
        data.setFloat("damage", 3);
        data.setInteger("effectDuration", 100);
        data.setInteger("effectStrength", 0);
        var copy = new TileEntityTransientIce();
        copy.readFromNBT(data);
        assertFalse(copy.isExpiredAt(699));
        assertTrue(copy.isExpiredAt(700));
        var saved = new NBTTagCompound();
        copy.writeToNBT(saved);
        assertEquals(owner.getMostSignificantBits(), saved.getLong("ownerMost"));
        assertEquals(owner.getLeastSignificantBits(), saved.getLong("ownerLeast"));
        assertEquals(3, saved.getFloat("damage"), 0);
        assertEquals(100, saved.getInteger("effectDuration"));
    }

    @Test
    public void slipperinessCannotFlipHighSpeedMovementOrPropagateNaN() {
        assertEquals(.111, BlockTransientIce.slip(.1), 1e-9);
        assertEquals(-.111, BlockTransientIce.slip(-.1), 1e-9);
        assertEquals(3, BlockTransientIce.slip(3), 0);
        assertEquals(0, BlockTransientIce.slip(Double.NaN), 0);
    }
}
