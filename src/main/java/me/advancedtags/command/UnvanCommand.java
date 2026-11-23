package me.advancedtags.command;

import me.advancedtags.AdvancedTags;
import me.advancedtags.menu.TagMenu;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class UnvanCommand implements CommandExecutor {
    private final AdvancedTags plugin;

    public UnvanCommand(AdvancedTags plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getMessageManager().sendConfigMessage(sender, "player-only", TagResolver.empty());
            return true;
        }

        if (!player.hasPermission("advancedtags.command")) {
            plugin.getMessageManager().sendConfigMessage(player, "no-permission", TagResolver.empty());
            return true;
        }

        if (plugin.getTagManager().getTags().isEmpty()) {
            plugin.getMessageManager().sendConfigMessage(player, "no-tags", TagResolver.empty());
            return true;
        }

        new TagMenu(plugin, player, 0).open();
        return true;
    }
}