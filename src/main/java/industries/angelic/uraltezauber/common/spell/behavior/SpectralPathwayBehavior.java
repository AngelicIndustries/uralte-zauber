package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

/** Two-block-wide bridge; casting from an existing bridge cannot extend it indefinitely. */
public final class SpectralPathwayBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    /**
     * Whether a pathway this long cast now would lay any block, as the overlay asks: from firm ground that isn't a
     * pathway, into room ahead.
     */
    public static boolean wouldLay(World world, EntityPlayer player, int length) {
        if (!standsFirm(world, player)) return false;
        int floorY = MathHelper.floor_double(player.boundingBox.minY - 0.01);
        int direction = MathHelper.floor_double(player.rotationYaw * 4 / 360 + 0.5) & 3;
        int dx = direction == 1 ? -1 : direction == 3 ? 1 : 0;
        int dz = direction == 0 ? 1 : direction == 2 ? -1 : 0;
        int x = (int) Math.round(player.posX), z = (int) Math.round(player.posZ);
        int start = dx > 0 || dz > 0 ? -1 : 0;
        for (int i = 0; i < length; i++) for (int width = 0; width < 2; width++) {
            int bx = x + dx * (start + i) - (dz == 0 ? 0 : width);
            int bz = z + dz * (start + i) - (dx == 0 ? 0 : width);
            if (world.blockExists(bx, floorY, bz) && world.getTileEntity(bx, floorY, bz) == null
                && world.getBlock(bx, floorY, bz)
                    .isReplaceable(world, bx, floorY, bz))
                return true;
        }
        return false;
    }

    /** Whether the caster stands on firm ground a pathway can start from: not air, and not a pathway. */
    private static boolean standsFirm(World world, EntityPlayer player) {
        return refuseFooting(world, player) == null;
    }

    /** Why a pathway can't start from where the caster stands, as a message key; null where it can. */
    private static String refuseFooting(World world, EntityPlayer player) {
        int floorY = MathHelper.floor_double(player.boundingBox.minY - 0.01);
        int floorX = MathHelper.floor_double(player.posX), floorZ = MathHelper.floor_double(player.posZ);
        if (!player.onGround || world.isAirBlock(floorX, floorY, floorZ)) return "message.uraltezauber.cast.airborne";
        // Else a pathway could be stretched on and on from its own end
        return world.getBlock(floorX, floorY, floorZ) == ModBlocks.SPECTRAL_BLOCK
            ? "message.uraltezauber.cast.on_pathway"
            : null;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        World world = context.getWorld();
        int floorY = MathHelper.floor_double(player.boundingBox.minY - 0.01);
        if (!standsFirm(world, player)) return false;
        int length = context.getProfile()
            .scale(BuiltInSpellProperties.LENGTH, BuiltInSpellModifiers.RANGE, SpellRounding.FLOOR);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (length < 1 || length > 256 || duration < 1) return false;
        int direction = MathHelper.floor_double(player.rotationYaw * 4 / 360 + 0.5) & 3;
        int dx = direction == 1 ? -1 : direction == 3 ? 1 : 0;
        int dz = direction == 0 ? 1 : direction == 2 ? -1 : 0;
        int x = (int) Math.round(player.posX), z = (int) Math.round(player.posZ);
        int start = dx > 0 || dz > 0 ? -1 : 0;
        boolean placed = false;
        for (int i = 0; i < length; i++) {
            for (int width = 0; width < 2; width++) {
                int bx = x + dx * (start + i) - (dz == 0 ? 0 : width);
                int bz = z + dz * (start + i) - (dx == 0 ? 0 : width);
                if (!world.blockExists(bx, floorY, bz) || world.getTileEntity(bx, floorY, bz) != null
                    || !world.getBlock(bx, floorY, bz)
                        .isReplaceable(world, bx, floorY, bz))
                    continue;
                if (SpellBlockPlacement.place(context.getOrigin(), bx, floorY, bz, 1, ModBlocks.SPECTRAL_BLOCK, 0)) {
                    ((TileEntityExpiringSpellBlock) world.getTileEntity(bx, floorY, bz)).initialize(duration);
                    placed = true;
                }
            }
        }
        if (placed) SpellBehaviorEffects.playSound(context, "uraltezauber:spell.spectral_pathway", 1, 1);
        return placed;
    }

    /** Only from firm ground that isn't a pathway, into room ahead; nothing is drawn otherwise. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        int length = ResolvedSpellProfile.resolve(definition, profile.modifiers(notch))
            .scale(BuiltInSpellProperties.LENGTH, BuiltInSpellModifiers.RANGE, SpellRounding.FLOOR);
        if (length < 1 || length > 256) return Price.DIAL;
        String footing = refuseFooting(caster.worldObj, caster);
        if (footing != null) return Price.refused(footing);
        return wouldLay(caster.worldObj, caster, length) ? Price.DIAL
            : Price.refused("message.uraltezauber.cast.no_room");
    }
}
