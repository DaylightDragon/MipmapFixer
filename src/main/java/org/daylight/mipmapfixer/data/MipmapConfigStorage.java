package org.daylight.mipmapfixer.data;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class MipmapConfigStorage {
    private static final Path CONFIG_PATH = Paths.get("config", "mipmapfixer.properties");
    private static final String KEY_FIX_ACTIVE = "fix_active";
    private static final boolean DEFAULT_FIX_ACTIVE = true;

    private static volatile Boolean cachedFixActive;

    private MipmapConfigStorage() {}

    public static boolean isFixActive() {
        Boolean cached = cachedFixActive;
        if (cached != null) {
            return cached;
        }
        boolean loaded = loadFixActive(DEFAULT_FIX_ACTIVE);
        cachedFixActive = loaded;
        return loaded;
    }

    public static boolean loadFixActive(boolean defaultValue) {
        if (!Files.exists(CONFIG_PATH)) {
            return defaultValue;
        }

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
            props.load(in);
            return Boolean.parseBoolean(props.getProperty(KEY_FIX_ACTIVE, String.valueOf(defaultValue)));
        } catch (IOException e) {
            e.printStackTrace();
            return defaultValue;
        }
    }

    public static void saveFixActive(boolean active) {
        cachedFixActive = active;
        try {
            Path parent = CONFIG_PATH.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            Properties props = new Properties();
            props.setProperty(KEY_FIX_ACTIVE, Boolean.toString(active));

            try (OutputStream out = Files.newOutputStream(CONFIG_PATH)) {
                props.store(out, "Mipmap Fixer configuration");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
