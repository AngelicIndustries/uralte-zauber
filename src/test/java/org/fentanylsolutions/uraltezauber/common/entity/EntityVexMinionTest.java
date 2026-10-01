package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class EntityVexMinionTest {

    @Test
    public void nativeProfileScalesWholeSwordDamageAndCyclesWithItsSpell() {
        var world = new SpellTestWorld();
        var vex = new EntityVexMinion(world);
        var owner = OwnerIdentity.of(new EntityPig(world));
        vex.initialize(owner, 600, 1.5, 2);
        assertEquals(.4, vex.width, .0001);
        assertEquals(.8, vex.height, .0001);
        assertEquals(28, vex.getMaxHealth(), 0);
        assertEquals(
            13.5,
            vex.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue(),
            0);
        assertEquals(SpellIds.VEX_SWARM, vex.getSummoningSpellId());
        assertFalse(vex.canPickUpLoot());
        assertFalse(vex.isCharging());
        assertFalse(vex.noClip);
        assertEquals(15728880, vex.getBrightnessForRender(0));
        var tag = new NBTTagCompound();
        vex.writeEntityToNBT(tag);
        var loaded = new EntityVexMinion(world);
        loaded.readEntityFromNBT(tag);
        assertEquals(owner.getId(), loaded.getSpellOwnerId());
        assertEquals(600, loaded.getRemainingLifetimeTicks());
        assertEquals(
            13.5,
            loaded.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue(),
            0);
    }
}
