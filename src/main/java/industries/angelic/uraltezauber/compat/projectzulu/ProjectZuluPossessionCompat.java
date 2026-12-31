package industries.angelic.uraltezauber.compat.projectzulu;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.common.spell.Possession;

/**
 * Project Zulu's animals answer only a player's blow: hit by a creature someone steers with Possession, they would
 * flee from or go after the steering player's body, left standing elsewhere, and never fight back. Such a blow is
 * taken here as the player's, and an animal that chooses to fight turns on the body that struck it.
 */
public final class ProjectZuluPossessionCompat {

    /** How long an angered animal keeps the steered body as the one it fights, as vanilla keeps a revenge target. */
    private static final int GRUDGE_TICKS = 400;

    private final Class<?> animal;
    private final Method react, anger, flee;
    /** The body each animal fights, and until when. */
    private final Map<EntityLiving, Grudge> grudges = new WeakHashMap<>();

    @com.github.bsideup.jabel.Desugar
    private record Grudge(EntityLiving body, long until) {}

    public ProjectZuluPossessionCompat() throws ReflectiveOperationException {
        animal = Class.forName("com.stek101.projectzulu.common.mobs.entity.EntityGenericAnimal");
        react = animal.getDeclaredMethod("entityAttackedReaction", EntityPlayer.class);
        react.setAccessible(true);
        anger = animal.getMethod("getAngerLevel");
        flee = animal.getMethod("setFleeTick", int.class);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void hurt(LivingHurtEvent event) {
        if (event.entityLiving.worldObj.isRemote || !animal.isInstance(event.entityLiving)) return;
        if (!(event.source.getEntity() instanceof EntityLiving body)) return;
        EntityPlayer caster = Possession.controller(body);
        if (caster == null) return;
        EntityLiving struck = (EntityLiving) event.entityLiving;
        try {
            // It flees or grows angry, as at a player's blow
            react.invoke(struck, caster);
            if ((int) anger.invoke(struck) <= 0) return;
            // Angry, it fights the body that struck it, not the player's own left behind
            flee.invoke(struck, 0);
            struck.setAttackTarget(body);
            struck.setRevengeTarget(body);
            // Its attack keeps the target it began with until its path ends
            struck.getNavigator()
                .clearPathEntity();
            grudges.put(struck, new Grudge(body, struck.worldObj.getTotalWorldTime() + GRUDGE_TICKS));
        } catch (ReflectiveOperationException | ClassCastException exception) {
            // A Project Zulu that changed: the animal reacts as it always did
        }
    }

    /** While it stays angry, it keeps after the body, rather than falling back on the nearest player. */
    @SubscribeEvent
    public void update(LivingEvent.LivingUpdateEvent event) {
        if (event.entityLiving.worldObj.isRemote || !(event.entityLiving instanceof EntityLiving living)) return;
        Grudge grudge = grudges.get(living);
        if (grudge == null) return;
        try {
            if (living.worldObj.getTotalWorldTime() > grudge.until() || !grudge.body()
                .isEntityAlive() || (int) anger.invoke(living) <= 0) {
                grudges.remove(living);
                return;
            }
        } catch (ReflectiveOperationException | ClassCastException exception) {
            grudges.remove(living);
            return;
        }
        living.setRevengeTarget(grudge.body());
        if (living.getAttackTarget() != grudge.body()) living.setAttackTarget(grudge.body());
    }
}
