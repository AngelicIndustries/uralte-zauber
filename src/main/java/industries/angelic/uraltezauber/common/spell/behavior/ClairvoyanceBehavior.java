package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentTranslation;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyancePath;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyancePathfinder;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyanceTarget;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.config.GameplayConfig;

public final class ClairvoyanceBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.clairvoyance";

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.getCaster() instanceof EntityPlayerMP;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return source != SpellCastSource.NPC && source != SpellCastSource.DISPENSER && supportsOrigin(origin);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayerMP player) || player.isSneaking()) {
            return false;
        }
        ClairvoyanceTarget target = PlayerSpellData.getOrCreate(player)
            .getClairvoyanceTarget();
        if (target == null || target.dimension() != player.dimension) {
            return false;
        }

        player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.clairvoyance.searching"));
        double resolvedRange = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        float range = (float) Math.min(Float.MAX_VALUE, resolvedRange);
        EntityZombie pathingEntity = new EntityZombie(context.getWorld());
        pathingEntity.setPosition(player.posX, player.posY, player.posZ);
        pathingEntity.onGround = true;

        ClairvoyancePath path = new ClairvoyancePathfinder()
            .findPath(context.getWorld(), pathingEntity, target, range, GameplayConfig.clairvoyancePathNodeBudget);
        if (path == null || !matches(path.finalPoint(), target)) {
            UralteZauberNetwork.sendStatusMessage(player, "spell.uraltezauber.clairvoyance.outofrange");
            return false;
        }

        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        context.getWorld()
            .playSoundAtEntity(player, CAST_SOUND, 1, 1);
        UralteZauberNetwork.sendClairvoyancePath(player, path, duration);
        return true;
    }

    private static boolean matches(ClairvoyancePath.Point point, ClairvoyanceTarget target) {
        return point.x() == target.x() && point.y() == target.y() && point.z() == target.z();
    }

    /**
     * Without a remembered place in this world there is no path to reveal, and nothing is drawn for it; only the server
     * knows the place.
     */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        if (!(caster instanceof EntityPlayerMP player)) return Price.DIAL;
        if (player.isSneaking()) return Price.refused("spell.uraltezauber.clairvoyance.sneak");
        ClairvoyanceTarget target = PlayerSpellData.getOrCreate(player)
            .getClairvoyanceTarget();
        if (target == null) return Price.refused("spell.uraltezauber.clairvoyance.undefined");
        if (target.dimension() != player.dimension)
            return Price.refused("spell.uraltezauber.clairvoyance.wrongdimension");
        return Price.DIAL;
    }
}
