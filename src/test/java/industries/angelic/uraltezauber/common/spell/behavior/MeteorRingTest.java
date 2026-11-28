package industries.angelic.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataLoader;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

public class MeteorRingTest {

    @Test
    public void aimedMeteorStartsAtEyesAndFollowsAimAndRangeWithoutRayTracing() {
        var world = new SpellTestWorld(); // No chunks: launching must not require a block/sky target.
        var caster = new EntityPig(world);
        caster.setPosition(8, 65, -3);
        caster.rotationYaw = 37;
        caster.rotationPitch = -24;
        var definition = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
            .load(new File("build/no-ring-overrides"))
            .require(SpellIds.METEOR);
        var context = new SpellCastContext(
            caster,
            ResolvedSpellProfile.resolve(
                definition,
                SpellModifiers.builder()
                    .multiply(BuiltInSpellModifiers.RANGE, 1.5)
                    .build()),
            SpellCastSource.WAND);
        var meteor = MeteorBehavior.aimedMeteor(context, 3);
        assertNotNull(meteor);
        assertEquals(caster.posX, meteor.posX, 0);
        assertEquals(caster.posY + caster.getEyeHeight(), meteor.posY, 0);
        assertEquals(caster.posZ, meteor.posZ, 0);
        assertEquals(context.getDirection().xCoord * 3, meteor.motionX, 1.0E-6);
        assertEquals(context.getDirection().yCoord * 3, meteor.motionY, 1.0E-6);
        assertEquals(context.getDirection().zCoord * 3, meteor.motionZ, 1.0E-6);
        assertEquals(caster.getUniqueID(), meteor.getSpellOwnerId());
        NBTTagCompound nbt = new NBTTagCompound();
        meteor.writeToNBT(nbt);
        assertEquals(3, nbt.getFloat("blastStrength"), 0);
    }
}
