package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Facing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellEffectIds;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.transportation.TeleportationSpace;
import industries.angelic.uraltezauber.common.transportation.TetheredTeleport;
import industries.angelic.uraltezauber.config.GameplayConfig;

/** Blink through thin walls without tunnelling through unbreakable or unloaded blocks. */
public final class PhaseStepBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        Landing landing = landing(context, player);
        if (landing == null) return false;
        double oldX = player.posX, oldY = player.posY, oldZ = player.posZ;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.phase_step", 1, 1);
        Vec3 spot = landing.spot();
        TetheredTeleport.move(player, landing.mount(), spot.xCoord, spot.yCoord, spot.zCoord);
        context.getWorld()
            .playSoundAtEntity(player, "uraltezauber:spell.phase_step", 1, 1);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.BLINK, player, oldX, oldY, oldZ);
        UralteZauberNetwork.sendSpellEntityEffect(SpellEffectIds.BLINK_ARRIVAL, player);
        return true;
    }

    /** Where a player phases to, and on what mount; a mount left behind is null. */
    @Desugar
    private record Landing(Entity mount, Vec3 spot) {}

    /**
     * Where a phase step in this context would take the caster: through the wall its ray strikes if it can, else before
     * it, or as far as it reaches through open air; null where it can't land.
     */
    private static Landing landing(SpellCastContext context, EntityPlayer player) {
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(range) || range <= 0 || range > 128) return null;
        World world = context.getWorld();
        MovingObjectPosition hit = RayCasting
            .traceBlocks(
                context.getOrigin(),
                range,
                TetheredTeleport.landsOnWater(TetheredTeleport.mount(player)),
                true)
            .getHit();
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            int side = hit.sideHit;
            int thickness = maximumThickness(
                context.getProfile()
                    .base(BuiltInSpellProperties.WALL_THICKNESS),
                context.getProfile()
                    .getModifiers()
                    .get(BuiltInSpellModifiers.RANGE),
                GameplayConfig.rangeIncreasePerLevel);
            if (side == 1) thickness++;
            for (int i = 0; i <= thickness; i++) {
                int x = hit.blockX - Facing.offsetsXForSide[side] * i;
                int y = hit.blockY - Facing.offsetsYForSide[side] * i;
                int z = hit.blockZ - Facing.offsetsZForSide[side] * i;
                if (!passableWall(world, x, y, z) || !passableWall(world, x, y + 1, z)) break;
                Landing through = land(world, player, Vec3.createVectorHelper(x + 0.5, y, z + 0.5));
                if (through != null) return through;
            }
            return land(
                world,
                player,
                Vec3.createVectorHelper(
                    hit.blockX + Facing.offsetsXForSide[side] + 0.5,
                    hit.blockY + Facing.offsetsYForSide[side],
                    hit.blockZ + Facing.offsetsZForSide[side] + 0.5));
        }
        Vec3 direction = context.getDirection();
        // From the caster's feet: a client's own player stands its yOffset below its posY
        return land(
            world,
            player,
            Vec3.createVectorHelper(
                player.posX + direction.xCoord * range,
                player.posY - player.yOffset + direction.yCoord * range,
                player.posZ + direction.zCoord * range));
    }

    static int maximumThickness(int base, double multiplier, double increment) {
        return Math.max(0, Math.min(64, base + (increment > 0 ? (int) ((multiplier - 1) / increment + 0.5) : 0)));
    }

    private static boolean passableWall(World world, int x, int y, int z) {
        return y >= 0 && y < world.getHeight()
            && world.blockExists(x, y, z)
            && (GameplayConfig.teleportThroughUnbreakableBlocks || world.getBlock(x, y, z)
                .getBlockHardness(world, x, y, z) >= 0);
    }

    /**
     * Where the caster, and their mount if it can come along, would stand at a destination; null if nowhere, or only
     * where they stand already.
     */
    private static Landing land(World world, EntityPlayer player, Vec3 destination) {
        int x = MathHelper.floor_double(destination.xCoord), y = MathHelper.floor_double(destination.yCoord),
            z = MathHelper.floor_double(destination.zCoord);
        if (y < 0 || y + player.height >= world.getHeight()
            || !world.checkChunksExist(x - 2, y, z - 2, x + 2, y + 3, z + 2)) return null;
        Entity mount = TetheredTeleport.mount(player);
        Vec3 safe = mount == null ? null : TetheredTeleport.find(player, mount, destination);
        if (safe == null) {
            mount = null;
            // Sought for the caster's body moved there: a client's own player stands its yOffset below its posY
            safe = TeleportationSpace.find(player, destination.addVector(0, player.yOffset, 0));
        }
        if (safe == null || player.getDistanceSq(safe.xCoord, safe.yCoord, safe.zCoord) < 0.01) return null;
        return new Landing(mount, safe);
    }

    /** Only where it can land, through a wall, before it or in the air ahead; nothing is drawn otherwise. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        SpellCastContext context = RaySpellBehavior.lookAhead(caster, definition, profile, notch);
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(range) || range <= 0 || range > 128) return Price.DIAL;
        return landing(context, caster) == null ? Price.refused("message.uraltezauber.cast.no_room") : Price.DIAL;
    }
}
