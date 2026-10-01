package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class EntityShadowWraith extends EntityGreaterWraith {

    public EntityShadowWraith(World world) {
        super(world);
    }

    @Override
    protected ResourceLocation attackSpell() {
        return SpellIds.DARKNESS_ORB;
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_SHADOW_WRAITH;
    }

    @Override
    protected String entityName() {
        return "shadow_wraith";
    }

    @Override
    public boolean isStorm() {
        return false;
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotionID() != Potion.wither.id && super.isPotionApplicable(effect);
    }
}
