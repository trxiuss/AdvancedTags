package me.advancedtags.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.advancedtags.AdvancedTags;
import me.advancedtags.core.MessageManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class UpdateChecker implements Listener {
    private static final String MODRINTH_API_URL = "https://api.modrinth.com/v2/project/advancedtags/version";
    private static final String MODRINTH_PAGE_URL = "https://modrinth.com/plugin/advancedtags";

    private final AdvancedTags plugin;
    private final String currentVersion;
    private volatile String latestVersion = null;
    private volatile boolean updateAvailable = false;
    private volatile boolean shutdown = false;
    private final ScheduledExecutorService scheduler;

    public UpdateChecker(AdvancedTags plugin) {
        this.plugin = plugin;
        this.currentVersion = plugin.getDescription().getVersion();

        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "AdvancedTags-UpdateChecker");
            thread.setDaemon(true);
            return thread;
        });

        Bukkit.getPluginManager().registerEvents(this, plugin);

        this.scheduler.execute(() -> {
            if (!shutdown && fetchUpdate()) {
                notifyOpsAndConsole();
                this.scheduler.schedule(() -> {
                    if (!shutdown && updateAvailable && plugin.isEnabled()) {
                        SchedulerUtils.runGlobal(plugin, () -> sendUpdateMessage(Bukkit.getConsoleSender()));
                    }
                }, 5, TimeUnit.MINUTES);
            }
        });

        this.scheduler.scheduleAtFixedRate(() -> {
            if (!shutdown && fetchUpdate()) {
                notifyOpsAndConsole();
            }
        }, 12, 12, TimeUnit.HOURS);
    }

    private boolean fetchUpdate() {
        if (shutdown || !plugin.getConfig().getBoolean("settings.update-checker", true)) {
            updateAvailable = false;
            return false;
        }
        HttpURLConnection connection = null;
        try {
            URL url = URI.create(MODRINTH_API_URL).toURL();
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "AdvancedTags-UpdateChecker/" + currentVersion);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);

            if (connection.getResponseCode() == 200) {
                try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                    JsonElement parsed = JsonParser.parseReader(reader);
                    if (!parsed.isJsonArray()) return false;
                    JsonArray jsonArray = parsed.getAsJsonArray();
                    if (jsonArray.isEmpty()) return false;

                    String candidate = null;
                    for (JsonElement element : jsonArray) {
                        if (!element.isJsonObject()) continue;
                        JsonObject obj = element.getAsJsonObject();
                        if (!obj.has("version_number")) continue;
                        String status = obj.has("status") ? obj.get("status").getAsString() : "listed";
                        if (!status.equalsIgnoreCase("listed")) continue;
                        String type = obj.has("version_type") ? obj.get("version_type").getAsString() : "release";
                        if (type.equalsIgnoreCase("release")) {
                            candidate = obj.get("version_number").getAsString();
                            break;
                        }
                    }

                    if (candidate == null && jsonArray.get(0).isJsonObject()) {
                        JsonObject first = jsonArray.get(0).getAsJsonObject();
                        if (first.has("version_number")) {
                            candidate = first.get("version_number").getAsString();
                        }
                    }

                    if (candidate != null) {
                        latestVersion = candidate;
                        updateAvailable = isNewerVersion(currentVersion, candidate);
                        return updateAvailable;
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        return false;
    }

    private boolean isNewerVersion(String current, String latest) {
        if (current == null || latest == null) return false;
        try {
            String cleanCurr = extractNumericVersion(current);
            String cleanLat = extractNumericVersion(latest);
            if (cleanCurr.isEmpty() || cleanLat.isEmpty()) return false;
            String[] currArr = cleanCurr.split("\\.");
            String[] latArr = cleanLat.split("\\.");
            int length = Math.max(currArr.length, latArr.length);
            for (int i = 0; i < length; i++) {
                int currPart = i < currArr.length && !currArr[i].isEmpty() ? Integer.parseInt(currArr[i]) : 0;
                int latPart = i < latArr.length && !latArr[i].isEmpty() ? Integer.parseInt(latArr[i]) : 0;
                if (latPart > currPart) return true;
                if (currPart > latPart) return false;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private String extractNumericVersion(String version) {
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) {
            v = v.substring(1);
        }
        int dashIndex = v.indexOf('-');
        if (dashIndex != -1) {
            v = v.substring(0, dashIndex);
        }
        int plusIndex = v.indexOf('+');
        if (plusIndex != -1) {
            v = v.substring(0, plusIndex);
        }
        return v.replaceAll("[^0-9.]", "");
    }

    private boolean hasUpdatePermission(Player player) {
        return player.isOp() || player.hasPermission("advancedtags.admin");
    }

    private void notifyOpsAndConsole() {
        if (shutdown || !updateAvailable || !plugin.isEnabled()) return;
        SchedulerUtils.runGlobal(plugin, () -> {
            if (shutdown || !plugin.isEnabled()) return;
            sendUpdateMessage(Bukkit.getConsoleSender());
            for (Player player : Bukkit.getOnlinePlayers()) {
                SchedulerUtils.runOnPlayer(plugin, player, () -> {
                    if (!shutdown && hasUpdatePermission(player)) {
                        sendUpdateMessage(player);
                    }
                });
            }
        });
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (shutdown || !updateAvailable) return;
        Player player = event.getPlayer();
        if (!hasUpdatePermission(player)) return;
        SchedulerUtils.runDelayedOnPlayer(plugin, player, () -> {
            if (!shutdown && updateAvailable && hasUpdatePermission(player)) {
                sendUpdateMessage(player);
            }
        }, 150L);
    }

    private void sendUpdateMessage(CommandSender sender) {
        if (shutdown || !plugin.isEnabled()) return;
        String latest = this.latestVersion;
        if (latest == null) return;

        MessageManager mm = plugin.getMessageManager();
        Component divider = mm.colorize("<dark_gray>--------------------------------------------------</dark_gray>");
        Component availableLine = mm.colorize(mm.getRawString("update.available"));

        TagResolver versionResolver = TagResolver.resolver(
                Placeholder.unparsed("current", currentVersion),
                Placeholder.unparsed("latest", latest)
        );
        Component versionLine = mm.colorize(mm.getRawString("update.version"), versionResolver);

        Component hoverComponent = mm.colorize(mm.getRawString("update.hover"));
        Component link = mm.colorize("<gradient:#00FFAA:#00AAFF><underlined>" + MODRINTH_PAGE_URL + "</underlined></gradient>")
                .clickEvent(ClickEvent.openUrl(MODRINTH_PAGE_URL))
                .hoverEvent(HoverEvent.showText(hoverComponent));
        Component downloadLine = mm.colorize(mm.getRawString("update.download")).append(link);

        Component fullMessage = divider
                .append(Component.newline()).append(availableLine)
                .append(Component.newline()).append(versionLine)
                .append(Component.newline()).append(downloadLine)
                .append(Component.newline()).append(divider);

        mm.sendComponent(sender, fullMessage);
    }

    public void shutdown() {
        shutdown = true;
        scheduler.shutdownNow();
    }
}