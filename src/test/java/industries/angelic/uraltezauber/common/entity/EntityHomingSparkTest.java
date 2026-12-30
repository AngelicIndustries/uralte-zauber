package industries.angelic.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityHomingSparkTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityHomingSpark original = new EntityHomingSpark(null, caster, 7.5F, 4.5F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityHomingSpark decoded = new EntityHomingSpark(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(7.5F, decoded.getSpellDamage(), 0);
        assertEquals(4.5F, decoded.getSeekingStrength(), 0);
        assertEquals(EntityHomingSpark.LIFETIME, decoded.getLifetime());
        assertEquals(-1, decoded.getSeekingTargetId());
    }

    @Test
    public void persistentDataRetainsPropertiesWithoutAccumulatingTargetState() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityHomingSpark original = new EntityHomingSpark(null, caster, 5, 3);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityHomingSpark decoded = new EntityHomingSpark(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(5, decoded.getSpellDamage(), 0);
        assertEquals(3, decoded.getSeekingStrength(), 0);
        assertEquals(-1, decoded.getSeekingTargetId());
        assertFalse(data.hasKey("seekingTarget"));
    }

    @Test
    public void guidanceTurnsByOfficialTwoFifteenthsPerTick() {
        Vec3 guided = EntityHomingSpark
            .guidedVelocity(Vec3.createVectorHelper(1, 0, 0), Vec3.createVectorHelper(0, 4, 0));

        assertEquals(13D / 15, guided.xCoord, 0.000001);
        assertEquals(2D / 15, guided.yCoord, 0.000001);
        assertEquals(0, guided.zCoord, 0.000001);
    }

    @Test
    public void targetTraceChoosesNearestLivingIntercept() {
        EntityZombie near = zombieAt(3, 0, 0);
        EntityZombie far = zombieAt(6, 0, 0);

        EntityZombie target = (EntityZombie) EntityHomingSpark.nearestTarget(
            Vec3.createVectorHelper(0, 1, 0),
            Vec3.createVectorHelper(10, 1, 0),
            Arrays.asList(far, near),
            0);

        assertSame(near, target);
    }

    @Test
    public void protectedCreatureDoesNotStealTheLock() {
        EntityZombie near = zombieAt(3, 0, 0);
        EntityZombie far = zombieAt(6, 0, 0);
        assertSame(
            far,
            EntityHomingSpark.nearestTarget(
                Vec3.createVectorHelper(0, 1, 0),
                Vec3.createVectorHelper(10, 1, 0),
                Arrays.asList(near, far),
                0,
                candidate -> candidate != near));
    }

    @Test
    public void seekingStrengthExpandsTargetAcquisitionTube() {
        EntityZombie target = zombieAt(4, 0, 4);
        Vec3 origin = Vec3.createVectorHelper(0, 1, 0);
        Vec3 end = Vec3.createVectorHelper(10, 1, 0);

        assertNull(EntityHomingSpark.nearestTarget(origin, end, Collections.singletonList(target), 0));
        assertSame(target, EntityHomingSpark.nearestTarget(origin, end, Collections.singletonList(target), 5));
    }

    private static EntityZombie zombieAt(double x, double y, double z) {
        EntityZombie zombie = new EntityZombie((World) null);
        zombie.setPosition(x, y, z);
        return zombie;
    }
}
