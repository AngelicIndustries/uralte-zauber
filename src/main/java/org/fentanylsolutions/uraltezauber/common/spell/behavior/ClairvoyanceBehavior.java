package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentTranslation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyancePath;
import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyancePathfinder;
import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyanceTarget;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

public final class ClairvoyanceBehavior implements SpellBehavior {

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
        if (target == null) {
            player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.clairvoyance.undefined"));
            return false;
        }
        if (target.dimension() != player.dimension) {
            player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.clairvoyance.wrongdimension"));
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
            player.addChatMessage(new ChatComponentTranslation("spell.uraltezauber.clairvoyance.outofrange"));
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
}
