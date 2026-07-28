package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehaviorRegistry;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

public final class SpellCasting {

    private static final SpellBehaviorRegistry BEHAVIORS = new SpellBehaviorRegistry();

    public static SpellBehaviorRegistry behaviors() {
        return BEHAVIORS;
    }

    public static SpellCastResult castCommand(EntityLivingBase caster, ResourceLocation spellId) {
        return cast(caster, spellId, SpellCastSource.COMMAND, SpellModifiers.empty());
    }

    private static SpellCastResult cast(EntityLivingBase caster, ResourceLocation spellId, SpellCastSource source,
        SpellModifiers modifiers) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(spellId, "spellId");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(modifiers, "modifiers");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return SpellCastResult.WRONG_SIDE;
        }

        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return SpellCastResult.UNKNOWN_SPELL;
        }
        if (!source.isEnabledFor(definition)) {
            return SpellCastResult.SOURCE_DISABLED;
        }

        PlayerSpellData playerData = caster instanceof EntityPlayer ? PlayerSpellData.getOrCreate((EntityPlayer) caster)
            : null;
        if (playerData != null && playerData.getCooldown(spellId) > 0) {
            return SpellCastResult.ON_COOLDOWN;
        }

        SpellBehavior behavior = BEHAVIORS.get(definition.getBehaviorId());
        if (behavior == null) {
            return SpellCastResult.UNREGISTERED_BEHAVIOR;
        }

        ResolvedSpellProfile profile = ResolvedSpellProfile.resolve(definition, modifiers);
        if (!behavior.cast(new SpellCastContext(caster, profile, source))) {
            return SpellCastResult.FAILED;
        }

        if (playerData != null) {
            playerData.recordSuccessfulCast(spellId, profile.getCooldownTicks());
        }
        return SpellCastResult.SUCCESS;
    }

    private SpellCasting() {}
}
