package industries.angelic.uraltezauber.common.wand;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumMap;
import java.util.Locale;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.common.item.ItemMagicCrystal;
import industries.angelic.uraltezauber.common.item.ItemWandPart;
import industries.angelic.uraltezauber.common.item.ModItems;

/** One physical position per material. The crystal's colour is independent of its grade. */
public enum WandMaterial {

    GOLD(0),
    IRON(0),
    COPPER(0),
    OAK(1),
    SPRUCE(1),
    BLAZE(1),
    EMERALD(1),
    AMETHYST(1),
    DIAMOND(1),
    SHARD(SpellTier.NOVICE),
    CRYSTAL(SpellTier.APPRENTICE),
    GRAND(SpellTier.ADVANCED),
    PRISMATIC(SpellTier.MASTER),
    STAR(0),
    VALKYRIE(0),
    STARFIRE(1),
    FIERY(1),
    FINALITY(1),
    DEBUG_PROGRESSION(1);

    public final int slot;
    public final SpellTier tier;
    public final String id = name().toLowerCase(Locale.ROOT);

    WandMaterial(int slot) {
        this.slot = slot;
        tier = null;
    }

    WandMaterial(SpellTier tier) {
        this.tier = tier;
        slot = 2;
    }

    public static WandMaterial grade(SpellTier tier) {
        return switch (tier) {
            case NOVICE -> SHARD;
            case APPRENTICE -> CRYSTAL;
            case ADVANCED -> GRAND;
            case MASTER -> PRISMATIC;
        };
    }

    public static WandMaterial of(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return null;
        if (stack.getItem() == Items.blaze_rod) return BLAZE;
        if (stack.getItem() == ModItems.CRYSTAL_SHARD) return SHARD;
        if (stack.getItem() == ModItems.MAGIC_CRYSTAL) return CRYSTAL;
        if (stack.getItem() == ModItems.GRAND_CRYSTAL) return GRAND;
        return stack.getItem() instanceof ItemWandPart part ? part.material : null;
    }

    public ItemStack stack(SpellElement element) {
        if (this == BLAZE) return new ItemStack(Items.blaze_rod);
        if (this == CRYSTAL) return ModItems.MAGIC_CRYSTAL.createStack(element);
        if (this == SHARD && element == SpellElement.MAGIC) return new ItemStack(ModItems.CRYSTAL_SHARD);
        if (this == GRAND && element == SpellElement.MAGIC) return new ItemStack(ModItems.GRAND_CRYSTAL);
        return new ItemStack(
            ModItems.WAND_PARTS.get(this),
            1,
            tier == null ? 0 : ItemMagicCrystal.metadataFor(element));
    }

    public static class Stats {

        public final int mana, flux;
        public final double conductivity, stability, prismaticBonus;

        Stats(JsonObject data) {
            mana = data.get("mana")
                .getAsBigDecimal()
                .intValueExact();
            flux = data.get("flux")
                .getAsBigDecimal()
                .intValueExact();
            conductivity = data.get("conductivity")
                .getAsDouble();
            prismaticBonus = data.has("prismaticBonus") ? data.get("prismaticBonus")
                .getAsDouble() : 0;
            stability = data.get("stability")
                .getAsDouble();
            if (mana < 1 || mana > 10000000
                || flux < 1
                || flux > mana
                || !Double.isFinite(conductivity)
                || conductivity <= 0
                || !Double.isFinite(prismaticBonus)
                || prismaticBonus < 0
                || !Double.isFinite(stability)
                || Math.abs(stability) > 100)
                throw new IllegalArgumentException("Invalid wand material stats: " + data);
        }
    }

    private static final String FILE = "wand_parts.json";
    private static final EnumMap<WandMaterial, Stats> DEFAULTS = load(null);
    private static EnumMap<WandMaterial, Stats> local = DEFAULTS;
    private static volatile EnumMap<WandMaterial, Stats> stats = local;

    /** Mirror the host's balancing on the client for previews, without rewriting its pack configuration. */
    public static String snapshot() {
        JsonObject json = new JsonObject();
        Gson gson = new Gson();
        local.forEach((material, values) -> json.add(material.id, gson.toJsonTree(values)));
        return json.toString();
    }

    public static void remote(String data) {
        stats = data == null ? local
            : parse(
                new JsonParser().parse(data)
                    .getAsJsonObject(),
                DEFAULTS);
    }

    public Stats stats() {
        return stats.get(this);
    }

    public static void prepare(File config) {
        File override = new File(new File(config, "uraltezauber"), FILE);
        local = override.isFile() ? load(override) : DEFAULTS;
        stats = local;
    }

    private static EnumMap<WandMaterial, Stats> load(File file) {
        try (
            InputStream stream = file == null ? WandMaterial.class.getResourceAsStream("/assets/uraltezauber/" + FILE)
                : Files.newInputStream(file.toPath());
            InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return parse(
                new JsonParser().parse(reader)
                    .getAsJsonObject(),
                file == null ? null : DEFAULTS);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot load " + (file == null ? FILE : file), e);
        }
    }

    private static EnumMap<WandMaterial, Stats> parse(JsonObject json, EnumMap<WandMaterial, Stats> defaults) {
        EnumMap<WandMaterial, Stats> result = new EnumMap<>(WandMaterial.class);
        for (WandMaterial material : values()) {
            // Existing packs may predate the rare parts and the debug rod. The bundled file must still be complete.
            if (!json.has(material.id)) {
                if (defaults == null || (material != DEBUG_PROGRESSION && defaults.get(material).prismaticBonus == 0))
                    throw new IllegalArgumentException("Missing " + material.id);
                result.put(material, defaults.get(material));
                continue;
            }
            result.put(material, new Stats(json.getAsJsonObject(material.id)));
        }
        return result;
    }
}
