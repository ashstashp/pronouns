package com.ashstashp.client;

import com.ashstashp.Pronouns;
import com.google.gson.reflect.TypeToken;
import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.stream.Collectors;

public class PronounDataCache {
    private static final Set<UUID> pendingIds = new HashSet<>();
    private static final Map<UUID, CachedData> cachedData = new HashMap<>();
    private static final String apiUrl = "https://pronoundb.org/api/v2/lookup";
    private static final Map<String, String> NORMATIVE = Map.of(
            "she", "she/her",
            "he", "he/him",
            "they", "they/them",
            "it", "it/its"
    );
    private static final HttpClient client = HttpClient.newHttpClient();

    public static void addPendingId(UUID uuid) {
        if (uuid.version() != 4) return;
        pendingIds.add(uuid);
    }

    public static void flush() {
        while (!pendingIds.isEmpty()) {
            List<UUID> batch = pendingIds.stream().limit(50).toList();
            batch.forEach(pendingIds::remove);
            if (CachedSettings.get("requests")) fetchBatch(batch);
            else {
                ClientPacketListener connection = Minecraft.getInstance().getConnection();
                if (connection == null) return;
                LocalPlayer player = Minecraft.getInstance().player;
                if (player != null) {
                    batch.forEach(id -> {
                        PlayerInfo info = connection.getPlayerInfo(id);
                        if (info == null) return;
                        String name = info.getProfile().name();
                        if (!LocalPronouns.containsUUID(id) && CachedSettings.get("chat")) {
                            player.sendSystemMessage(
                                    Component.literal(name).withColor(0xFF9900)
                                            .append(Component.literal(" has no set pronouns.").withColor(0xFF0000))
                            );
                        } else {
                            if (CachedSettings.get("chat")) {
                                player.sendSystemMessage(
                                        Component.literal(name).withColor(0xFF9900)
                                                .append(Component.literal(" • ").withColor(0xFFFFFF))
                                                .append(Component.literal(LocalPronouns.getPronouns(id)).withColor(0x0099FF))
                                );
                            }
                            cachedData.putIfAbsent(id, new CachedData(LocalPronouns.getPronouns(id), null));
                        }
                    });
                }
            }
        }
    }

    public static CachedData getData(UUID id) {
        return cachedData.get(id);
    }

    public static void clear() {
        cachedData.clear();
        LocalPronouns.clear();
    }

    private static void fetchBatch(List<UUID> uuids) {
        String query = "?platform=minecraft&ids=" + uuids.stream().map(UUID::toString).collect(Collectors.joining(","));

        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(apiUrl + query)).header("User-Agent", "Pronouns/1.0.0 (https://github.com/ashstashp/pronouns)").GET().build();

        client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    System.out.println(response.statusCode());
                    return response;
                })
                .thenAccept(response -> {
                    if (response.statusCode() != 200) return;
                    List<UUID> fallback = new ArrayList<>(uuids);

                    Type type = new TypeToken<Map<UUID, Entry>>() {}.getType();
                    Map<UUID, Entry> results = new Gson().fromJson(response.body(), type);
                    Minecraft.getInstance().execute(() -> results.forEach(PronounDataCache::store));
                    fallback.removeAll(results.keySet());

                    ClientPacketListener connection = Minecraft.getInstance().getConnection();
                    if (connection == null) return;
                    LocalPlayer player = Minecraft.getInstance().player;
                    if (player != null) {
                        fallback.forEach(id -> {
                            PlayerInfo info = connection.getPlayerInfo(id);
                            if (info == null) return;
                            String name = info.getProfile().name();
                            if (!LocalPronouns.containsUUID(id) && CachedSettings.get("chat")) {
                                player.sendSystemMessage(
                                        Component.literal(name).withColor(0xFF9900)
                                                .append(Component.literal(" has no set pronouns.").withColor(0xFF0000))
                                );
                            } else {
                                if (CachedSettings.get("chat")) {
                                    player.sendSystemMessage(
                                            Component.literal(name).withColor(0xFF9900)
                                                    .append(Component.literal(" • ").withColor(0xFFFFFF))
                                                    .append(Component.literal(LocalPronouns.getPronouns(id)).withColor(0x0099FF))
                                    );
                                }
                                cachedData.putIfAbsent(id, new CachedData(LocalPronouns.getPronouns(id), null));
                            }
                        });
                    }

                })
                .exceptionally(error -> {
                    Pronouns.LOGGER.error("PronounDB Lookup Failed", error);
                    return null;
                });
    }

    public static void store (UUID id, CachedData data) {
        if (id == null || data == null || data.pronouns() == null) return;
        cachedData.put(id, data);
    }

    private static void store(UUID id, Entry entry) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null || entry.sets() == null || entry.sets().isEmpty()) return;

        PlayerInfo info = connection.getPlayerInfo(id);
        List<String> en = entry.sets().get("en");
        if (info == null || en == null || en.isEmpty()) return;

        String pronouns = "";
        if (en.size() > 1) {
            pronouns = String.join("/", entry.sets.get("en"));
        } else if (NORMATIVE.containsKey(en.get(0))){ // Used get(0) bc getFirst() was added at JDK 21 and I wanna eventually port back to 1.20.1 which has JDK 17
            pronouns = NORMATIVE.get(en.get(0));
        } else {
            pronouns = en.get(0);
        }

        String name = info.getProfile().name();
        CachedData data = new CachedData(pronouns, entry.decoration());
        cachedData.put(id, data);

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && CachedSettings.get("chat")) {
            player.sendSystemMessage(
                    Component.literal(name).withColor(0xFF9900)
                            .append(Component.literal(" • ").withColor(0xFFFFFF))
                            .append(Component.literal(pronouns).withColor(0x0099FF))
            );
        }
    }

    public record CachedData(String pronouns, String decoration) {}
    private record Entry(String decoration, Map<String, List<String>> sets) {}

}
