package me.advancedtags.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import me.advancedtags.AdvancedTags;

import java.io.File;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

public class StorageManager {
    private final AdvancedTags plugin;
    private final Map<UUID, String> playerTags = new ConcurrentHashMap<>();
    private final File file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final ReentrantLock fileLock = new ReentrantLock();
    private final ExecutorService saveExecutor;
    private final AtomicBoolean saveQueued = new AtomicBoolean(false);
    private volatile boolean shuttingDown = false;

    public StorageManager(AdvancedTags plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "player.json");
        this.saveExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "AdvancedTags-Storage");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void load() {
        if (!file.exists()) return;
        fileLock.lock();
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            Type type = new TypeToken<Map<String, String>>() {}.getType();
            Map<String, String> data = gson.fromJson(reader, type);
            if (data != null) {
                for (Map.Entry<String, String> entry : data.entrySet()) {
                    if (entry.getKey() == null || entry.getValue() == null) continue;
                    try {
                        UUID uuid = UUID.fromString(entry.getKey());
                        playerTags.put(uuid, entry.getValue());
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load player.json: " + e.getMessage());
        } finally {
            fileLock.unlock();
        }
    }

    public void save() {
        if (shuttingDown) return;
        if (saveQueued.compareAndSet(false, true)) {
            saveExecutor.execute(() -> {
                saveQueued.set(false);
                saveSync();
            });
        }
    }

    public void saveSync() {
        fileLock.lock();
        try {
            Path target = file.toPath();
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = target.resolveSibling("player.json.tmp");
            Map<UUID, String> snapshot = new HashMap<>(playerTags);
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                gson.toJson(snapshot, writer);
            }
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to save player.json: " + e.getMessage());
        } finally {
            fileLock.unlock();
        }
    }

    public void setTag(UUID uuid, String tagId) {
        boolean changed;
        if (tagId == null) {
            changed = (playerTags.remove(uuid) != null);
        } else {
            String previous = playerTags.put(uuid, tagId);
            changed = !tagId.equals(previous);
        }
        if (changed) {
            save();
        }
    }

    public String getTag(UUID uuid) {
        return playerTags.get(uuid);
    }

    public void shutdown() {
        shuttingDown = true;
        saveExecutor.shutdown();
        try {
            saveExecutor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        saveSync();
    }
}