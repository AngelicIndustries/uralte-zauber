package org.fentanylsolutions.uraltezauber.common.metamorphosis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.metamorphosis.MetamorphosisForm;
import org.junit.Test;

public class MetamorphosisTransformerTest {

    @Test
    public void replacesOnlyAfterSpawnAndTransfersStateWithoutUuid() {
        TestWorld world = new TestWorld();
        EntityPig pig = new EntityPig(world);
        pig.setLocationAndAngles(4.5, 70, -2.5, 35, 10);
        pig.setHealth(7);
        pig.setCustomNameTag("Babe");

        EntityLivingBase transformed = MetamorphosisTransformer
            .transform(pig, MetamorphosisForm.forClass(EntityPigZombie.class));

        assertTrue(transformed instanceof EntityPigZombie);
        assertSame(transformed, world.spawned);
        assertTrue(pig.isDead);
        assertEquals("Babe", ((EntityPigZombie) transformed).getCustomNameTag());
        assertEquals(7, transformed.getHealth(), 0);
        assertEquals(4.5, transformed.posX, 0);
        assertEquals(70, transformed.posY, 0);
        assertEquals(-2.5, transformed.posZ, 0);
        assertNotEquals(pig.getUniqueID(), transformed.getUniqueID());
    }

    private static final class TestWorld extends World {

        private Entity spawned;

        private TestWorld() {
            super(
                null,
                "metamorphosis-transformer-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        public boolean spawnEntityInWorld(Entity entity) {
            spawned = entity;
            return true;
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
