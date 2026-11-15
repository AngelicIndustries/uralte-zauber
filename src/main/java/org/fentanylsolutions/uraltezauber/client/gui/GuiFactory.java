package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.gui.GuiScreen;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.config.ArmourConfig;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.fentanylsolutions.uraltezauber.config.DebugConfig;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.config.WorldgenConfig;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiConfig;
import com.gtnewhorizon.gtnhlib.config.SimpleGuiFactory;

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
                org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig.class,
                org.fentanylsolutions.uraltezauber.config.MagicConfig.class,
                org.fentanylsolutions.uraltezauber.config.FireballConfig.class,
                org.fentanylsolutions.uraltezauber.config.ForcefieldConfig.class,
                org.fentanylsolutions.uraltezauber.config.MagicStageConfig.class,
                org.fentanylsolutions.uraltezauber.config.MagicProgressionConfig.class);
        }
    }
}
