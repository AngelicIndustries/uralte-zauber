package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Facing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock;
import industries.angelic.uraltezauber.common.tile.TileEntityMagicLight;

/**
 * Official block-only Light ray with a max-range free-air fallback.
 */
public final class LightBehavior implements SpellBehavior, PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.light";

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        if (origin.hasCaster()) {
            return source != SpellCastSource.NPC;
        }
        return source == SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0) {
            return false;
        }

        int[] cell = cell(context, range);
        int x = cell[0], y = cell[1], z = cell[2], placementSide = cell[3];
        if (!context.getWorld()
            .isAirBlock(x, y, z)
            || !SpellBlockPlacement.place(context.getOrigin(), x, y, z, placementSide, ModBlocks.MAGIC_LIGHT, 0)) {
            return false;
        }

        TileEntity tile = context.getWorld()
            .getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityMagicLight light)) {
            context.getWorld()
                .setBlockToAir(x, y, z);
            return false;
        }
        int lifetime = context.getCaster() instanceof EntityPlayer player
            && ArtefactAccess.isActive(player, ModItems.CHARM_LIGHT) ? TileEntityExpiringSpellBlock.PERMANENT
                : context.getProfile()
                    .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (lifetime == 0) {
            context.getWorld()
                .setBlockToAir(x, y, z);
            return false;
        }
        light.initialize(lifetime);
        playSound(context);
        return true;
    }

    /**
     * Where a light cast in this context goes, as x, y, z and the side it is set against: before the block its ray
     * strikes, else where the ray ends in the air.
     */
    private static int[] cell(SpellCastContext context, double range) {
        MovingObjectPosition hit = RayCasting.traceBlocks(context.getOrigin(), range, false, true)
            .getHit();
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) return new int[] {
            hit.blockX + Facing.offsetsXForSide[hit.sideHit], hit.blockY + Facing.offsetsYForSide[hit.sideHit],
            hit.blockZ + Facing.offsetsZForSide[hit.sideHit], hit.sideHit };
        Vec3 direction = context.getDirection();
        return new int[] { MathHelper.floor_double(context.getX() + direction.xCoord * range),
            MathHelper.floor_double(context.getY() + direction.yCoord * range),
            MathHelper.floor_double(context.getZ() + direction.zCoord * range), ForgeDirection.UP.ordinal() };
    }

    /** Only into air, and nothing is drawn for a cast at a spot something fills. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        SpellCastContext context = RaySpellBehavior.lookAhead(caster, definition, profile, notch);
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0 || !Double.isFinite(range)) return Price.DIAL;
        int[] cell = cell(context, range);
        return caster.worldObj.isAirBlock(cell[0], cell[1], cell[2]) ? Price.DIAL
            : Price.refused("message.uraltezauber.cast.occupied");
    }

    private static void playSound(SpellCastContext context) {
        float pitch = 1.2F + context.getWorld().rand.nextFloat() * 0.3F;
        if (context.hasCaster()) {
            context.getWorld()
                .playSoundAtEntity(context.requireCaster(), CAST_SOUND, 1, pitch);
        } else {
            context.getWorld()
                .playSoundEffect(context.getX(), context.getY(), context.getZ(), CAST_SOUND, 1, pitch);
        }
    }
}
