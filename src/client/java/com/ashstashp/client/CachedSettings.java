package com.ashstashp.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class CachedSettings {
    private static final Map<String, Boolean> settings = new HashMap<>(Map.of(
            "chat", true,
            "requests", true
    ));
    private static final Path path = FabricLoader.getInstance().getConfigDir().resolve("pronouns_settings.json");

    public static void load() throws IOException {
        if (!Files.exists(path)) {
            Files.writeString(path, new Gson().toJson(settings));
            return;
        }
        Type type = new TypeToken<Map<String, Boolean>>() {}.getType();
        Map<String, Boolean> fileData = new Gson().fromJson(Files.readString(path), type);
        for (String key : fileData.keySet()) {
            settings.put(key, fileData.get(key));
        }
    }

    public static void set(String setting, Boolean value) throws IOException {
        settings.put(setting, value);

        Files.writeString(path, new Gson().toJson(settings));
    }

    public static Boolean get(String setting) {
        return settings.get(setting);
    }
}
