package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.EntitySpellFangs;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.world.CollisionSurface;

public final class FangsBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        var context = RaySpellBehavior.lookAhead(caster, definition, profile, notch);
        return sites(context, (x, y, z, delay, angle) -> true) ? Price.DIAL
            : Price.refused("message.uraltezauber.cast.solid_ground");
    }

    @Override
    public boolean cast(SpellCastContext context) {
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Float.isFinite(damage)) return false;
        boolean spawned = sites(context, (x, y, z, delay, angle) -> spawn(context, x, y, z, damage, delay, angle));
        if (spawned) {
            SpellBehaviorEffects.playSound(context, "uraltezauber:spell.fangs", 1, 1);
            if (context.hasCaster()) UralteZauberNetwork.sendSpellEntityEffect(SpellIds.FANGS, context.requireCaster());
        }
        return spawned;
    }

    @FunctionalInterface
    public interface Site {

        boolean visit(double x, double y, double z, int delay, double angle);
    }

    public static void preview(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch,
        float partial, Site site) {
        sites(RaySpellBehavior.lookAhead(caster, definition, profile, notch, partial), site);
    }

    private static boolean sites(SpellCastContext context, Site site) {
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(range) || range < 1 || range > 128) return false;
        double x = context.getX(), y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY(),
            z = context.getZ();
        Vec3 direction = context.getDirection();
        if (context.getSource() == SpellCastSource.NPC) {
            if (!(context.getCaster() instanceof EntityLiving mob) || mob.getAttackTarget() == null) return false;
            var target = mob.getAttackTarget();
            direction = Vec3.createVectorHelper(target.posX - x, target.boundingBox.minY - y, target.posZ - z)
                .normalize();
        } else if (context.hasCaster()) direction = Vec3.createVectorHelper(direction.xCoord, 0, direction.zCoord)
            .normalize();
        boolean circle = context.getCaster() instanceof net.minecraft.entity.player.EntityPlayer player
            && player.isSneaking()
            && industries.angelic.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, industries.angelic.uraltezauber.common.item.ModItems.RING_EVOKER);
        if (!circle && direction.lengthVector() < 1e-6) return false;
        boolean spawned = false;
        if (circle) {
            for (int ring = 0; ring < 2; ring++) {
                int count = ring == 0 ? 5 : 8;
                double radius = ring == 0 ? 1.5 : 2.5;
                for (int i = 0; i < count; i++) {
                    double angle = i * Math.PI * 2 / count + (ring == 0 ? 0 : Math.PI * .4);
                    spawned |= place(
                        context,
                        site,
                        x + Math.cos(angle) * radius,
                        y,
                        z + Math.sin(angle) * radius,
                        ring * 3,
                        angle);
                }
            }
        } else for (int i = 0; i < (int) range; i++) {
            // Keep the NPC pattern. For wands the dial names the distance to the last bite.
            double step = context.getSource() == SpellCastSource.WAND ? range / (int) range : 1.25;
            double px = x + direction.xCoord * (i + 1) * step, py = y + direction.yCoord * (i + 1) * step,
                pz = z + direction.zCoord * (i + 1) * step;
            spawned |= place(context, site, px, py, pz, i, Math.atan2(direction.zCoord, direction.xCoord));
        }
        return spawned;
    }

    private static boolean place(SpellCastContext context, Site site, double x, double y, double z, int delay,
        double angle) {
        Double top = floor(context, x, y, z);
        return top != null && site.visit(x, top, z, delay, angle);
    }

    private static boolean spawn(SpellCastContext context, double x, double y, double z, float damage, int delay,
        double angle) {
        var fangs = new EntitySpellFangs(context.getWorld());
        fangs.initialize(context.getOwner(), x, y, z, delay + 23, .25, damage, 0);
        fangs.delay(delay);
        fangs.rotationYaw = (float) Math.toDegrees(angle);
        return context.getWorld()
            .spawnEntityInWorld(fangs);
    }

    private static Double floor(SpellCastContext context, double x, double y, double z) {
        var world = context.getWorld();
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z), by = MathHelper.floor_double(y);
        Double best = null;
        double distance = Double.MAX_VALUE;
        for (int dy = -5; dy <= 5; dy++) {
            int cy = by + dy;
            if (!world.blockExists(bx, cy, bz) || !world.blockExists(bx, cy + 1, bz)
                || !world.getBlock(bx, cy, bz)
                    .isNormalCube()
                || world.getBlock(bx, cy + 1, bz)
                    .getMaterial()
                    .blocksMovement()
                || !world.isRemote && !SpellProtections.canEditBlock(context.getOwner(), world, bx, cy, bz)) continue;
            Double top = CollisionSurface.topOfBlock(world, bx, cy, bz);
            if (top != null && Math.abs(top - y) < distance) {
                distance = Math.abs(top - y);
                best = top;
            }
        }
        return best;
    }
}
