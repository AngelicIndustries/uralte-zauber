package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.EntitySpellTotem;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.MagicConfig;

/**
 * Font of Mana, cast on one of the caster's totems: a ring opens on the ground around it, and the caster and their
 * allies standing in it take in a share of the harm the totem deals as mana, within their influx. It lasts while it is
 * paid for, or until the totem goes.
 */
public final class FontOfManaBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() != null && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase caster = context.getCaster();
        if (caster == null) return false;
        double range = context.getProfile()
            .base(BuiltInSpellProperties.RANGE);
        EntitySpellTotem totem = aimedTotem(caster, range);
        if (totem == null) {
            if (caster instanceof EntityPlayerMP player)
                UralteZauberNetwork.sendStatusMessage(player, "message.uraltezauber.font_of_mana.no_totem");
            return false;
        }
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        double share = context.getProfile()
            .base(BuiltInSpellProperties.MANA_LEECH) / 100;
        boolean sustained = SustainedCasts.raisingPlayer() == caster;
        int generation = totem.layFont(radius, share, sustained);
        if (sustained) SustainedCasts.claim(caster.getUniqueID(), new FontPart(totem, generation));
        UralteZauberNetwork.sendSpellAreaEffect(
            SpellIds.FONT_OF_MANA,
            totem.worldObj,
            totem.posX,
            totem.posY + .5,
            totem.posZ,
            radius);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.font_of_mana", 1, 1);
        return true;
    }

    /** It costs only its dial, and nothing at all without a totem to lay it on. */
    @Override
    public Price price(EntityPlayer caster, industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        ChannelProfile profile, int notch) {
        return aimedTotem(caster, profile.reach(notch)) == null
            ? Price.refused("message.uraltezauber.font_of_mana.no_totem")
            : Price.DIAL;
    }

    /** The caster's own totem nearest along their look, within {@code range} and short of a wall, or null. */
    public static EntitySpellTotem aimedTotem(EntityLivingBase caster, double range) {
        Vec3 eyes = Vec3.createVectorHelper(caster.posX, caster.posY + caster.getEyeHeight(), caster.posZ);
        if (caster instanceof EntityPlayer && caster.worldObj.isRemote) eyes = caster.getPosition(1);
        Vec3 look = caster.getLook(1);
        Vec3 end = eyes.addVector(look.xCoord * range, look.yCoord * range, look.zCoord * range);
        MovingObjectPosition wall = caster.worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(eyes.xCoord, eyes.yCoord, eyes.zCoord),
            Vec3.createVectorHelper(end.xCoord, end.yCoord, end.zCoord));
        double limit = wall == null || wall.hitVec == null ? range : eyes.distanceTo(wall.hitVec) + 0.3;
        EntitySpellTotem nearest = null;
        double nearestAt = Double.MAX_VALUE;
        AxisAlignedBB around = caster.boundingBox.expand(range, range, range);
        for (Object object : caster.worldObj.getEntitiesWithinAABB(EntitySpellTotem.class, around)) {
            EntitySpellTotem totem = (EntitySpellTotem) object;
            if (totem.isDead || !caster.getUniqueID()
                .equals(totem.getSpellOwnerId())) continue;
            MovingObjectPosition hit = totem.boundingBox.expand(0.4, 0.4, 0.4)
                .calculateIntercept(eyes, end);
            if (hit == null) continue;
            double at = eyes.distanceTo(hit.hitVec);
            if (at <= limit && at < nearestAt) {
                nearestAt = at;
                nearest = totem;
            }
        }
        return nearest;
    }

    /** A Font of Mana on a totem, as part of the sustained cast that laid it. */
    private static final class FontPart implements SustainedCasts.Part {

        private final EntitySpellTotem totem;
        private final int generation;

        private FontPart(EntitySpellTotem totem, int generation) {
            this.totem = totem;
            this.generation = generation;
        }

        @Override
        public boolean stands() {
            return !totem.isDead && totem.holdsFont(generation);
        }

        @Override
        public void release() {
            totem.liftFont(generation);
        }

        @Override
        public boolean inReach(EntityPlayer caster) {
            double tether = MagicConfig.sustainedTetherBlocks;
            return caster.worldObj == totem.worldObj
                && caster.getDistanceSq(totem.posX, totem.posY, totem.posZ) <= tether * tether;
        }

        @Override
        public Object subject() {
            return totem;
        }

        @Override
        public boolean placed() {
            return true;
        }

        @Override
        public Object shown() {
            return totem;
        }
    }
}
