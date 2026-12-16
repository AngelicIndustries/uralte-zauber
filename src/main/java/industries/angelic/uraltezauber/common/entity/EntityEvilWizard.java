package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.monster.IMob;
import net.minecraft.world.World;

/** Hostile tower residents also count as monsters for other mobs and player spells. */
public final class EntityEvilWizard extends EntityWizard implements IMob {

    public EntityEvilWizard(World world) {
        super(world);
    }
}
