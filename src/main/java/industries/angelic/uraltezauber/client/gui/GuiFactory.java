package industries.angelic.uraltezauber.client.gui;

import net.minecraft.client.gui.GuiScreen;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiConfig;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiFactory;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.config.ArmourConfig;
import industries.angelic.uraltezauber.config.ClientConfig;
import industries.angelic.uraltezauber.config.DebugConfig;
import industries.angelic.uraltezauber.config.GameplayConfig;
import industries.angelic.uraltezauber.config.WorldgenConfig;

public class GuiFactory implements SimpleGuiFactory {

    @Override
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return ConfigGui.class;
    }

    public static final class ConfigGui extends SimpleGuiConfig {

        public ConfigGui(GuiScreen parent) throws ConfigException {
            super(
                parent,
                UralteZauber.MODID,
                UralteZauber.MODNAME,
                true,
                ClientConfig.class,
                GameplayConfig.class,
                ArmourConfig.class,
                WorldgenConfig.class,
                DebugConfig.class,
                industries.angelic.uraltezauber.config.MagicKnobsConfig.class,
                industries.angelic.uraltezauber.config.MagicConfig.class,
                industries.angelic.uraltezauber.config.MagicProgressionConfig.class);
        }
    }
}
