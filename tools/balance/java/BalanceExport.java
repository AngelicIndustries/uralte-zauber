package industries.angelic.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import javax.imageio.ImageIO;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonObject;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.ChanneledSpells;
import industries.angelic.uraltezauber.common.magic.MagicChanneling;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.magic.MagicGrowth;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;
import industries.angelic.uraltezauber.config.MagicProgressionConfig;

/** Read resolved channels after optional integrations have registered their behaviors. */
@Mod(modid = "uzbalanceexport", version = "1", name = "UZ balance export")
public class BalanceExport {

    // Older snapshots predate the interface for target-dependent pricing.
    private static Class<?> pricingType() {
        try {
            return Class.forName("industries.angelic.uraltezauber.common.magic.PricedSpell");
        } catch (ClassNotFoundException absent) {
            return null;
        }
    }

    private final Class<?> pricing = pricingType();

    @Mod.EventHandler
    public void snapshot(FMLServerStartedEvent event) throws IOException {
        Path dir = Paths.get(System.getProperty("uz.balance.dir"));
        Files.createDirectories(dir);
        JsonObject db = new JsonObject();
        JsonArray spells = new JsonArray();
        for (SpellDefinition spell : SpellDataManager.current().values()) {
            if (spell.getId().equals(SpellIds.NONE) || !"uraltezauber".equals(spell.getId().getResourceDomain())) continue;
            ChannelProfile profile = ChanneledSpells.get(spell.getId());
            if (profile == null) {
                System.out.println("Skipping spell without a channel: " + spell.getId());
                continue;
            }
            spells.add(channel(spell, profile));
        }
        db.add("spells", spells);
        db.add("wands", wands());
        JsonArray days = new JsonArray();
        for (int day = 0; day <= 1000; day++) {
            JsonObject mage = new JsonObject();
            mage.addProperty("mana", MagicGrowth.valueAt(MagicConfig.startingReserve,
                MagicProgressionConfig.masterReserve, day) * MagicKnobsConfig.reserve);
            mage.addProperty("flow", MagicGrowth.valueAt(MagicConfig.startingOutflux,
                MagicProgressionConfig.masterOutflux, day) * MagicKnobsConfig.outflux);
            mage.addProperty("influx", MagicGrowth.valueAt(MagicConfig.startingInflux,
                MagicProgressionConfig.masterInflux, day) * MagicKnobsConfig.influx);
            days.add(mage);
        }
        db.add("days", days);
        db.addProperty("novice", MagicConfig.noviceWandConductivity * MagicKnobsConfig.wandConductivity);
        db.addProperty("maxStamina", MagicConfig.maxStamina);
        db.addProperty("stamina", MagicConfig.staminaPerOutflux * MagicKnobsConfig.staminaCost);
        db.addProperty("strain", MagicConfig.instabilityPerStrain);
        db.addProperty("composure", MagicConfig.composureStrain);
        db.addProperty("misfires", MagicKnobsConfig.misfires);
        db.addProperty("burst", MagicChanneling.wandBurstsAt());
        db.addProperty("hash", SpellDataManager.current().getHash());
        Files.write(dir.resolve("snapshot.json"), db.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("Exported " + spells.size() + " channels to " + dir);
    }

    private JsonObject channel(SpellDefinition spell, ChannelProfile profile) {
        JsonObject s = new JsonObject();
        s.addProperty("id", spell.getId().getResourcePath());
        s.addProperty("tier", spell.getTier().getSerializedName());
        s.addProperty("element", MagicElement.of(spell.getElement()).getSerializedName());
        s.addProperty("priced", pricing != null && pricing.isInstance(SpellCasting.behaviors().get(spell.getBehaviorId())));
        s.addProperty("ticks", profile.formationTicks());
        s.addProperty("held", profile.continuous());
        s.addProperty("sustained", profile.sustained());
        s.addProperty("instability", profile.instability());
        JsonArray costs = new JsonArray(), flux = new JsonArray(), upkeep = new JsonArray(), props = new JsonArray();
        for (int n = 0; n <= profile.topNotch(); n++) {
            costs.add(new JsonPrimitive(profile.cost(n)));
            flux.add(new JsonPrimitive(profile.requiredFlux(n)));
            upkeep.add(new JsonPrimitive(profile.upkeep(n)));
        }
        for (int i = 0; i < profile.propertyCount(); i++) {
            ChannelProfile.Property prop = profile.property(i);
            JsonObject p = new JsonObject();
            p.addProperty("key", prop.key());
            JsonArray values = new JsonArray();
            for (int n = 0; n <= profile.topNotch(); n++) values.add(new JsonPrimitive(prop.value(profile.value(i, n))));
            p.add("values", values);
            props.add(p);
        }
        s.add("cost", costs);
        s.add("flux", flux);
        s.add("upkeep", upkeep);
        s.add("props", props);
        return s;
    }

    private static BufferedImage texture(String domain, String path) {
        try (InputStream in = BalanceExport.class.getResourceAsStream("/assets/" + domain + "/" + path)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    private static JsonArray wands() throws IOException {
        JsonArray wands = new JsonArray();
        WandArtwork art = new WandArtwork(BalanceExport::texture);
        for (WandMaterial gem : WandMaterial.values()) {
            if (gem.tier == null) continue;
            for (WandMaterial rod : WandMaterial.values()) {
                if (rod.slot != 1) continue;
                for (WandMaterial cap : WandMaterial.values()) {
                    if (cap.slot != 0) continue;
                    WandParts parts = new WandParts(SpellElement.MAGIC, gem, rod, cap);
                    JsonObject wand = new JsonObject();
                    wand.addProperty("crystal", gem.id);
                    wand.addProperty("rod", rod.id);
                    wand.addProperty("pommel", cap.id);
                    wand.addProperty("mana", parts.mana());
                    wand.addProperty("flux", parts.flux());
                    wand.addProperty("conductivity", parts.conductivity());
                    wand.addProperty("risk", parts.misfireMultiplier());
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    ImageIO.write(art.wand(parts), "png", out);
                    wand.addProperty("icon", Base64.getEncoder().encodeToString(out.toByteArray()));
                    wands.add(wand);
                }
            }
        }
        return wands;
    }
}
