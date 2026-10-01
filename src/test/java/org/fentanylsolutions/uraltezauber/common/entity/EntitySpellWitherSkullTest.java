package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.event.world.ExplosionEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.protection.SpellProtectionProvider;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySpellWitherSkullTest {

    private static final UUID DENIED_OWNER = UUID.fromString("7ab61f0a-abd4-49eb-818d-bda7829e95f2");

    static {
        SpellProtections
            .registerProvider(new ResourceLocation("uraltezauber", "wither_skull_test"), new SpellProtectionProvider() {

                @Override
                public boolean canDamage(OwnerIdentity owner, Entity target) {
                    return !DENIED_OWNER.equals(owner.getId());
                }

                @Override
                public boolean canEditBlock(OwnerIdentity owner, World world, int x, int y, int z) {
                    return !DENIED_OWNER.equals(owner.getId());
                }
            });
    }

    @Test
    public void spawnAndPersistentDataRetainOwnerShooterAndAcceleration() {
        TestWorld world = new TestWorld();
        EntityZombie shooter = new EntityZombie(world);
        world.loadedEntityList.add(shooter);
        OwnerIdentity owner = OwnerIdentity.of(UUID.randomUUID());
        EntitySpellWitherSkull original = new EntitySpellWitherSkull(world, owner, shooter, 1, 2, 3, 2, -1, 2, 0.3);

        ByteBuf buffer = Unpooled.buffer();
        original.writeSpawnData(buffer);
        EntitySpellWitherSkull spawned = new EntitySpellWitherSkull(world);
        spawned.readSpawnData(buffer);
        assertResolvedState(spawned, owner, shooter);

        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);
        EntitySpellWitherSkull loaded = new EntitySpellWitherSkull(world);
        loaded.readEntityFromNBT(data);
        assertResolvedState(loaded, owner, shooter);
    }

    @Test
    public void directHitUsesVanillaDamageWitherDurationExplosionAndKillHeal() {
        TestWorld world = new TestWorld();
        world.difficultySetting = EnumDifficulty.HARD;
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        EntityZombie shooter = new EntityZombie(world);
        RecordingCow target = new RecordingCow(world);
        EntitySpellWitherSkull skull = skull(world, OwnerIdentity.of(shooter), shooter);

        skull.onImpact(new MovingObjectPosition(target));

        assertEquals(8, target.lastDamage, 0);
        assertEquals(800, target.lastEffect.getDuration());
        assertEquals(1, target.lastEffect.getAmplifier());
        assertTrue(skull.isDead);
        assertEquals(1, world.explosionPower, 0);
        assertFalse(world.explosionFlaming);
        assertTrue(world.explosionSmoking);

        shooter.setHealth(10);
        RecordingCow doomed = new RecordingCow(world);
        doomed.setHealth(4);
        skull(world, OwnerIdentity.of(shooter), shooter).onImpact(new MovingObjectPosition(doomed));
        assertEquals(15, shooter.getHealth(), 0);
    }

    @Test
    public void witherDurationMatchesVanillaDifficultyRules() {
        assertEquals(0, EntitySpellWitherSkull.witherDurationTicks(EnumDifficulty.PEACEFUL));
        assertEquals(0, EntitySpellWitherSkull.witherDurationTicks(EnumDifficulty.EASY));
        assertEquals(200, EntitySpellWitherSkull.witherDurationTicks(EnumDifficulty.NORMAL));
        assertEquals(800, EntitySpellWitherSkull.witherDurationTicks(EnumDifficulty.HARD));
    }

    @Test
    public void trajectoryAlignmentCorrectsVanillaFirstTickRotation() {
        EntitySpellWitherSkull skull = new EntitySpellWitherSkull(
            new TestWorld(),
            OwnerIdentity.of(UUID.randomUUID()),
            null,
            1,
            2,
            3,
            2,
            -1,
            2,
            0.3);
        skull.rotationYaw = 209.61035F;
        skull.prevRotationYaw = 239.51294F;
        skull.rotationPitch = -37.13379F;
        skull.prevRotationPitch = -23.91724F;

        skull.alignRotationWithAcceleration();

        assertEquals(135, skull.rotationYaw, 0.0001);
        assertEquals(19.4712, skull.rotationPitch, 0.0001);
        assertEquals(skull.rotationYaw, skull.prevRotationYaw, 0);
        assertEquals(skull.rotationPitch, skull.prevRotationPitch, 0);
    }

    @Test
    public void explosionChecksProtectedBlocksAndRemovesProtectedEntities() {
        TestWorld world = new TestWorld();
        EntitySpellWitherSkull skull = skull(world, OwnerIdentity.of(DENIED_OWNER), null);
        Block block = Blocks.stone;
        assertFalse(skull.func_145774_a(null, world, 1, 2, 3, block, 1));

        Explosion explosion = new Explosion(world, skull, 0, 0, 0, 1);
        explosion.affectedBlockPositions.add(new ChunkPosition(1, 2, 3));
        ArrayList<Entity> entities = new ArrayList<>();
        entities.add(new EntityCow(world));
        ExplosionEvent.Detonate event = new ExplosionEvent.Detonate(world, explosion, entities);

        SpellWitherSkullExplosionHandler.INSTANCE.onExplosionDetonate(event);

        assertTrue(
            event.getAffectedEntities()
                .isEmpty());
        assertTrue(
            event.getAffectedBlocks()
                .isEmpty());
    }

    private static EntitySpellWitherSkull skull(TestWorld world, OwnerIdentity owner, EntityZombie shooter) {
        return new EntitySpellWitherSkull(world, owner, shooter, 0, 1, 0, 0, 0, 1, 0.1);
    }

    private static void assertResolvedState(EntitySpellWitherSkull skull, OwnerIdentity owner, EntityZombie shooter) {
        assertEquals(owner.getId(), skull.getSpellOwnerId());
        assertSame(shooter, skull.getShooterEntity());
        assertEquals(0.2, skull.accelerationX, 0.0001);
        assertEquals(-0.1, skull.accelerationY, 0.0001);
        assertEquals(0.2, skull.accelerationZ, 0.0001);
        assertEquals(135, skull.rotationYaw, 0.0001);
        assertEquals(19.4712, skull.rotationPitch, 0.0001);
        assertEquals(skull.rotationYaw, skull.prevRotationYaw, 0);
        assertEquals(skull.rotationPitch, skull.prevRotationPitch, 0);
    }

    private static final class RecordingCow extends EntityCow {

        private float lastDamage;
        private PotionEffect lastEffect;

        private RecordingCow(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            lastDamage = amount;
            setHealth(getHealth() - amount);
            return true;
        }

        @Override
        public void addPotionEffect(PotionEffect effect) {
            lastEffect = effect;
        }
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

        private float explosionPower;
        private boolean explosionFlaming;
        private boolean explosionSmoking;

        private TestWorld() {
            super(
                null,
                "spell-wither-skull-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        public Explosion newExplosion(Entity entity, double x, double y, double z, float power, boolean flaming,
            boolean smoking) {
            explosionPower = power;
            explosionFlaming = flaming;
            explosionSmoking = smoking;
            return new Explosion(this, entity, x, y, z, power);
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
