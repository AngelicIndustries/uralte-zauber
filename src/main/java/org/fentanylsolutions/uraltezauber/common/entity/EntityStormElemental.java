package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class EntityStormElemental extends EntityGreaterWraith {

    public EntityStormElemental(World world) {
        super(world);
    }

    @Override
    protected ResourceLocation attackSpell() {
        return SpellIds.LIGHTNING_DISC;
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_STORM_ELEMENTAL;
    }

    @Override
    protected String entityName() {
        return "storm_elemental";
    }

    @Override
    public boolean isStorm() {
        return true;
    }

    @Override
    public void onStruckByLightning(EntityLightningBolt lightning) {}
}
