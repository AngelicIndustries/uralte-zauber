package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySpiritWolfTest {

    private static final UUID OWNER = UUID.fromString("ee78b17e-5680-498e-9f46-3fd55f565627");

    @Test
    public void potencyScalesOfficialAttackAndAmplifiedHealth() {
        EntitySpiritWolf wolf = new EntitySpiritWolf(null, OWNER, "Merlin", 1.5);

        assertEquals(OWNER, wolf.getSpellOwnerId());
        assertEquals(6, wolf.getSpellAttackDamage(), 0);
        assertEquals(35, wolf.getMaxHealth(), 0);
        assertEquals(35, wolf.getHealth(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerStatsAndDismissal() {
        EntitySpiritWolf original = new EntitySpiritWolf(null, OWNER, "Merlin", 2);
        original.getDataWatcher()
            .updateObject(21, Integer.valueOf(4));
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntitySpiritWolf decoded = new EntitySpiritWolf((World) null);
        decoded.readEntityFromNBT(data);

        assertEquals(OWNER, decoded.getSpellOwnerId());
        assertEquals(8, decoded.getSpellAttackDamage(), 0);
        assertEquals(50, decoded.getMaxHealth(), 0);
        assertEquals(4, decoded.getDispelTimer());
        assertEquals(0.6F, decoded.getOpacity(0), 0);
        assertEquals(0.55F, decoded.getOpacity(0.5F), 0);
        NBTTagCompound roundTrip = new NBTTagCompound();
        decoded.writeEntityToNBT(roundTrip);
        assertEquals("Merlin", roundTrip.getString("uralteZauberOwnerName"));
    }

    @Test
    public void spawnDataRetainsVisualAndAttributeState() {
        EntitySpiritWolf original = new EntitySpiritWolf(null, OWNER, "Merlin", 1.5);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySpiritWolf decoded = new EntitySpiritWolf((World) null);
        decoded.func_152115_b(OWNER.toString());
        decoded.readSpawnData(buffer);

        assertEquals(OWNER, decoded.getSpellOwnerId());
        assertEquals(6, decoded.getSpellAttackDamage(), 0);
        assertEquals(35, decoded.getMaxHealth(), 0);
        NBTTagCompound data = new NBTTagCompound();
        decoded.writeEntityToNBT(data);
        assertEquals("Merlin", data.getString("uralteZauberOwnerName"));
    }
}
