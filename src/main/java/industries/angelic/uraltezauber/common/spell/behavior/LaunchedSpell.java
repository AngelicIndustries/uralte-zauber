package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.common.entity.ProjectileFlight;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;

/**
 * A spell that launches a projectile: its marker follows the projectile's flight, as its entity would fly, to where
 * it would strike.
 */
public interface LaunchedSpell {

    /**
     * The projectile a wand cast at this notch would launch from eyes at {@code eye} looking along {@code look}, on
     * either side; null for none.
     */
    ProjectileFlight.Launch launch(EntityPlayer caster, Vec3 eye, Vec3 look, SpellDefinition definition,
        ChannelProfile profile, int notch);
}
