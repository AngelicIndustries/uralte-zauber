package org.fentanylsolutions.uraltezauber.client.render;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.Properties;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Live, persistent calibration for the point at which player-origin lightning leaves a wand icon. */
@SideOnly(Side.CLIENT)
public final class LightningWandTipTuning {

    static final float DEFAULT_X = 1.5F / 16;
    static final float DEFAULT_Y = 14.5F / 16;
    static final float DEFAULT_Z = -0.03125F;

    private static final double MIN_XY = -1;
    private static final double MAX_XY = 2;
    private static final double MIN_Z = -1;
    private static final double MAX_Z = 1;

    private static float x = DEFAULT_X;
    private static float y = DEFAULT_Y;
    private static float z = DEFAULT_Z;
    private static File tuningFile;

    public static void init(File configurationDirectory) {
        tuningFile = new File(new File(configurationDirectory, UralteZauber.MODID), "lightning-wand-tip.properties");
        reload();
        save();
    }

    public static float x() {
        return x;
    }

    public static float y() {
        return y;
    }

    public static float z() {
        return z;
    }

    public static void set(double newX, double newY, double newZ) {
        x = bounded(newX, MIN_XY, MAX_XY, "x");
        y = bounded(newY, MIN_XY, MAX_XY, "y");
        z = bounded(newZ, MIN_Z, MAX_Z, "z");
        save();
    }

    public static void add(double deltaX, double deltaY, double deltaZ) {
        x = clamped(x + deltaX, MIN_XY, MAX_XY);
        y = clamped(y + deltaY, MIN_XY, MAX_XY);
        z = clamped(z + deltaZ, MIN_Z, MAX_Z);
        save();
    }

    public static void reset() {
        x = DEFAULT_X;
        y = DEFAULT_Y;
        z = DEFAULT_Z;
        save();
    }

    public static void reload() {
        x = DEFAULT_X;
        y = DEFAULT_Y;
        z = DEFAULT_Z;
        if (tuningFile == null || !tuningFile.isFile()) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = new FileInputStream(tuningFile)) {
            properties.load(input);
            x = property(properties, "x", DEFAULT_X, MIN_XY, MAX_XY);
            y = property(properties, "y", DEFAULT_Y, MIN_XY, MAX_XY);
            z = property(properties, "z", DEFAULT_Z, MIN_Z, MAX_Z);
        } catch (IOException | IllegalArgumentException exception) {
            UralteZauber.LOG.warn("Unable to load lightning wand-tip tuning from {}", tuningFile, exception);
        }
    }

    public static void save() {
        if (tuningFile == null) {
            return;
        }
        File parent = tuningFile.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) {
            UralteZauber.LOG.warn("Unable to create lightning wand-tip tuning directory {}", parent);
            return;
        }
        Properties properties = new Properties();
        properties.setProperty("x", number(x));
        properties.setProperty("y", number(y));
        properties.setProperty("z", number(z));
        try (OutputStream output = new FileOutputStream(tuningFile)) {
            properties.store(output, "Uralte Zauber live lightning wand-tip calibration");
        } catch (IOException exception) {
            UralteZauber.LOG.warn("Unable to save lightning wand-tip tuning to {}", tuningFile, exception);
        }
    }

    public static String describe() {
        return String.format(Locale.ROOT, "x=%s y=%s z=%s", number(x), number(y), number(z));
    }

    public static String path() {
        return tuningFile == null ? "UNINITIALIZED" : tuningFile.getAbsolutePath();
    }

    private static float property(Properties properties, String name, float fallback, double minimum, double maximum) {
        String value = properties.getProperty(name);
        return value == null ? fallback : bounded(Double.parseDouble(value), minimum, maximum, name);
    }

    private static float bounded(double value, double minimum, double maximum, String name) {
        if (!Double.isFinite(value) || value < minimum || value > maximum) {
            throw new IllegalArgumentException(
                name + " must be between " + number(minimum) + " and " + number(maximum));
        }
        return (float) value;
    }

    private static float clamped(double value, double minimum, double maximum) {
        if (!Double.isFinite(value)) {
            return 0;
        }
        return (float) Math.max(minimum, Math.min(maximum, value));
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.6f", value);
    }

    private LightningWandTipTuning() {}
}
