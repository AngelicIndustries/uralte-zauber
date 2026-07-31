package org.fentanylsolutions.uraltezauber.common.statue;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.Test;

public class MultipartEntitySupportTest {

    @Test
    public void twilightForestStyleHydraPartResolvesToTheSingleLivingOwner() {
        EntityZombie owner = new EntityZombie((World) null);
        HydraStylePart part = new HydraStylePart(owner);

        assertSame(owner, MultipartEntitySupport.resolveLivingOwner(part));
        assertTrue(MultipartEntitySupport.isHydraStylePart(part));
    }

    private static final class HydraStylePart extends Entity {

        @SuppressWarnings("unused")
        public final Entity hydraObj;

        private HydraStylePart(Entity owner) {
            super(null);
            hydraObj = owner;
        }

        @Override
        protected void entityInit() {}

        @Override
        protected void readEntityFromNBT(NBTTagCompound data) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound data) {}
    }
}
