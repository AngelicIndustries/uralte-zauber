package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellEffectIds;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.transportation.TeleportationSpace;
import industries.angelic.uraltezauber.common.transportation.TetheredTeleport;
import industries.angelic.uraltezauber.compat.roguelike.WizardTrial;

/** Exact base behavior of Wizardry 1.12's Blink spell. */
public final class BlinkBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.blink";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        if (source == SpellCastSource.DISPENSER || !origin.hasCaster()) {
            return false;
        }
        return source == SpellCastSource.NPC ? origin.getCaster() instanceof EntityLiving
            : origin.getCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        return context.getSource() == SpellCastSource.NPC ? castNpc(context) : castPlayer(context, 0);
    }

    private static Landing landing(SpellCastContext context, EntityPlayer caster) {
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0 || !Double.isFinite(range)) return null;
        Vec3 destination = destination(context, caster, range);
        return destination == null ? null : land(caster, destination);
    }

    public static double wardCost(SpellCastContext context, EntityPlayer caster) {
        Landing landing = landing(context, caster);
        return landing == null ? 0 : WizardTrial.blinkCost(caster, landing.spot());
    }

    /** Recheck the actual landing against the mana paid. Scrolls cannot buy passage. */
    public static boolean castPlayer(SpellCastContext context, double paid) {
        if (!(context.getCaster() instanceof EntityPlayer caster)) return false;
        Landing landing = landing(context, caster);
        if (landing == null || WizardTrial.blinkCost(caster, landing.spot()) > paid) return false;

        double departureX = caster.posX;
        double departureY = caster.posY;
        double departureZ = caster.posZ;
        playSound(caster);
        Vec3 spot = landing.spot();
        TetheredTeleport.move(caster, landing.mount(), spot.xCoord, spot.yCoord, spot.zCoord);
        playSound(caster);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.BLINK, caster, departureX, departureY, departureZ);
        UralteZauberNetwork.sendSpellEntityEffect(SpellEffectIds.BLINK_ARRIVAL, caster);
        return true;
    }

    /** Where a player blinks to, and on what mount; a mount left behind is null. */
    @Desugar
    private record Landing(Entity mount, Vec3 spot) {}

    /** The space before the block a player's blink in this context strikes; null where it strikes none in reach. */
    private static Vec3 destination(SpellCastContext context, EntityPlayer caster, double range) {
        boolean water = TetheredTeleport.landsOnWater(TetheredTeleport.mount(caster));
        MovingObjectPosition hit = RayCasting.traceBlocks(context.getOrigin(), range, water, true)
            .getHit();
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return null;
        ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
        return Vec3.createVectorHelper(
            hit.blockX + side.offsetX + 0.5,
            hit.blockY + side.offsetY,
            hit.blockZ + side.offsetZ + 0.5);
    }

    /** Where the caster, and their mount if it can come along, would stand at a destination; null if nowhere. */
    private static Landing land(EntityPlayer caster, Vec3 destination) {
        Entity mount = TetheredTeleport.mount(caster);
        Vec3 safe = mount == null ? null : TetheredTeleport.find(caster, mount, destination);
        if (safe == null) {
            mount = null;
            // Sought for the caster's body moved there: a client's own player stands its yOffset below its posY
            safe = TeleportationSpace.find(caster, destination.addVector(0, caster.yOffset, 0));
        }
        return safe == null ? null : new Landing(mount, safe);
    }

    private static boolean castNpc(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityLiving caster)) {
            return false;
        }
        EntityLivingBase target = caster.getAttackTarget();
        if (target == null) {
            return false;
        }
        World world = context.getWorld();
        float angle = (float) (Math.atan2(target.posZ - caster.posZ, target.posX - caster.posX)
            + world.rand.nextDouble() * Math.PI);
        double radius = caster.getDistance(target.posX, target.posY, target.posZ) + world.rand.nextDouble() * 3;
        int x = MathHelper.floor_double(target.posX + MathHelper.sin(angle) * radius);
        int z = MathHelper.floor_double(target.posZ - MathHelper.cos(angle) * radius);
        Integer y = nearestFloor(world, caster, (int) radius);
        if (y == null) {
            return false;
        }

        if (!blocksMovement(world, x, y, z)) {
            y--;
        }
        if (blocksMovement(world, x, y + 1, z) || blocksMovement(world, x, y + 2, z)) {
            return false;
        }

        double departureX = caster.posX;
        double departureY = caster.posY;
        double departureZ = caster.posZ;
        playSound(caster);
        caster.setPositionAndUpdate(x + 0.5, y + 1, z + 0.5);
        playSound(caster);
        caster.swingItem();
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.BLINK, caster, departureX, departureY, departureZ);
        UralteZauberNetwork.sendSpellEntityEffect(SpellEffectIds.BLINK_ARRIVAL, caster);
        return true;
    }

    /** Ports getNearestFloor's lower-first, double-sided surface scan. */
    private static Integer nearestFloor(World world, EntityLiving caster, int range) {
        int x = MathHelper.floor_double(caster.posX);
        int originY = MathHelper.floor_double(caster.posY);
        int z = MathHelper.floor_double(caster.posZ);
        Integer surface = null;
        int currentBest = Integer.MAX_VALUE;
        for (int offset = -range; offset <= range && offset < currentBest; offset++) {
            int y = originY + offset;
            if (blocksMovement(world, x, y, z) && !blocksMovement(world, x, y + 1, z)) {
                surface = y + 1;
                currentBest = Math.abs(offset);
            }
        }
        return surface;
    }

    private static boolean blocksMovement(World world, int x, int y, int z) {
        Material material = world.getBlock(x, y, z)
            .getMaterial();
        return material.blocksMovement();
    }

    private static void playSound(EntityLivingBase caster) {
        caster.worldObj.playSoundAtEntity(caster, CAST_SOUND, 1, 1);
    }
}
