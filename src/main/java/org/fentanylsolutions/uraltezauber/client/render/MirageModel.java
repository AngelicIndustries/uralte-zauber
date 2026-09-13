package org.fentanylsolutions.uraltezauber.client.render;

import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;
import net.minecraft.client.model.TexturedQuad;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.mixininterfaces.IMirageModelBox;
import org.lwjgl.opengl.GL11;

/** Shader-compatible geometry distortion: keep the active pack, its lighting, depth and entity material intact. */
public final class MirageModel {

    private static final Map<ModelBox, float[]> MESHES = new WeakHashMap<>();
    private static Context active;

    @com.github.bsideup.jabel.Desugar
    public record Context(double time, int seed) {}

    public static Context enter(EntityLivingBase entity, float partial, boolean enabled) {
        Context previous = active;
        active = enabled ? new Context(entity.ticksExisted + partial, entity.getEntityId()) : null;
        return previous;
    }

    public static void restore(Context previous) {
        active = previous;
    }

    /** Replaces only vanilla cuboid draws while preserving the usual model-part transforms and child hierarchy. */
    public static boolean render(ModelRenderer part, float scale, boolean rotationOnly) {
        if (active == null) return false;
        // Leave custom ModelBox implementations to their own renderer rather than losing non-cuboid geometry.
        for (Object value : part.cubeList) if (value.getClass() != ModelBox.class) return false;
        if (part.isHidden || !part.showModel) return true;
        GL11.glPushMatrix();
        try {
            if (!rotationOnly) GL11.glTranslatef(part.offsetX, part.offsetY, part.offsetZ);
            GL11.glTranslatef(part.rotationPointX * scale, part.rotationPointY * scale, part.rotationPointZ * scale);
            if (!rotationOnly) GL11.glRotatef(part.rotateAngleZ * 180 / (float) Math.PI, 0, 0, 1);
            GL11.glRotatef(part.rotateAngleY * 180 / (float) Math.PI, 0, 1, 0);
            GL11.glRotatef(part.rotateAngleX * 180 / (float) Math.PI, 1, 0, 0);
            if (rotationOnly) GL11.glRotatef(part.rotateAngleZ * 180 / (float) Math.PI, 0, 0, 1);
            if (!part.cubeList.isEmpty()) {
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                for (Object value : part.cubeList) {
                    ModelBox box = (ModelBox) value;
                    float[] mesh = MESHES.computeIfAbsent(box, b -> mesh(((IMirageModelBox) b).uraltezauber$quads()));
                    for (int i = 0; i < mesh.length; i += 8) {
                        double height = (mesh[i + 1] + part.rotationPointY) * scale;
                        double shift = displacement(height, active.time(), active.seed());
                        float shimmer = (float) (.92 + .08 * Math.sin(height * 16 - active.time() * .2));
                        t.setColorOpaque_F(.82F * shimmer, .92F * shimmer, 1);
                        t.setNormal(mesh[i + 5], mesh[i + 6], mesh[i + 7]);
                        t.addVertexWithUV(
                            mesh[i] * scale + shift,
                            mesh[i + 1] * scale,
                            mesh[i + 2] * scale + shift * .35,
                            mesh[i + 3],
                            mesh[i + 4]);
                    }
                }
                t.draw();
            }
            if (!rotationOnly && part.childModels != null)
                for (Object child : part.childModels) ((ModelRenderer) child).render(scale);
        } finally {
            GL11.glPopMatrix();
        }
        return true;
    }

    static double displacement(double height, double time, int seed) {
        double wave = Math.sin(height * 8 + time * .16 + seed) * .025;
        int phase = Math.floorMod((int) Math.floor(time) + seed, 53);
        // Brief horizontal tears, not whole-body jumps. All render passes use the same time/seed.
        if (phase < 3) wave += Math.sin(Math.floor(height * 9) * 17 + seed) * .065 * (1 - phase / 3.0);
        return wave;
    }

    static float[] mesh(TexturedQuad[] quads) {
        var vertices = new ArrayList<Float>();
        for (TexturedQuad quad : quads) {
            PositionTextureVertex[] p = quad.vertexPositions;
            var a = p[1].vector3D.subtract(p[0].vector3D);
            var b = p[1].vector3D.subtract(p[2].vector3D);
            var normal = b.crossProduct(a)
                .normalize();
            boolean alongU = Math.abs(p[1].vector3D.yCoord - p[0].vector3D.yCoord) > .001;
            double span = Math.max(
                Math.abs(p[1].vector3D.yCoord - p[0].vector3D.yCoord),
                Math.abs(p[3].vector3D.yCoord - p[0].vector3D.yCoord));
            int cuts = Math.max(1, Math.min(8, (int) Math.ceil(span / 2)));
            for (int strip = 0; strip < cuts; strip++) for (int corner = 0; corner < 4; corner++) {
                double u = corner == 1 || corner == 2 ? 1 : 0, v = corner >= 2 ? 1 : 0;
                if (alongU) u = (strip + u) / cuts;
                else v = (strip + v) / cuts;
                double[] weights = { (1 - u) * (1 - v), u * (1 - v), u * v, (1 - u) * v };
                double x = 0, y = 0, z = 0, tx = 0, ty = 0;
                for (int k = 0; k < 4; k++) {
                    x += p[k].vector3D.xCoord * weights[k];
                    y += p[k].vector3D.yCoord * weights[k];
                    z += p[k].vector3D.zCoord * weights[k];
                    tx += p[k].texturePositionX * weights[k];
                    ty += p[k].texturePositionY * weights[k];
                }
                for (double value : new double[] { x, y, z, tx, ty, normal.xCoord, normal.yCoord, normal.zCoord })
                    vertices.add((float) value);
            }
        }
        float[] result = new float[vertices.size()];
        for (int i = 0; i < result.length; i++) result[i] = vertices.get(i);
        return result;
    }

    private MirageModel() {}
}
