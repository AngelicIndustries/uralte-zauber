package industries.angelic.uraltezauber.client.render;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Gives each statue back the part angles its own last frame left in a shared model. Some models pose a part after
 * drawing it (Wild Mobs' butterfly sets its wings' flap after rendering them), so the next entity drawn with that
 * model inherits the angle; a statue would flap along with every live butterfly around it.
 */
@SideOnly(Side.CLIENT)
public final class StatueModelPose {

    private static final int FIELDS = 9;
    private static final Map<EntityLivingBase, Held> HELD = new WeakHashMap<>();

    /** Restores what this statue's last frame left in {@code model}, before the model poses itself again. */
    public static void restore(EntityLivingBase entity, ModelBase model) {
        Held held = HELD.get(entity);
        if (held == null || model == null
            || held.model != model
            || model.boxList == null
            || held.values.length != model.boxList.size() * FIELDS) return;
        List<ModelRenderer> parts = model.boxList;
        float[] values = held.values;
        for (int index = 0, offset = 0; index < parts.size(); index++, offset += FIELDS) {
            ModelRenderer part = parts.get(index);
            if (part == null) continue;
            part.rotateAngleX = values[offset];
            part.rotateAngleY = values[offset + 1];
            part.rotateAngleZ = values[offset + 2];
            part.rotationPointX = values[offset + 3];
            part.rotationPointY = values[offset + 4];
            part.rotationPointZ = values[offset + 5];
            part.offsetX = values[offset + 6];
            part.offsetY = values[offset + 7];
            part.offsetZ = values[offset + 8];
        }
    }

    /** Records what this frame left in {@code model}, for {@link #restore} next frame. */
    public static void capture(EntityLivingBase entity, ModelBase model) {
        List<ModelRenderer> parts = model == null ? null : model.boxList;
        if (parts == null || parts.isEmpty()) {
            HELD.remove(entity);
            return;
        }
        Held held = HELD.get(entity);
        if (held == null || held.model != model || held.values.length != parts.size() * FIELDS) {
            held = new Held(model, new float[parts.size() * FIELDS]);
            HELD.put(entity, held);
        }
        float[] values = held.values;
        for (int index = 0, offset = 0; index < parts.size(); index++, offset += FIELDS) {
            ModelRenderer part = parts.get(index);
            if (part == null) continue;
            values[offset] = part.rotateAngleX;
            values[offset + 1] = part.rotateAngleY;
            values[offset + 2] = part.rotateAngleZ;
            values[offset + 3] = part.rotationPointX;
            values[offset + 4] = part.rotationPointY;
            values[offset + 5] = part.rotationPointZ;
            values[offset + 6] = part.offsetX;
            values[offset + 7] = part.offsetY;
            values[offset + 8] = part.offsetZ;
        }
    }

    public static void forget(EntityLivingBase entity) {
        HELD.remove(entity);
    }

    private static final class Held {

        private final ModelBase model;
        private final float[] values;

        private Held(ModelBase model, float[] values) {
            this.model = model;
            this.values = values;
        }
    }

    private StatueModelPose() {}
}
