package org.fentanylsolutions.uraltezauber.client.render;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Live, persistent calibration values for the ready-wand helix. */
@SideOnly(Side.CLIENT)
public final class WandHelixTuning {

    private static final int COORDINATE_VERSION = 2;

    public static final List<String> PARAMETER_NAMES = Arrays.asList(
        "x",
        "y",
        "z",
        "length",
        "radius",
        "depth",
        "size",
        "count",
        "turns",
        "speed",
        "axis",
        "phase",
        "nearScale",
        "backAlpha",
        "frontAlpha",
        "occlusion");

    private static final Profile FIRST_PERSON_DEFAULTS = new Profile();
    private static final Profile THIRD_PERSON_DEFAULTS = new Profile();
    private static final Profile FIRST_PERSON = FIRST_PERSON_DEFAULTS.copy();
    private static final Profile THIRD_PERSON = THIRD_PERSON_DEFAULTS.copy();

    private static File tuningFile;

    static {
        FIRST_PERSON_DEFAULTS.x = 0.04;
        FIRST_PERSON_DEFAULTS.y = -0.03;
        FIRST_PERSON_DEFAULTS.z = 0;
        FIRST_PERSON_DEFAULTS.length = 0.2;
        FIRST_PERSON_DEFAULTS.radius = 0.3;
        FIRST_PERSON_DEFAULTS.depth = 0.12;
        FIRST_PERSON_DEFAULTS.size = 0.15;
        FIRST_PERSON_DEFAULTS.count = 10;
        FIRST_PERSON_DEFAULTS.turns = 2;
        FIRST_PERSON_DEFAULTS.speed = 1;
        FIRST_PERSON_DEFAULTS.axis = 102;
        FIRST_PERSON_DEFAULTS.phase = 0;
        FIRST_PERSON_DEFAULTS.nearScale = 0.22;
        FIRST_PERSON_DEFAULTS.backAlpha = 1;
        FIRST_PERSON_DEFAULTS.frontAlpha = 0.92;
        FIRST_PERSON_DEFAULTS.occlusion = true;
        FIRST_PERSON.copyFrom(FIRST_PERSON_DEFAULTS);

        THIRD_PERSON_DEFAULTS.copyFrom(FIRST_PERSON_DEFAULTS);
        THIRD_PERSON.copyFrom(THIRD_PERSON_DEFAULTS);
    }

    public static void init(File configurationDirectory) {
        tuningFile = new File(new File(configurationDirectory, UralteZauber.MODID), "wand-helix-tuning.properties");
        reload();
        save();
    }

    public static Profile get(View view) {
        return view == View.FIRST ? FIRST_PERSON : THIRD_PERSON;
    }

    public static Profile get(int thirdPersonView) {
        return thirdPersonView == 0 ? FIRST_PERSON : THIRD_PERSON;
    }

    /** Both held-item views consume this one item-local calibration profile. */
    public static Profile shared() {
        return FIRST_PERSON;
    }

    public static void setShared(String parameter, String value) {
        apply(FIRST_PERSON, parameter, value, false);
        THIRD_PERSON.copyFrom(FIRST_PERSON);
        save();
    }

    public static void addShared(String parameter, String value) {
        apply(FIRST_PERSON, parameter, value, true);
        THIRD_PERSON.copyFrom(FIRST_PERSON);
        save();
    }

    public static void resetShared() {
        FIRST_PERSON.copyFrom(FIRST_PERSON_DEFAULTS);
        THIRD_PERSON.copyFrom(FIRST_PERSON);
        save();
    }

    public static void set(View view, String parameter, String value) {
        apply(get(view), parameter, value, false);
        save();
    }

    public static void add(View view, String parameter, String value) {
        apply(get(view), parameter, value, true);
        save();
    }

    public static void reset(View view) {
        get(view).copyFrom(view == View.FIRST ? FIRST_PERSON_DEFAULTS : THIRD_PERSON_DEFAULTS);
        save();
    }

    public static void copy(View source, View destination) {
        get(destination).copyFrom(get(source));
        save();
    }

    public static void reload() {
        FIRST_PERSON.copyFrom(FIRST_PERSON_DEFAULTS);
        THIRD_PERSON.copyFrom(THIRD_PERSON_DEFAULTS);
        if (tuningFile == null || !tuningFile.isFile()) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = new FileInputStream(tuningFile)) {
            properties.load(input);
            read(properties, "first", FIRST_PERSON);
            int coordinateVersion = Integer.parseInt(properties.getProperty("coordinateVersion", "1"));
            if (coordinateVersion < COORDINATE_VERSION) {
                migrateFromTextureCoordinates(FIRST_PERSON);
            }
            // Occlusion is part of the finished effect, not merely a calibration preference.
            FIRST_PERSON.occlusion = true;
            THIRD_PERSON.copyFrom(FIRST_PERSON);
        } catch (IOException | IllegalArgumentException exception) {
            UralteZauber.LOG.warn("Unable to load wand helix tuning from {}", tuningFile, exception);
        }
    }

    public static void save() {
        if (tuningFile == null) {
            return;
        }
        File parent = tuningFile.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) {
            UralteZauber.LOG.warn("Unable to create wand helix tuning directory {}", parent);
            return;
        }
        Properties properties = new Properties();
        properties.setProperty("coordinateVersion", Integer.toString(COORDINATE_VERSION));
        write(properties, "first", FIRST_PERSON);
        write(properties, "third", THIRD_PERSON);
        try (OutputStream output = new FileOutputStream(tuningFile)) {
            properties.store(output, "Uralte Zauber live wand helix calibration");
        } catch (IOException exception) {
            UralteZauber.LOG.warn("Unable to save wand helix tuning to {}", tuningFile, exception);
        }
    }

    public static String path() {
        return tuningFile == null ? "UNINITIALIZED" : tuningFile.getAbsolutePath();
    }

    private static void apply(Profile profile, String parameter, String value, boolean add) {
        String normalized = normalize(parameter);
        if (normalized.equals("occlusion")) {
            if (add) {
                throw new IllegalArgumentException("occlusion cannot be added; set it to true or false");
            }
            profile.occlusion = parseBoolean(value);
            return;
        }
        double parsed = Double.parseDouble(value);
        switch (normalized) {
            case "x" -> profile.x = bounded(add ? profile.x + parsed : parsed, -2, 2, parameter);
            case "y" -> profile.y = bounded(add ? profile.y + parsed : parsed, -2, 2, parameter);
            case "z" -> profile.z = bounded(add ? profile.z + parsed : parsed, -2, 2, parameter);
            case "length" -> profile.length = bounded(add ? profile.length + parsed : parsed, 0, 2, parameter);
            case "radius" -> profile.radius = bounded(add ? profile.radius + parsed : parsed, 0, 1, parameter);
            case "depth" -> profile.depth = bounded(add ? profile.depth + parsed : parsed, 0, 1, parameter);
            case "size" -> profile.size = bounded(add ? profile.size + parsed : parsed, 0.002, 0.5, parameter);
            case "count" -> profile.count = (int) bounded(add ? profile.count + parsed : parsed, 3, 64, parameter);
            case "turns" -> profile.turns = bounded(add ? profile.turns + parsed : parsed, 0.1, 8, parameter);
            case "speed" -> profile.speed = bounded(add ? profile.speed + parsed : parsed, -20, 20, parameter);
            case "axis" -> profile.axis = wrapDegrees(add ? profile.axis + parsed : parsed);
            case "phase" -> profile.phase = wrapDegrees(add ? profile.phase + parsed : parsed);
            case "nearscale" -> profile.nearScale = bounded(
                add ? profile.nearScale + parsed : parsed,
                0,
                0.95,
                parameter);
            case "backalpha" -> profile.backAlpha = bounded(add ? profile.backAlpha + parsed : parsed, 0, 1, parameter);
            case "frontalpha" -> profile.frontAlpha = bounded(
                add ? profile.frontAlpha + parsed : parsed,
                0,
                1,
                parameter);
            default -> throw new IllegalArgumentException("unknown helix parameter: " + parameter);
        }
    }

    private static void read(Properties properties, String prefix, Profile profile) {
        for (String parameter : PARAMETER_NAMES) {
            String value = properties.getProperty(prefix + '.' + parameter);
            if (value != null) {
                apply(profile, parameter, value, false);
            }
        }
    }

    private static void write(Properties properties, String prefix, Profile profile) {
        properties.setProperty(prefix + ".x", number(profile.x));
        properties.setProperty(prefix + ".y", number(profile.y));
        properties.setProperty(prefix + ".z", number(profile.z));
        properties.setProperty(prefix + ".length", number(profile.length));
        properties.setProperty(prefix + ".radius", number(profile.radius));
        properties.setProperty(prefix + ".depth", number(profile.depth));
        properties.setProperty(prefix + ".size", number(profile.size));
        properties.setProperty(prefix + ".count", Integer.toString(profile.count));
        properties.setProperty(prefix + ".turns", number(profile.turns));
        properties.setProperty(prefix + ".speed", number(profile.speed));
        properties.setProperty(prefix + ".axis", number(profile.axis));
        properties.setProperty(prefix + ".phase", number(profile.phase));
        properties.setProperty(prefix + ".nearScale", number(profile.nearScale));
        properties.setProperty(prefix + ".backAlpha", number(profile.backAlpha));
        properties.setProperty(prefix + ".frontAlpha", number(profile.frontAlpha));
        properties.setProperty(prefix + ".occlusion", Boolean.toString(profile.occlusion));
    }

    private static void migrateFromTextureCoordinates(Profile profile) {
        double textureX = profile.x;
        double textureY = profile.y;
        profile.x = (textureX + textureY) * Math.sqrt(0.5);
        profile.y = (-textureX + textureY) * Math.sqrt(0.5);
        profile.axis = wrapDegrees(profile.axis - 45);
    }

    private static String normalize(String value) {
        return value.replace("_", "")
            .toLowerCase(Locale.ROOT);
    }

    private static boolean parseBoolean(String value) {
        if (value.equalsIgnoreCase("true") || value.equals("1") || value.equalsIgnoreCase("on")) {
            return true;
        }
        if (value.equalsIgnoreCase("false") || value.equals("0") || value.equalsIgnoreCase("off")) {
            return false;
        }
        throw new IllegalArgumentException("expected true or false, got: " + value);
    }

    private static double bounded(double value, double minimum, double maximum, String parameter) {
        if (!Double.isFinite(value) || value < minimum || value > maximum) {
            throw new IllegalArgumentException(
                parameter + " must be between " + number(minimum) + " and " + number(maximum));
        }
        return value;
    }

    private static double wrapDegrees(double value) {
        double wrapped = value % 360;
        return wrapped < 0 ? wrapped + 360 : wrapped;
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.6f", value);
    }

    public enum View {

        FIRST,
        THIRD;

        public static View parse(String value) {
            return switch (value.toLowerCase(Locale.ROOT)) {
                case "first", "1", "firstperson", "first_person" -> FIRST;
                case "third", "3", "thirdperson", "third_person" -> THIRD;
                default -> throw new IllegalArgumentException("view must be first or third");
            };
        }

        public String serializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final class Profile {

        private double x;
        private double y;
        private double z;
        private double length;
        private double radius;
        private double depth;
        private double size;
        private int count;
        private double turns;
        private double speed;
        private double axis;
        private double phase;
        private double nearScale;
        private double backAlpha;
        private double frontAlpha;
        private boolean occlusion;

        public double x() {
            return x;
        }

        public double y() {
            return y;
        }

        public double z() {
            return z;
        }

        public double length() {
            return length;
        }

        public double radius() {
            return radius;
        }

        public double depth() {
            return depth;
        }

        public double size() {
            return size;
        }

        public int count() {
            return count;
        }

        public double turns() {
            return turns;
        }

        public double speed() {
            return speed;
        }

        public double axis() {
            return axis;
        }

        public double phase() {
            return phase;
        }

        public double nearScale() {
            return nearScale;
        }

        public double backAlpha() {
            return backAlpha;
        }

        public double frontAlpha() {
            return frontAlpha;
        }

        public boolean occlusion() {
            return occlusion;
        }

        public String describe() {
            return String.format(
                Locale.ROOT,
                "x=%s y=%s z=%s length=%s radius=%s depth=%s size=%s count=%d turns=%s speed=%s "
                    + "axis=%s phase=%s nearScale=%s backAlpha=%s frontAlpha=%s occlusion=%s",
                number(x),
                number(y),
                number(z),
                number(length),
                number(radius),
                number(depth),
                number(size),
                count,
                number(turns),
                number(speed),
                number(axis),
                number(phase),
                number(nearScale),
                number(backAlpha),
                number(frontAlpha),
                occlusion);
        }

        private Profile copy() {
            Profile copy = new Profile();
            copy.copyFrom(this);
            return copy;
        }

        private void copyFrom(Profile other) {
            x = other.x;
            y = other.y;
            z = other.z;
            length = other.length;
            radius = other.radius;
            depth = other.depth;
            size = other.size;
            count = other.count;
            turns = other.turns;
            speed = other.speed;
            axis = other.axis;
            phase = other.phase;
            nearScale = other.nearScale;
            backAlpha = other.backAlpha;
            frontAlpha = other.frontAlpha;
            occlusion = other.occlusion;
        }
    }

    private WandHelixTuning() {}
}
