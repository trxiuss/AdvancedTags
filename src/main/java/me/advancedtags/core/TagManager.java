package me.advancedtags.core;

import me.advancedtags.AdvancedTags;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TagManager implements Listener {
    private final AdvancedTags plugin;
    private volatile Map<String, Tag> tags = Collections.emptyMap();
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public TagManager(AdvancedTags plugin) {
        this.plugin = plugin;
        loadTags();
    }

    public void loadTags() {
        Map<String, Tag> loaded = new LinkedHashMap<>();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("tags");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                String display = section.getString(key + ".display_name", key);
                String matName = section.getString(key + ".material", "PAPER");
                Material mat = matName != null ? Material.matchMaterial(matName) : null;
                if (mat == null || mat == Material.AIR || !mat.isItem()) {
                    mat = Material.PAPER;
                }
                List<String> lore = section.getStringList(key + ".lore");
                boolean requirePermission = section.getBoolean(key + ".require-permission", true);
                loaded.put(key, new Tag(key, display, mat, lore, requirePermission));
            }
        }
        this.tags = Collections.unmodifiableMap(loaded);
    }

    public Map<String, Tag> getTags() {
        return tags;
    }

    public Tag getTag(String id) {
        return tags.get(id);
    }

    public boolean hasTagPermission(Player player, String tagId) {
        Tag tag = getTag(tagId);
        if (tag != null && !tag.isRequirePermission()) return true;
        if (player.hasPermission("advancedtags.admin")) return true;
        if (player.hasPermission("advancedtags.tag.*")) return true;
        return player.hasPermission("advancedtags.tag." + tagId);
    }

    public boolean isOnCooldown(UUID uuid) {
        Long expiry = cooldowns.get(uuid);
        if (expiry == null) return false;
        if (expiry > System.currentTimeMillis()) return true;
        cooldowns.remove(uuid, expiry);
        return false;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        long now = System.currentTimeMillis();
        cooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);
    }

    public void setCooldown(UUID uuid) {
        long cdSeconds = plugin.getConfig().getLong("settings.cooldown", 1);
        if (cdSeconds <= 0) {
            cooldowns.remove(uuid);
            return;
        }
        cooldowns.put(uuid, System.currentTimeMillis() + (cdSeconds * 1000L));
    }

    public long getCooldownSeconds(UUID uuid) {
        Long expiry = cooldowns.get(uuid);
        if (expiry == null) return 0;
        long remaining = expiry - System.currentTimeMillis();
        if (remaining <= 0) {
            cooldowns.remove(uuid, expiry);
            return 0;
        }
        return (long) Math.ceil(remaining / 1000.0);
    }

    public void selectTag(Player player, Tag tag) {
        Tag activeTag = getTag(tag.getId());
        if (activeTag == null) return;

        if (!hasTagPermission(player, activeTag.getId())) {
            plugin.getMessageManager().sendConfigMessage(player, "locked-tag", TagResolver.empty());
            return;
        }

        boolean bypass = player.hasPermission("advancedtags.bypass.cooldown") || player.hasPermission("advancedtags.admin");

        if (!bypass && isOnCooldown(player.getUniqueId())) {
            long left = getCooldownSeconds(player.getUniqueId());
            plugin.getMessageManager().sendConfigMessage(player, "cooldown", Placeholder.unparsed("time", String.valueOf(left)));
            return;
        }

        plugin.getStorageManager().setTag(player.getUniqueId(), activeTag.getId());
        setCooldown(player.getUniqueId());
        playSound(player, "success");

        TagResolver resolver = Placeholder.component("tag", plugin.getMessageManager().colorize(activeTag.getDisplay()));
        plugin.getMessageManager().sendConfigMessage(player, "tag-selected", resolver);
        plugin.getMessageManager().sendActionBar(player, "actionbar", resolver);
        plugin.getMessageManager().sendTitle(player, "title.main", "title.sub", resolver);
    }

    public void clearTag(Player player) {
        plugin.getStorageManager().setTag(player.getUniqueId(), null);
        plugin.getMessageManager().sendConfigMessage(player, "tag-cleared", TagResolver.empty());
    }

    public void playSound(Player player, String type) {
        String soundName = plugin.getConfig().getString("settings.sounds." + type);
        if (soundName == null || soundName.isEmpty()) return;
        try {
            if (soundName.contains(".") || soundName.contains(":")) {
                NamespacedKey key = NamespacedKey.fromString(soundName.toLowerCase(Locale.ROOT));
                if (key != null) {
                    Sound sound = Registry.SOUNDS.get(key);
                    if (sound != null) {
                        player.playSound(player.getLocation(), sound, 1f, 1f);
                        return;
                    }
                }
                player.playSound(player.getLocation(), soundName.toLowerCase(Locale.ROOT), 1f, 1f);
                return;
            }
            player.playSound(player.getLocation(), Sound.valueOf(soundName.toUpperCase(Locale.ROOT)), 1f, 1f);
        } catch (Exception ignored) {
        }
    }
}