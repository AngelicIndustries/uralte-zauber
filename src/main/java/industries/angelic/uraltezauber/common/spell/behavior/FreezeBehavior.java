package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.init.Blocks;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockDamage;
import industries.angelic.uraltezauber.common.protection.SpellBlockFreezing;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class FreezeBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.freeze";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.4F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getOwner(), living)) {
            return false;
        }

        if (living instanceof EntityBlaze || living instanceof EntityMagmaCube) {
            float damage = (float) context.getProfile()
                .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
            SpellDamage.attackDirect(
                context.getProfile()
                    .getDefinition()
                    .getId(),
                context.getOwner(),
                living,
                damage,
                SpellDamageType.FROST);
        }

        if (SpellDamage.isImmune(SpellDamageType.FROST, living)) {
            SpellBehaviorEffects.resisted(context.getCaster());
        } else {
            int duration = context.getProfile()
                .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            int amplifier = context.getProfile()
                .base(BuiltInSpellProperties.EFFECT_STRENGTH);
            living.addPotionEffect(new PotionEffect(ModPotions.frost.id, duration, amplifier));
        }
        if (living.isBurning()) {
            living.extinguish();
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        SpellBlockFreezing.freeze(context.getOrigin(), hit.blockX, hit.blockY, hit.blockZ, hit.sideHit, true);
        return true;
    }

    /** A block it would turn to ice, stone or snow; on the server, with leave to change blocks. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        World world = context.getWorld();
        if (!freezes(world, hit.blockX, hit.blockY, hit.blockZ)) return NOTHING_IN_REACH;
        return world.isRemote || SpellBlockDamage.isAllowed(context.getOwner(), world) ? null
            : "message.uraltezauber.cast.no_block_changes";
    }

    /**
     * Whether {@link SpellBlockFreezing#freeze} with lava would change anything here: still water to ice, lava to
     * stone, or snow laid on top. Kept in step with it by hand, as the cast's own check lives there.
     */
    private static boolean freezes(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if ((block == Blocks.water || block == Blocks.flowing_water) && world.getBlockMetadata(x, y, z) == 0)
            return true;
        if (block == Blocks.lava || block == Blocks.flowing_lava) return true;
        return (world.isAirBlock(x, y + 1, z) || world.getBlock(x, y + 1, z)
            .isReplaceable(world, x, y + 1, z)) && Blocks.snow_layer.canPlaceBlockAt(world, x, y + 1, z);
    }

    @Override
    protected boolean hitLiquids() {
        return true;
    }

    @Override
    protected boolean ignoreUncollidables() {
        return false;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.FREEZE,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
    }
}
