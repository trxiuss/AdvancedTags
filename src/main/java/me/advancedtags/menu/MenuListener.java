package me.advancedtags.menu;

import me.advancedtags.AdvancedTags;
import me.advancedtags.core.Tag;
import me.advancedtags.utils.SchedulerUtils;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import java.util.List;

public class MenuListener implements Listener {
    private final AdvancedTags plugin;

    public MenuListener(AdvancedTags plugin) {
        this.plugin = plugin;
    }

    private boolean isViewingMenu(Player player, TagMenu menu) {
        return player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() == menu;
    }

    private boolean isAllowedClick(ClickType clickType) {
        return clickType == ClickType.LEFT
                || clickType == ClickType.RIGHT
                || clickType == ClickType.SHIFT_LEFT
                || clickType == ClickType.SHIFT_RIGHT;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof TagMenu menu)) return;

        event.setCancelled(true);
        event.setResult(Event.Result.DENY);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!isAllowedClick(event.getClick())) return;
        if (menu.isConsumed()) return;

        int slot = event.getRawSlot();
        int size = event.getInventory().getSize();
        int maxItems = size - 9;

        if (slot < 0 || slot >= size) {
            return;
        }

        if (slot == size - 6 && menu.getPage() > 0) {
            if (!menu.consume()) return;
            int targetPage = menu.getPage() - 1;
            SchedulerUtils.runDelayedOnPlayer(plugin, player, () -> {
                if (isViewingMenu(player, menu)) {
                    new TagMenu(plugin, player, targetPage).open();
                }
            }, 1L);
            return;
        }

        if (slot == size - 5) {
            if (!menu.consume()) return;
            SchedulerUtils.runDelayedOnPlayer(plugin, player, () -> {
                if (isViewingMenu(player, menu)) {
                    player.closeInventory();
                    plugin.getTagManager().clearTag(player);
                }
            }, 1L);
            return;
        }

        if (slot == size - 4 && (menu.getPage() + 1) * maxItems < menu.getTotalAvailable()) {
            if (!menu.consume()) return;
            int targetPage = menu.getPage() + 1;
            SchedulerUtils.runDelayedOnPlayer(plugin, player, () -> {
                if (isViewingMenu(player, menu)) {
                    new TagMenu(plugin, player, targetPage).open();
                }
            }, 1L);
            return;
        }

        if (slot < maxItems) {
            List<Tag> tagsOnPage = menu.getTagsOnPage();
            if (slot < tagsOnPage.size()) {
                Tag selected = tagsOnPage.get(slot);
                Tag activeTag = plugin.getTagManager().getTag(selected.getId());
                if (activeTag == null) {
                    if (!menu.consume()) return;
                    SchedulerUtils.runDelayedOnPlayer(plugin, player, () -> {
                        if (isViewingMenu(player, menu)) {
                            new TagMenu(plugin, player, menu.getPage()).open();
                        }
                    }, 1L);
                    return;
                }

                if (!plugin.getTagManager().hasTagPermission(player, activeTag.getId())) {
                    plugin.getMessageManager().sendConfigMessage(player, "locked-tag", TagResolver.empty());
                    return;
                }

                boolean bypass = player.hasPermission("advancedtags.bypass.cooldown") || player.hasPermission("advancedtags.admin");
                if (!bypass && plugin.getTagManager().isOnCooldown(player.getUniqueId())) {
                    long left = plugin.getTagManager().getCooldownSeconds(player.getUniqueId());
                    plugin.getMessageManager().sendConfigMessage(player, "cooldown", Placeholder.unparsed("time", String.valueOf(left)));
                    return;
                }

                if (!menu.consume()) return;
                SchedulerUtils.runDelayedOnPlayer(plugin, player, () -> {
                    if (isViewingMenu(player, menu)) {
                        player.closeInventory();
                        plugin.getTagManager().selectTag(player, activeTag);
                    }
                }, 1L);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder() instanceof TagMenu)) return;

        int topSize = event.getView().getTopInventory().getSize();
        for (int slot : event.getRawSlots()) {
            if (slot < topSize) {
                event.setCancelled(true);
                event.setResult(Event.Result.DENY);
                return;
            }
        }
    }
}