package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.junit.Test;

public class WitherSkullBehaviorTest {

    @Test
    public void playerLaunchUsesOfficialForwardAndLoweredEyeOffset() {
        Vec3 launch = WitherSkullBehavior.playerLaunchPosition(4, 10, -2, Vec3.createVectorHelper(0, 0, 1));

        assertEquals(4, launch.xCoord, 0);
        assertEquals(11.3, launch.yCoord, 0.0001);
        assertEquals(-1, launch.zCoord, 0);
    }

    @Test
    public void npcAndPositionalLaunchesUseTheirExactCastOrigins() {
        TestWorld world = new TestWorld();
        EntityZombie npc = new EntityZombie(world);
        npc.setPosition(2, 7, 9);
        SpellCastOrigin npcOrigin = SpellCastOrigin.entity(npc, OwnerIdentity.of(npc));
        SpellCastOrigin position = SpellCastOrigin
            .position(world, -3, 5, 8, ForgeDirection.WEST, OwnerIdentity.of(UUID.randomUUID()));

        Vec3 npcLaunch = WitherSkullBehavior.launchPosition(npcOrigin, npcOrigin.getDirection());
        Vec3 positionalLaunch = WitherSkullBehavior.launchPosition(position, position.getDirection());

        assertEquals(npcOrigin.getX(), npcLaunch.xCoord, 0);
        assertEquals(npcOrigin.getY(), npcLaunch.yCoord, 0);
        assertEquals(npcOrigin.getZ(), npcLaunch.zCoord, 0);
        assertEquals(-3, positionalLaunch.xCoord, 0);
        assertEquals(5, positionalLaunch.yCoord, 0);
        assertEquals(8, positionalLaunch.zCoord, 0);
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "wither-skull-behavior-test",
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
