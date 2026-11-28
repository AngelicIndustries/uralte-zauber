package industries.angelic.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySnowGolemMinionTest {

    @Test
    public void spawnDataRetainsOwnerAndRemainingLifetime() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySnowGolemMinion original = new EntitySnowGolemMinion(null, OwnerIdentity.of(owner), 600);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySnowGolemMinion decoded = new EntitySnowGolemMinion(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(600, decoded.getRemainingLifetimeTicks());
        assertEquals(SpellIds.SUMMON_SNOW_GOLEM, decoded.getSummoningSpellId());
    }

    @Test
    public void persistentDataRetainsOnlyEntityLocalSummonState() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySnowGolemMinion original = new EntitySnowGolemMinion(null, OwnerIdentity.of(owner), 240);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntitySnowGolemMinion decoded = new EntitySnowGolemMinion(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getRemainingLifetimeTicks());
    }
}
