package me.advancedtags.hook;

import me.advancedtags.AdvancedTags;
import me.advancedtags.core.Tag;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class TagPlaceholder extends PlaceholderExpansion {
    private final AdvancedTags plugin;

    public TagPlaceholder(AdvancedTags plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "advancedtags";
    }

    @Override
    public @NotNull String getAuthor() {
        return "trxiuss";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";
        if (!params.equalsIgnoreCase("unvan") && !params.equalsIgnoreCase("tag")) return null;

        String tagId = plugin.getStorageManager().getTag(player.getUniqueId());
        if (tagId == null) return "";

        Tag tag = plugin.getTagManager().getTag(tagId);
        if (tag == null) return "";

        Player onlinePlayer = player.getPlayer();
        if (onlinePlayer != null && !plugin.getTagManager().hasTagPermission(onlinePlayer, tagId)) {
            return "";
        }

        return plugin.getMessageManager().toLegacy(tag.getDisplay());
    }
}