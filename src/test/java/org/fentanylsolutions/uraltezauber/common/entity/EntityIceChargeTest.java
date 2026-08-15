package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityIceChargeTest {

    private static final Block SOLID = new TestBlock(Material.rock);
    private static final Block AIR = new TestBlock(Material.air);

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityIceCharge original = charge(caster, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityIceCharge decoded = new EntityIceCharge(null);
        decoded.readSpawnData(buffer);

        assertProperties(caster, decoded, 2);
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityIceCharge original = charge(caster, 1.5F);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityIceCharge decoded = new EntityIceCharge(null);
        decoded.readEntityFromNBT(data);

        assertProperties(caster, decoded, 1.5F);
    }

    @Test
    public void surfaceSearchIsDoubleSidedAndPrefersTheLowerSurfaceOnTies() {
        assertEquals(Integer.valueOf(5), EntityIceCharge.nearestSurface(new TestWorld(4, 6), 0, 5, 0, 7));
        assertNull(EntityIceCharge.nearestSurface(new TestWorld(), 0, 5, 0, 7));
    }

    private static EntityIceCharge charge(EntityZombie caster, float blastMultiplier) {
        return new EntityIceCharge(null, caster, 15, 6, 4.5, 120, 2, 100, 1, 12, 9, 200, 0, blastMultiplier);
    }

    private static void assertProperties(EntityZombie caster, EntityIceCharge charge, float blastMultiplier) {
        assertEquals(caster.getUniqueID(), charge.getSpellOwnerId());
        assertEquals(blastMultiplier, charge.getBlastMultiplier(), 0);
        assertEquals(6, charge.getDamage(), 0);
        assertEquals(4.5, charge.getEffectRadius(), 0);
        assertEquals(120, charge.getDirectEffectDuration());
        assertEquals(2, charge.getDirectEffectStrength());
        assertEquals(100, charge.getSplashEffectDuration());
        assertEquals(1, charge.getSplashEffectStrength());
        assertEquals(12, charge.getIceShards());
        assertEquals(9, charge.getShardDamage(), 0);
        assertEquals(200, charge.getShardEffectDuration());
        assertEquals(0, charge.getShardEffectStrength());
    }

    private static final class TestWorld extends World {

        private final int[] solidY;

        private TestWorld(int... solidY) {
            super(
                null,
                "ice-charge-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
            this.solidY = solidY;
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return isSolid(y) ? SOLID : AIR;
        }

        @Override
        public boolean isAirBlock(int x, int y, int z) {
            return !isSolid(y);
        }

        @Override
        public boolean isSideSolid(int x, int y, int z, ForgeDirection side) {
            return isSolid(y);
        }

        @Override
        public boolean blockExists(int x, int y, int z) {
            return true;
        }

        private boolean isSolid(int y) {
            for (int solid : solidY) {
                if (y == solid) {
                    return true;
                }
            }
            return false;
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

    private static final class TestBlock extends Block {

        private TestBlock(Material material) {
            super(material);
        }
    }
}
