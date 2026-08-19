package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySpiritHorseTest {

    private static final UUID OWNER = UUID.fromString("ee78b17e-5680-498e-9f46-3fd55f565627");

    @Test
    public void potencyScalesOfficialSpeedAndQuarterStrengthJump() {
        EntitySpiritHorse horse = new EntitySpiritHorse(new TestWorld(), OWNER, "Merlin", 1.5);

        assertEquals(OWNER, horse.getSpellOwnerId());
        assertTrue(horse.isTame());
        assertTrue(horse.isHorseSaddled());
        assertEquals(0.22499999403953552 * 1.5, horse.getSpellMovementSpeed(), 0);
        assertEquals(0.7 * 1.125, horse.getSpellJumpStrength(), 0);
        assertEquals(24, horse.getMaxHealth(), 0);
        assertEquals(24, horse.getHealth(), 0);
    }

    @Test
    public void spectralHorseNeverEntersTheVanillaGrazingState() {
        EntitySpiritHorse horse = new EntitySpiritHorse(new TestWorld(), OWNER, "Merlin", 1);

        horse.setEatingHaystack(true);

        assertFalse(horse.isEatingHaystack());
    }

    @Test
    public void persistentDataRetainsOwnerStatsAndDismissal() {
        EntitySpiritHorse original = new EntitySpiritHorse(new TestWorld(), OWNER, "Merlin", 2);
        original.getDataWatcher()
            .updateObject(23, Integer.valueOf(4));
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntitySpiritHorse decoded = new EntitySpiritHorse(new TestWorld());
        decoded.readEntityFromNBT(data);

        assertEquals(OWNER, decoded.getSpellOwnerId());
        assertEquals(0.22499999403953552 * 2, decoded.getSpellMovementSpeed(), 0);
        assertEquals(0.7 * 1.25, decoded.getSpellJumpStrength(), 0);
        assertEquals(4, decoded.getDispelTimer());
        assertEquals(0.6F, decoded.getOpacity(0), 0);
        assertEquals(0.55F, decoded.getOpacity(0.5F), 0);
        NBTTagCompound roundTrip = new NBTTagCompound();
        decoded.writeEntityToNBT(roundTrip);
        assertEquals("Merlin", roundTrip.getString("uralteZauberOwnerName"));
    }

    @Test
    public void spawnDataRetainsVisualAndAttributeState() {
        EntitySpiritHorse original = new EntitySpiritHorse(new TestWorld(), OWNER, "Merlin", 1.5);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySpiritHorse decoded = new EntitySpiritHorse(new TestWorld());
        decoded.func_152120_b(OWNER.toString());
        decoded.readSpawnData(buffer);

        assertEquals(OWNER, decoded.getSpellOwnerId());
        assertEquals(0.22499999403953552 * 1.5, decoded.getSpellMovementSpeed(), 0);
        assertEquals(0.7 * 1.125, decoded.getSpellJumpStrength(), 0);
        NBTTagCompound data = new NBTTagCompound();
        decoded.writeEntityToNBT(data);
        assertEquals("Merlin", data.getString("uralteZauberOwnerName"));
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "spirit-horse-test",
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
