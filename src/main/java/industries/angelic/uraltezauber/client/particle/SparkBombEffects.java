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
import industries.angelic.uraltezauber.client.render.FirebombShockwaves;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official Spark Bomb shock burst and chain arcs plus Uralte Zauber refraction. */
@SideOnly(Side.CLIENT)
public final class SparkBombEffects {

    private static final int SHOCK_PARTICLES = 8;
    private static final float REFRACTION_SCALE = 0.5F;

    public static void spawn(double x, double y, double z, float blastMultiplier, int[] secondaryTargetIds) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null) {
            return;
        }
        FirebombShockwaves.spawn(world, x, y, z, blastMultiplier * REFRACTION_SCALE);
        spawnShockParticles(minecraft, world, x, y, z);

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
                    SpellIds.SPARK_BOMB));
            spawnShockParticles(minecraft, world, end.xCoord, end.yCoord, end.zCoord);
        }
    }

    static void spawnShockParticles(Minecraft minecraft, World world, double x, double y, double z) {
        IIcon[] firstAnimation = MagicMissileEffects.lightningIcons();
        if (firstAnimation[0] == null) {
            return;
        }
        for (int index = 0; index < SHOCK_PARTICLES; index++) {
            double sparkX = x + world.rand.nextDouble() - 0.5;
            double sparkY = y + world.rand.nextDouble() - 0.5;
            double sparkZ = z + world.rand.nextDouble() - 0.5;
            IIcon[] animation = index == 0 ? firstAnimation : MagicMissileEffects.randomLightningAnimation(world.rand);
            minecraft.effectRenderer.addEffect(new EntityMagicSparkFX(world, sparkX, sparkY, sparkZ, animation));

            double smokeX = x + world.rand.nextDouble() - 0.5;
            double smokeY = y + world.rand.nextDouble() - 0.5;
            double smokeZ = z + world.rand.nextDouble() - 0.5;
            world.spawnParticle("largesmoke", smokeX, smokeY, smokeZ, 0, 0, 0);
        }
    }

    private SparkBombEffects() {}
}
