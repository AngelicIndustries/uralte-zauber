package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class RemainingMasterEntitiesTest {

    @Test
    public void allFourNewMinionsPersistIdentityLifetimeAndScaledAttributes() {
        var world = new SpellTestWorld();
        var owner = OwnerIdentity.of(new EntityZombie(world));
        List<Function<World, EntityArcaneMinion>> factories = Arrays.asList(
            EntityStormElemental::new,
            EntityShadowWraith::new,
            EntitySilverfishMinion::new,
            EntitySpectralGolem::new);
        for (var factory : factories) {
            EntityArcaneMinion summon = factory.apply(world), copy = factory.apply(world);
            summon.initialize(owner, 480, 1.5, 2);
            assertFalse(summon.isValidMinionTarget((EntityLivingBase) owner.getEntity()));
            assertFalse(summon.canPickUpLoot());
            assertNull(summon.getDropItem());
            assertEquals(0, summon.getExperiencePoints(null));
            var buffer = Unpooled.buffer();
            summon.writeSpawnData(buffer);
            copy.readSpawnData(buffer);
            assertEquals(0, buffer.readableBytes());
            buffer.release();
            assertEquals(owner.getId(), copy.getSpellOwnerId());
            assertEquals(480, copy.getRemainingLifetimeTicks());
            assertEquals(summon.getSummoningSpellId(), copy.getSummoningSpellId());
            var nbt = new NBTTagCompound();
            summon.writeEntityToNBT(nbt);
            copy.readEntityFromNBT(nbt);
            assertEquals(summon.getMaxHealth(), copy.getMaxHealth(), 0);
            assertEquals(
                summon.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue(),
                copy.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue(),
                0);
        }
    }

    @Test
    public void wraithsUseDifferentRangedAttacksAndImmunities() {
        var storm = new EntityStormElemental(null);
        var shadow = new EntityShadowWraith(null);
        assertTrue(SpellDamage.isImmune(SpellDamageType.SHOCK, storm));
        assertFalse(SpellDamage.isImmune(SpellDamageType.SHOCK, shadow));
        assertEquals(SpellIds.LIGHTNING_DISC, storm.attackSpell());
        assertEquals(SpellIds.DARKNESS_ORB, shadow.attackSpell());
        assertFalse(shadow.isPotionApplicable(new PotionEffect(Potion.wither.id, 100)));
        assertEquals(30, storm.getMaxHealth(), 0);
        assertEquals(30, shadow.getMaxHealth(), 0);
    }

    @Test
    public void swarmGenerationIsBoundedAfterReload() {
        var world = new SpellTestWorld();
        var fish = new EntitySilverfishMinion(world);
        fish.initialize(OwnerIdentity.of(new EntityZombie(world)), 600, 1, 1);
        var nbt = new NBTTagCompound();
        fish.writeEntityToNBT(nbt);
        nbt.setInteger("Generation", 10000);
        fish.readEntityFromNBT(nbt);
        assertEquals(5, fish.getGeneration());
        nbt.setInteger("Generation", -1);
        fish.readEntityFromNBT(nbt);
        assertEquals(1, fish.getGeneration());
    }

    @Test
    public void constructsRetainPayloadExpiryAndStableInitialPosition() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(1000);
        var owner = OwnerIdentity.of(new EntityZombie(world));
        List<Function<World, EntityTimedArea>> factories = Arrays
            .asList(EntityLightningHammer::new, EntityBlackHole::new, EntityEarthquake::new, EntityArrowRain::new);
        for (var factory : factories) {
            var server = factory.apply(world);
            server.initialize(owner, 2, 70, 4, 400, 5, 6, 10);
            var client = factory.apply(world);
            client.setLocationAndAngles(server.posX, server.posY, server.posZ, 0, 0);
            var buffer = Unpooled.buffer();
            server.writeSpawnData(buffer);
            client.readSpawnData(buffer);
            assertEquals(0, buffer.readableBytes());
            buffer.release();
            assertEquals(70, client.posY, 0);
            assertEquals(70, client.prevPosY, 0);
            assertEquals(5, client.getRadius(), 0);
            assertEquals(6, client.power, 0);
            assertEquals(10, client.healing, 0);
            var nbt = new NBTTagCompound();
            server.writeEntityToNBT(nbt);
            client.readEntityFromNBT(nbt);
            world.setTotalWorldTime(1395);
            assertEquals(5, client.remaining(0), 0);
            world.setTotalWorldTime(1000);
        }
    }

    @Test
    public void hammerKeepsSolidBodySeparateFromItsTenBlockAttackRadius() {
        var world = new SpellTestWorld();
        var hammer = new EntityLightningHammer(world);
        hammer.initialize(OwnerIdentity.of(new EntityZombie(world)), 0, 120, 0, 600, 10, 6, 10);
        assertEquals(1, hammer.width, 0);
        assertEquals(1.9F, hammer.height, 0);
        assertTrue(hammer.canBeCollidedWith());
        assertSame(hammer.boundingBox, hammer.getBoundingBox());
        assertFalse(hammer.noClip);
        assertThrows(IllegalArgumentException.class, () -> hammer.setAttacks(0, 8));
        assertThrows(IllegalArgumentException.class, () -> hammer.setAttacks(40, 1000));
    }

    @Test
    public void blackHolePullIsFiniteAndTurnsOutwardVelocityBackInward() {
        assertEquals(0.075, EntityBlackHole.pull(0, 3), 0);
        assertEquals(-0.075, EntityBlackHole.pull(0, -3), 0);
        assertEquals(0, EntityBlackHole.pull(0, 0), 0);
        assertEquals(-1.925, EntityBlackHole.pull(-2, 3), 0.00001);
        assertEquals(2, EntityBlackHole.pull(2, 3), 0);
    }

    @Test
    public void quakeProgressUsesAbsoluteExpiryAcrossReload() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(1000);
        var quake = new EntityEarthquake(world);
        quake.initialize(OwnerIdentity.of(new EntityZombie(world)), 0, 70, 0, 20, 8, 10, 0);
        quake.setSpreadSpeed(0.4);
        world.setTotalWorldTime(1010);
        assertEquals(5.5, quake.waveRadius(), 0.0001);
        var nbt = new NBTTagCompound();
        quake.writeEntityToNBT(nbt);
        var copy = new EntityEarthquake(world);
        copy.readEntityFromNBT(nbt);
        assertEquals(quake.waveRadius(), copy.waveRadius(), 0);
    }

    @Test
    public void rainArrowsRetainOwnerDamageSpellAndNoRecoveryAfterSave() {
        var world = new SpellTestWorld();
        var owner = OwnerIdentity.of(new EntityZombie(world));
        var arrow = new EntityRainArrow(world, owner, 10.5);
        var nbt = new NBTTagCompound();
        arrow.writeEntityToNBT(nbt);
        var copy = new EntityRainArrow(world);
        copy.readEntityFromNBT(nbt);
        assertEquals(owner.getId(), copy.getSpellOwnerId());
        assertEquals(SpellIds.ARROW_RAIN, copy.damageSpellId());
        assertEquals(10.5, copy.getDamage(), 0);
        assertEquals(0, copy.canBePickedUp);
        assertFalse(copy.attackProtected(owner.getEntity(), 100));
    }
}
