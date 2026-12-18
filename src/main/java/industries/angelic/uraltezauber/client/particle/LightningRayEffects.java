package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.entity.EntityLightningArcFX;

/** Official Lightning Ray tether and target spark presentation. */
@SideOnly(Side.CLIENT)
public final class LightningRayEffects {

    private static final int IMPACT_SPARKS_PER_TICK = 5;

    public static void spawnArc(Vec3 origin, Vec3 direction, double distance, int targetEntityId,
        EntityLivingBase trackedCaster) {
        spawnArc(
            origin,
            direction,
            distance,
            targetEntityId,
            trackedCaster,
            industries.angelic.uraltezauber.common.spell.SpellIds.LIGHTNING_RAY,
            1);
    }

    public static void spawnArc(Vec3 origin, Vec3 direction, double distance, int targetEntityId,
        EntityLivingBase trackedCaster, ResourceLocation spellId, float scale) {
        World world = Minecraft.getMinecraft().theWorld;
        if (world == null) {
            return;
        }
        Entity target = targetEntityId < 0 ? null : world.getEntityByID(targetEntityId);
        Vec3 end = origin
            .addVector(direction.xCoord * distance, direction.yCoord * distance, direction.zCoord * distance);
        var arc = new EntityLightningArcFX(world, origin, end, target, trackedCaster, distance, spellId);
        arc.widthScale = scale;
        world.spawnEntityInWorld(arc);
    }

    public static void spawnImpact(EntityLivingBase target) {
        IIcon[] firstAnimation = MagicMissileEffects.lightningIcons();
        if (firstAnimation[0] == null) {
            return;
        }
        World world = target.worldObj;
        Minecraft minecraft = Minecraft.getMinecraft();
        for (int index = 0; index < IMPACT_SPARKS_PER_TICK; index++) {
            double x = target.posX + (world.rand.nextDouble() - 0.5) * target.width;
            double y = target.boundingBox.minY + world.rand.nextDouble() * target.height;
            double z = target.posZ + (world.rand.nextDouble() - 0.5) * target.width;
            IIcon[] animation = MagicMissileEffects.randomLightningAnimation(world.rand);
            minecraft.effectRenderer.addEffect(new EntityMagicSparkFX(world, x, y, z, animation));
        }
    }

    private LightningRayEffects() {}
}
