package org.fentanylsolutions.uraltezauber.common.damage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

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

    @Test
    public void minionProjectileKeepsArrowSemanticsAndRootOwnership() {
        DummyEntity owner = new DummyEntity();
        DummyEntity minion = new DummyEntity();
        DummyEntity projectile = new DummyEntity();
        DamageSource source = new MinionProjectileDamageSource(
            SPELL_ID,
            projectile,
            owner,
            minion,
            owner.getUniqueID(),
            SpellDamageType.MAGIC);

        assertTrue(source.isProjectile());
        assertTrue(source.isMagicDamage());
        assertEquals(owner.getUniqueID(), ((ISpellDamageSource) source).getOwnerId());
        assertSame(owner, source.getEntity());
        assertSame(projectile, ((EntityDamageSourceIndirect) source).getSourceOfDamage());
    }

    @Test
    public void elementalImmunityCancelsMatchingSpellDamage() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        EntitySnowman target = new EntitySnowman(world);

        assertFalse(SpellDamage.attackDirect(SPELL_ID, caster, target, 6, SpellDamageType.FROST));
        assertEquals(target.getMaxHealth(), target.getHealth(), 0);
    }

    @Test
    public void explicitImpactPathBypassesOnlyElementalImmunity() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        EntityZombie projectile = new EntityZombie(world);
        PoisonImmuneZombie target = new PoisonImmuneZombie(world);

        assertFalse(
            SpellDamage.attackIndirectProjectile(SPELL_ID, projectile, caster, target, 6, SpellDamageType.POISON));
        assertTrue(
            SpellDamage.attackIndirectProjectileIgnoringImmunity(
                SPELL_ID,
                projectile,
                caster,
                target,
                6,
                SpellDamageType.POISON));
        assertEquals(6, target.lastDamage, 0);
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

    private static final class PoisonImmuneZombie extends EntityZombie {

        private float lastDamage;

        private PoisonImmuneZombie(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            lastDamage = amount;
            return true;
        }
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "spell-damage-test",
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
