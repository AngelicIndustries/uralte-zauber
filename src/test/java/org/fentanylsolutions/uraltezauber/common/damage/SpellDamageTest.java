package org.fentanylsolutions.uraltezauber.common.damage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.ISpellDamageSource;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.junit.Test;

public class SpellDamageTest {

    private static final ResourceLocation SPELL_ID = new ResourceLocation("uraltezauber", "test_spell");

    @Test
    public void directDamageRetainsSpellAndOwnerIdentity() {
        DummyEntity caster = new DummyEntity();

        DamageSource source = SpellDamage.directSource(SPELL_ID, caster, SpellDamageType.FIRE, true);
        ISpellDamageSource spellSource = (ISpellDamageSource) source;

        assertEquals(SPELL_ID, spellSource.getSpellId());
        assertEquals(caster.getUniqueID(), spellSource.getOwnerId());
        assertEquals(SpellDamageType.FIRE, spellSource.getSpellDamageType());
        assertTrue(spellSource.isRetaliatory());
        assertTrue(source.isMagicDamage());
        assertTrue(source.isFireDamage());
        assertFalse(source.isUnblockable());
        assertSame(caster, source.getEntity());
    }

    @Test
    public void indirectDamageCreditsRootOwner() {
        DummyEntity caster = new DummyEntity();
        DummyEntity projectile = new DummyEntity();

        DamageSource source = SpellDamage.indirectSource(SPELL_ID, projectile, caster, SpellDamageType.BLAST);
        EntityDamageSourceIndirect indirect = (EntityDamageSourceIndirect) source;

        assertEquals(caster.getUniqueID(), ((ISpellDamageSource) source).getOwnerId());
        assertTrue(source.isExplosion());
        assertSame(caster, source.getEntity());
        assertSame(projectile, indirect.getSourceOfDamage());
    }

    @Test
    public void projectileDamageRetainsIndirectIdentityAndVanillaFlag() {
        DummyEntity caster = new DummyEntity();
        DummyEntity projectile = new DummyEntity();

        DamageSource source = SpellDamage.indirectProjectileSource(SPELL_ID, projectile, caster, SpellDamageType.FIRE);

        assertTrue(source.isProjectile());
        assertTrue(source.isFireDamage());
        assertSame(caster, source.getEntity());
        assertSame(projectile, ((EntityDamageSourceIndirect) source).getSourceOfDamage());
    }

    private static final class DummyEntity extends Entity {

        private DummyEntity() {
            super((World) null);
        }

        @Override
        protected void entityInit() {}

        @Override
        protected void readEntityFromNBT(NBTTagCompound compound) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound compound) {}
    }
}
