package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.protection.SpellProtectionProvider;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.GreaterFireballStats;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityLargeMagicFireballTest {

    private static final UUID DENIED_OWNER = UUID.fromString("a29616da-d0aa-42c6-a791-04ac9583c64e");

    static {
        SpellProtections.registerProvider(
            new ResourceLocation("uraltezauber", "large_fireball_test"),
            new SpellProtectionProvider() {

                @Override
                public boolean canDamage(OwnerIdentity owner, Entity target) {
                    return true;
                }

                @Override
                public boolean canEditBlock(OwnerIdentity owner, World world, int x, int y, int z) {
                    return !DENIED_OWNER.equals(owner.getId());
                }
            });
    }

    @Test
    public void spawnAndPersistentDataRetainGreaterFireballIdentityAndStats() {
        OwnerIdentity owner = OwnerIdentity.of(UUID.randomUUID());
        GreaterFireballStats stats = new GreaterFireballStats(20, 9, 5, 2, 1.25);
        EntityLargeMagicFireball original = new EntityLargeMagicFireball(null, owner, 1, 2, 3, stats);
        ByteBuf buffer = Unpooled.buffer();
        original.writeSpawnData(buffer);

        EntityLargeMagicFireball spawned = new EntityLargeMagicFireball(null);
        spawned.readSpawnData(buffer);
        assertResolvedState(spawned, owner);

        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);
        EntityLargeMagicFireball loaded = new EntityLargeMagicFireball(null);
        loaded.readEntityFromNBT(data);
        assertResolvedState(loaded, owner);
    }

    @Test
    public void explosionBlockSelectionChecksEveryPositionAgainstSpellProtections() {
        TestWorld world = new TestWorld();
        GreaterFireballStats stats = new GreaterFireballStats(20, 6, 5, 1, 1);
        EntityLargeMagicFireball denied = new EntityLargeMagicFireball(
            world,
            OwnerIdentity.of(DENIED_OWNER),
            0,
            0,
            0,
            stats);
        EntityLargeMagicFireball allowed = new EntityLargeMagicFireball(
            world,
            OwnerIdentity.of(UUID.randomUUID()),
            0,
            0,
            0,
            stats);
        Block block = Blocks.stone;

        assertFalse(denied.func_145774_a(null, world, 1, 2, 3, block, 1));
        assertTrue(allowed.func_145774_a(null, world, 1, 2, 3, block, 1));
    }

    private static void assertResolvedState(EntityLargeMagicFireball fireball, OwnerIdentity owner) {
        assertEquals(owner.getId(), fireball.getSpellOwnerId());
        assertTrue(fireball.isGreaterFireball());
        assertEquals(9, fireball.getSpellDamage(), 0);
        assertEquals(5, fireball.getBurnDuration());
        assertEquals(2, fireball.getExplosionPower(), 0);
        assertEquals(1.25F, fireball.getBlastMultiplier(), 0);
    }

    private static final class TestWorld extends World {

        @Override
        public boolean blockExists(int x, int y, int z) {
            return true;
        }

        @Override
        public net.minecraft.tileentity.TileEntity getTileEntity(int x, int y, int z) {
            return null;
        }

        private TestWorld() {
            super(
                null,
                "large-fireball-test",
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
