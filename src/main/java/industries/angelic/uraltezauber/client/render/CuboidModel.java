package industries.angelic.uraltezauber.client.render;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import industries.angelic.uraltezauber.UralteZauber;

/** Bakes the faces of a cuboid block model by texture, once per resource reload. */
public final class CuboidModel implements IResourceManagerReloadListener {

    public static final CuboidModel RECEPTACLE = new CuboidModel("receptacle");
    public static final CuboidModel WALL = new CuboidModel("wall_receptacle");
    private final ResourceLocation texture;
    private final ResourceLocation model;
    private Map<ResourceLocation, List<float[]>> batches;

    public CuboidModel(ResourceLocation model) {
        this.model = model;
        this.texture = null;
    }

    @Override
    public void onResourceManagerReload(IResourceManager manager) {
        batches = null;
    }

    public boolean draw() {
        if (batches == null) bake();
        Tessellator t = Tessellator.instance;
        for (var batch : batches.entrySet()) {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(batch.getKey());
            t.startDrawingQuads();
            for (float[] vertex : batch.getValue()) {
                t.setNormal(vertex[5], vertex[6], vertex[7]);
                t.addVertexWithUV(vertex[0], vertex[1], vertex[2], vertex[3], vertex[4]);
            }
            t.draw();
        }
        return !batches.isEmpty();
    }

    private ResourceLocation texture(JsonObject root, JsonObject face) {
        if (texture != null) return texture;
        String key = face.get("texture")
            .getAsString()
            .substring(1);
        String path = root.getAsJsonObject("textures")
            .get(key)
            .getAsString();
        return new ResourceLocation(
            model.getResourceDomain(),
            "textures/" + new ResourceLocation(path).getResourcePath() + ".png");
    }

    private void bake() {
        batches = new LinkedHashMap<>();
        try (InputStreamReader reader = new InputStreamReader(
            Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(model)
                .getInputStream(),
            StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(reader)
                .getAsJsonObject();
            JsonArray elements = root.getAsJsonArray("elements");
            for (JsonElement value : elements) {
                JsonObject part = value.getAsJsonObject();
                float[] from = numbers(part.getAsJsonArray("from")), to = numbers(part.getAsJsonArray("to"));
                JsonObject rotation = part.getAsJsonObject("rotation");
                for (Map.Entry<String, JsonElement> entry : part.getAsJsonObject("faces")
                    .entrySet()) {
                    JsonObject face = entry.getValue()
                        .getAsJsonObject();
                    List<float[]> result = batches.computeIfAbsent(texture(root, face), ignored -> new ArrayList<>());
                    float[][] points = facePoints(entry.getKey(), from, to);
                    float[] uv = numbers(face.getAsJsonArray("uv"));
                    int turn = face.has("rotation") ? face.get("rotation")
                        .getAsInt() / 90 : 0;
                    float[] normal = normal(entry.getKey());
                    rotate(normal, rotation, false);
                    for (int i = 0; i < 4; i++) {
                        rotate(points[i], rotation, true);
                        int corner = Math.floorMod(i + turn, 4);
                        result.add(
                            new float[] { points[i][0] / 16, points[i][1] / 16, points[i][2] / 16,
                                uv[corner < 2 ? 0 : 2] / 16, uv[corner == 0 || corner == 3 ? 1 : 3] / 16, normal[0],
                                normal[1], normal[2] });
                    }
                }
            }
        } catch (Exception exception) {
            batches.clear();
            UralteZauber.LOG.warn("Could not load block model {}", model, exception);
        }
    }

    private static float[] numbers(JsonArray array) {
        float[] result = new float[array.size()];
        for (int i = 0; i < result.length; i++) result[i] = array.get(i)
            .getAsFloat();
        return result;
    }

    private static float[] normal(String side) {
        return switch (side) {
            case "down" -> new float[] { 0, -1, 0 };
            case "up" -> new float[] { 0, 1, 0 };
            case "north" -> new float[] { 0, 0, -1 };
            case "south" -> new float[] { 0, 0, 1 };
            case "west" -> new float[] { -1, 0, 0 };
            default -> new float[] { 1, 0, 0 };
        };
    }

    private static float[][] facePoints(String side, float[] a, float[] b) {
        float x = a[0], y = a[1], z = a[2], X = b[0], Y = b[1], Z = b[2];
        return switch (side) {
            case "down" -> new float[][] { { x, y, Z }, { x, y, z }, { X, y, z }, { X, y, Z } };
            case "up" -> new float[][] { { x, Y, z }, { x, Y, Z }, { X, Y, Z }, { X, Y, z } };
            case "north" -> new float[][] { { X, Y, z }, { X, y, z }, { x, y, z }, { x, Y, z } };
            case "south" -> new float[][] { { x, Y, Z }, { x, y, Z }, { X, y, Z }, { X, Y, Z } };
            case "west" -> new float[][] { { x, Y, z }, { x, y, z }, { x, y, Z }, { x, Y, Z } };
            default -> new float[][] { { X, Y, Z }, { X, y, Z }, { X, y, z }, { X, Y, z } };
        };
    }

    private static void rotate(float[] point, JsonObject rotation, boolean translate) {
        if (rotation == null) return;
        double angle = Math.toRadians(
            rotation.get("angle")
                .getAsDouble());
        if (angle == 0) return;
        float[] origin = translate ? numbers(rotation.getAsJsonArray("origin")) : new float[3];
        int axis = "xyz".indexOf(
            rotation.get("axis")
                .getAsString());
        int u = (axis + 1) % 3, v = (axis + 2) % 3;
        double a = point[u] - origin[u], b = point[v] - origin[v];
        point[u] = origin[u] + (float) (a * Math.cos(angle) - b * Math.sin(angle));
        point[v] = origin[v] + (float) (a * Math.sin(angle) + b * Math.cos(angle));
    }

    private CuboidModel(String name) {
        texture = new ResourceLocation("uraltezauber", "textures/blocks/" + name + ".png");
        model = new ResourceLocation("uraltezauber", "models/" + name + ".json");
    }
}
