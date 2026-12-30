package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * A spell that strikes along a ray of its own, through what that ray passes and on what it stops: its marker shows
 * where, as the cast would trace it.
 */
public interface AimedSpell {

    /**
     * What a wand cast now would strike, traced as the cast traces it, on either side; null with no reach. The caster
     * stands {@code partial} of the way through the tick, as the camera does on the client: 1 where it is now.
     */
    SpellRayTrace aim(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch,
        float partial);

    /** How far a wand cast at this notch reaches, on either side. */
    static double range(SpellDefinition definition, ChannelProfile profile, int notch) {
        return ResolvedSpellProfile.resolve(definition, profile.modifiers(notch))
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
    }

    /**
     * Where a cast leaves the caster's eyes, on either side, {@code partial} of the way through the tick: the server's
     * player stands at its feet, the client's own player at its eyes.
     */
    static Vec3 eye(EntityPlayer caster, float partial) {
        double eyeHeight = caster.getEyeHeight() - (caster.worldObj.isRemote ? caster.getDefaultEyeHeight() : 0);
        return Vec3.createVectorHelper(
            caster.lastTickPosX + (caster.posX - caster.lastTickPosX) * partial,
            caster.lastTickPosY + (caster.posY - caster.lastTickPosY) * partial + eyeHeight,
            caster.lastTickPosZ + (caster.posZ - caster.lastTickPosZ) * partial);
    }

    /**
     * The block-only ray {@code RayCasting.traceBlocks} traces for a cast, from the caster's eyes the way they look
     * {@code partial} of the way through the tick, on either side.
     */
    static SpellRayTrace blocks(EntityPlayer caster, double range, boolean hitLiquids, boolean ignoreUncollidables,
        float partial) {
        Vec3 origin = eye(caster, partial), direction = caster.getLook(partial)
            .normalize();
        Vec3 end = origin.addVector(direction.xCoord * range, direction.yCoord * range, direction.zCoord * range);
        // The trace moves the vectors it is given along as it steps
        MovingObjectPosition hit = caster.worldObj.func_147447_a(
            Vec3.createVectorHelper(origin.xCoord, origin.yCoord, origin.zCoord),
            end,
            hitLiquids,
            ignoreUncollidables,
            false);
        double distance = hit == null || hit.hitVec == null ? range : origin.distanceTo(hit.hitVec);
        return new SpellRayTrace(origin, direction, hit, distance);
    }
}
