package com.ashstashp.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.nio.file.Files;
import java.nio.file.Path;

public class LocalPronouns {
    private static final Map<UUID, String> localPronouns = new HashMap<>();
    private static final Path path = FabricLoader.getInstance().getConfigDir().resolve("pronouns.json");


    public static void load() throws IOException {
        if (!Files.exists(path)) return;

        Type type = new TypeToken<Map<UUID, String>>() {}.getType();
        Map<UUID, String> results = new Gson().fromJson(Files.readString(path), type);
        if (results == null) return;
       results.forEach(LocalPronouns::store);
    }

    public static void remove(UUID id) throws IOException {
        if (!Files.exists(path)) return;
        if (!localPronouns.containsKey(id)) return;
        localPronouns.remove(id);
        Files.writeString(path, new Gson().toJson(localPronouns));
    }

    public static void clear() {
        localPronouns.clear();
    }

    public static void add(UUID id, String pronouns) throws IOException {
        localPronouns.put(id, pronouns);
        PronounDataCache.store(id, new PronounDataCache.CachedData(pronouns, null));
        Files.writeString(path, new Gson().toJson(localPronouns));
    }

    public static String getPronouns(UUID id) {
        if (!localPronouns.containsKey(id)) throw new NoSuchElementException("UUID " + id + " not found in local cached data.");
        return localPronouns.get(id);
    }

    public static boolean containsUUID(UUID id) {
        return localPronouns.containsKey(id);
    }

    private static void store(UUID id, String pronouns) {
        PronounDataCache.store(id, new PronounDataCache.CachedData(pronouns, null));
        localPronouns.put(id, pronouns);
    }

}
