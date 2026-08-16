package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.PotionFrost;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityIceSpikeTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeFacingAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityIceSpike original = new EntityIceSpike(
            null,
            OwnerIdentity.of(owner),
            41,
            ForgeDirection.WEST,
            7.5F,
            140,
            2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityIceSpike decoded = new EntityIceSpike(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(41, decoded.getLifetime());
        assertEquals(ForgeDirection.WEST, decoded.getFacing());
        assertEquals(7.5, decoded.getDamage(), 0);
        assertEquals(140, decoded.getEffectDuration());
        assertEquals(2, decoded.getEffectStrength());
    }

    @Test
    public void persistentDataRetainsFacingAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityIceSpike original = new EntityIceSpike(null, OwnerIdentity.of(owner), 36, ForgeDirection.DOWN, 4, 80, 1);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityIceSpike decoded = new EntityIceSpike(null);
        decoded.readEntityFromNBT(data);

        assertEquals(36, decoded.getLifetime());
        assertEquals(ForgeDirection.DOWN, decoded.getFacing());
        assertEquals(4, decoded.getDamage(), 0);
        assertEquals(80, decoded.getEffectDuration());
        assertEquals(1, decoded.getEffectStrength());
    }

    @Test
    public void staggeredMotionMatchesOfficialExtensionPauseAndRetraction() {
        assertEquals(0, EntityIceSpike.extensionOffsetForCompletedUpdates(3, 30), 0);
        assertEquals(0.25, EntityIceSpike.extensionOffsetForCompletedUpdates(4, 30), 0);
        assertEquals(0.75, EntityIceSpike.extensionOffsetForCompletedUpdates(6, 30), 0);
        assertEquals(0.75, EntityIceSpike.extensionOffsetForCompletedUpdates(16, 30), 0);
        assertEquals(0.74, EntityIceSpike.extensionOffsetForCompletedUpdates(17, 30), 0.000001);
        assertEquals(-0.45, EntityIceSpike.extensionOffsetForCompletedUpdates(31, 30), 0.000001);
    }

    @Test
    public void collisionGeometryExtendsAlongTheSelectedSurfaceNormal() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityIceSpike up = new EntityIceSpike(null, OwnerIdentity.of(owner), 40, ForgeDirection.UP, 5, 100, 0);
        up.setPosition(3, 7, 11);
        up.readSpawnData(spawnData(owner, ForgeDirection.UP));
        assertEquals(7, up.boundingBox.minY, 0);
        assertEquals(8, up.boundingBox.maxY, 0);
        assertEquals(2.75, up.boundingBox.minX, 0);
        assertEquals(3.25, up.boundingBox.maxX, 0);

        EntityIceSpike west = new EntityIceSpike(null, OwnerIdentity.of(owner), 40, ForgeDirection.WEST, 5, 100, 0);
        west.setPosition(3, 7, 11);
        west.readSpawnData(spawnData(owner, ForgeDirection.WEST));
        assertEquals(2, west.boundingBox.minX, 0);
        assertEquals(3, west.boundingBox.maxX, 0);
        assertEquals(6.75, west.boundingBox.minY, 0);
        assertEquals(7.25, west.boundingBox.maxY, 0);
    }

    @Test
    public void successfulDamageAppliesFrostButImmunityPreventsBoth() throws Exception {
        int frostId = firstAvailablePotionId();
        PotionFrost previous = ModPotions.frost;
        try {
            java.lang.reflect.Constructor<PotionFrost> constructor = PotionFrost.class
                .getDeclaredConstructor(int.class, double.class);
            constructor.setAccessible(true);
            ModPotions.frost = constructor.newInstance(frostId, 0.5);
            TestWorld world = new TestWorld();
            EntityZombie owner = new EntityZombie(world);
            EntityIceSpike spike = new EntityIceSpike(world, OwnerIdentity.of(owner), 40, ForgeDirection.UP, 5, 100, 0);
            RecordingZombie target = new RecordingZombie(world);

            assertTrue(spike.affectTarget(target));
            assertEquals(5, target.lastDamage, 0);
            PotionEffect frost = target.getActivePotionEffect(ModPotions.frost);
            assertNotNull(frost);
            assertEquals(100, frost.getDuration());
            assertEquals(0, frost.getAmplifier());
            assertFalse(spike.affectTarget(new EntitySnowman(world)));
            assertFalse(spike.affectTarget(owner));
        } finally {
            ModPotions.frost = previous;
            Potion.potionTypes[frostId] = null;
        }
    }

    private static int firstAvailablePotionId() {
        for (int id = 24; id < Potion.potionTypes.length; id++) {
            if (Potion.potionTypes[id] == null) {
                return id;
            }
        }
        throw new AssertionError("No free potion ID for test");
    }

    private static ByteBuf spawnData(EntityZombie owner, ForgeDirection facing) {
        EntityIceSpike source = new EntityIceSpike(null, OwnerIdentity.of(owner), 40, facing, 5, 100, 0);
        ByteBuf buffer = Unpooled.buffer();
        source.writeSpawnData(buffer);
        return buffer;
    }

    private static final class RecordingZombie extends EntityZombie {

        private float lastDamage;

        private RecordingZombie(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            lastDamage = amount;
            return true;
        }

        @Override
        protected void onNewPotionEffect(PotionEffect effect) {}
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "ice-spike-entity-test",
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
