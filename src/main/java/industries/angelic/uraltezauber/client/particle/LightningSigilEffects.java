package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.entity.EntityLightningArcFX;
import industries.angelic.uraltezauber.common.entity.EntityLightningSigil;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Ambient sparks and official victim-to-victim arcs for Lightning Sigils. */
@SideOnly(Side.CLIENT)
public final class LightningSigilEffects {

    public static void spawnAmbient(EntityLightningSigil sigil) {
        IIcon[] animation = MagicMissileEffects.randomLightningAnimation(sigil.worldObj.rand);
        if (animation[0] == null) {
            return;
        }
        double radius = (0.5 + sigil.worldObj.rand.nextDouble() * 0.3) * sigil.getEffectRadius();
        double angle = sigil.worldObj.rand.nextDouble() * Math.PI * 2;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkFX(
                sigil.worldObj,
                sigil.posX + radius * Math.cos(angle),
                sigil.posY + 0.1,
                sigil.posZ + radius * Math.sin(angle),
                animation));
    }

    public static void spawnChain(double x, double y, double z, int[] secondaryTargetIds) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }
        Vec3 origin = Vec3.createVectorHelper(x, y, z);
        for (int entityId : secondaryTargetIds) {
            Entity entity = world.getEntityByID(entityId);
            if (!(entity instanceof EntityLivingBase target) || target.isDead) {
                continue;
            }
            Vec3 end = Vec3.createVectorHelper(target.posX, target.posY + target.height / 2, target.posZ);
            world.spawnEntityInWorld(
                new EntityLightningArcFX(
                    world,
                    origin,
                    end,
                    target,
                    null,
                    origin.distanceTo(end),
                    SpellIds.LIGHTNING_SIGIL));
            SparkBombEffects.spawnShockParticles(minecraft, world, end.xCoord, end.yCoord, end.zCoord);
        }
    }

    private LightningSigilEffects() {}
}
