package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityDarknessOrbTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityDarknessOrb original = new EntityDarknessOrb(null, caster, 11.5F, 240, 3);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityDarknessOrb decoded = new EntityDarknessOrb(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(11.5F, decoded.getSpellDamage(), 0);
        assertEquals(240, decoded.getEffectDuration());
        assertEquals(3, decoded.getEffectStrength());
        assertEquals(EntityDarknessOrb.LIFETIME, decoded.getLifetime());
        assertEquals(0, decoded.getGravityVelocity(), 0);
        assertFalse(decoded.canRenderOnFire());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityDarknessOrb original = new EntityDarknessOrb(null, caster, 8, 150, 1);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityDarknessOrb decoded = new EntityDarknessOrb(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(8, decoded.getSpellDamage(), 0);
        assertEquals(150, decoded.getEffectDuration());
        assertEquals(1, decoded.getEffectStrength());
    }

    @Test
    public void positionalLaunchRetainsUnloadedOwnerAndOrigin() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityDarknessOrb orb = new EntityDarknessOrb(null, OwnerIdentity.of(owner.getUniqueID()), 1, 2, 3, 8, 150, 1);

        assertEquals(owner.getUniqueID(), orb.getSpellOwnerId());
        assertEquals(1, orb.posX, 0);
        assertEquals(2, orb.posY, 0);
        assertEquals(3, orb.posZ, 0);
    }

    @Test
    public void directImpactDealsWitherDamageAndAppliesConfiguredEffect() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        RecordingCow target = new RecordingCow(world);
        EntityDarknessOrb orb = new EntityDarknessOrb(world, caster, 8, 150, 1);

        orb.onImpact(new MovingObjectPosition(target));

        assertEquals(8, target.lastDamage, 0);
        assertEquals(Potion.wither.id, target.lastEffect.getPotionID());
        assertEquals(150, target.lastEffect.getDuration());
        assertEquals(1, target.lastEffect.getAmplifier());
        assertTrue(orb.isDead);
    }

    @Test
    public void witherImmuneTargetsAreUnaffectedButStillStopTheOrb() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        EntityWither target = new EntityWither(world);
        EntityDarknessOrb orb = new EntityDarknessOrb(world, caster, 8, 150, 1);
        float health = target.getHealth();

        orb.onImpact(new MovingObjectPosition(target));

        assertEquals(health, target.getHealth(), 0);
        assertNull(target.getActivePotionEffect(Potion.wither));
        assertTrue(orb.isDead);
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
            return true;
        }

        @Override
        public void addPotionEffect(PotionEffect effect) {
            lastEffect = effect;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "darkness-orb-test",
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
        public net.minecraft.entity.Entity getEntityByID(int id) {
            return null;
        }
    }
}
