package industries.angelic.uraltezauber.mixins.early;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.uraltezauber.client.render.LivingMaterialRenderContext;
import industries.angelic.uraltezauber.client.render.StatuePoseCache;
import industries.angelic.uraltezauber.client.render.StatueSkins;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;
import industries.angelic.uraltezauber.common.statue.StatueMaterial;

/**
 * Draws a statue's whole render call in its material, not only the main model: some renderers draw part of the body
 * themselves around it, as MobRewind's anaconda draws its segments after its head.
 */
@Mixin(RenderManager.class)
public abstract class MixinRenderManagerStatueMaterial {

    @WrapOperation(
        method = "func_147939_a",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/Render;doRender(Lnet/minecraft/entity/Entity;DDDFF)V"))
    private void uraltezauber$statueMaterial(Render render, Entity entity, double x, double y, double z, float yaw,
        float partial, Operation<Void> original) {
        double[] frame = entity instanceof EntityLivingBase living && FrozenEntityState.isFrozen(living)
            ? StatuePoseCache.drawnFrame(living)
            : null;
        if (frame == null) {
            uraltezauber$drawInMaterial(render, entity, x, y, z, yaw, partial, original);
            return;
        }
        // Drawn where it is, but its renderer reads it as where it last updated: what it keeps in the world's frame
        // stays with its body. Its parts go along, so a renderer drawing their boxes (F3+B) still draws them true.
        double dx = frame[0] - entity.posX, dy = frame[1] - entity.posY, dz = frame[2] - entity.posZ;
        List<Entity> moved = new ArrayList<>();
        moved.add(entity);
        moved.addAll(MultipartEntitySupport.ownedParts((EntityLivingBase) entity));
        double[][] saved = new double[moved.size()][];
        for (int i = 0; i < saved.length; i++) {
            Entity e = moved.get(i);
            AxisAlignedBB box = e.boundingBox;
            saved[i] = new double[] { e.posX, e.posY, e.posZ, e.prevPosX, e.prevPosY, e.prevPosZ, e.lastTickPosX,
                e.lastTickPosY, e.lastTickPosZ, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ };
            double[] v = saved[i];
            e.posX = v[0] + dx;
            e.posY = v[1] + dy;
            e.posZ = v[2] + dz;
            // The statue itself rests, not interpolating from where it was a tick ago
            e.prevPosX = e.lastTickPosX = (e == entity ? v[0] : v[6]) + dx;
            e.prevPosY = e.lastTickPosY = (e == entity ? v[1] : v[7]) + dy;
            e.prevPosZ = e.lastTickPosZ = (e == entity ? v[2] : v[8]) + dz;
            box.setBounds(v[9] + dx, v[10] + dy, v[11] + dz, v[12] + dx, v[13] + dy, v[14] + dz);
        }
        try {
            uraltezauber$drawInMaterial(render, entity, x, y, z, yaw, partial, original);
        } finally {
            for (int i = 0; i < saved.length; i++) {
                Entity e = moved.get(i);
                double[] v = saved[i];
                e.posX = v[0];
                e.posY = v[1];
                e.posZ = v[2];
                e.prevPosX = v[3];
                e.prevPosY = v[4];
                e.prevPosZ = v[5];
                e.lastTickPosX = v[6];
                e.lastTickPosY = v[7];
                e.lastTickPosZ = v[8];
                e.boundingBox.setBounds(v[9], v[10], v[11], v[12], v[13], v[14]);
            }
        }
    }

    private void uraltezauber$drawInMaterial(Render render, Entity entity, double x, double y, double z, float yaw,
        float partial, Operation<Void> original) {
        StatueMaterial material = entity instanceof EntityLivingBase living ? StatueSkins.material(living)
            : StatueMaterial.NONE;
        ResourceLocation pattern = StatueSkins.pattern(material);
        if (pattern == null) {
            original.call(render, entity, x, y, z, yaw, partial);
            return;
        }
        int tint = StatueSkins.tint(material);
        int width = render instanceof MixinRendererLivingEntityModelAccessor living
            ? StatueSkins.textureWidth(living.uraltezauber$getMainModel())
            : 0;
        boolean invisible = entity.isInvisible();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        LivingMaterialRenderContext.pushMaterial(pattern, false, width, tint);
        try {
            if (tint >>> 24 < 255) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            if (invisible) entity.setInvisible(false);
            original.call(render, entity, x, y, z, yaw, partial);
        } finally {
            if (invisible) entity.setInvisible(true);
            LivingMaterialRenderContext.pop();
            GL11.glPopAttrib();
        }
    }
}
