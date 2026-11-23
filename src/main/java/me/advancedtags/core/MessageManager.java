package me.advancedtags.core;

import me.advancedtags.AdvancedTags;
import me.advancedtags.utils.ConfigUpdater;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MessageManager {
    private static final Pattern HEX_AMPERSAND_PATTERN = Pattern.compile("(?i)&#([0-9a-f]{6})");
    private static final Pattern BUNGEE_HEX_PATTERN = Pattern.compile("(?i)&x&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])&([0-9a-f])");
    private static final Pattern LEGACY_COLOR_PATTERN = Pattern.compile("(?i)&([0-9a-fk-or])");

    private static final LegacyComponentSerializer LEGACY_HEX = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private final AdvancedTags plugin;
    private volatile YamlConfiguration config;
    private final List<String> availableLangs = List.of(
            "en", "tr", "de", "es", "ru", "zh", "ja", "az", "fr", "ar",
            "nl", "id", "hy", "it", "gd", "sv", "ky", "ko", "hu", "cs",
            "el", "fa", "pl", "ro", "vi", "pt", "th", "uk"
    );

    public MessageManager(AdvancedTags plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        File langFolder = new File(plugin.getDataFolder(), "lang");
        if (!langFolder.exists()) {
            langFolder.mkdirs();
        }

        for (String langName : availableLangs) {
            String fileName = langName + ".yml";
            File langFile = new File(langFolder, fileName);
            if (!langFile.exists()) {
                saveLangFile(fileName);
            } else {
                ConfigUpdater.updateLangFile(plugin, langFile, langName);
            }
        }

        String rawLang = plugin.getConfig().getString("settings.lang", "en");
        String langSetting = rawLang.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
        if (langSetting.isEmpty()) {
            langSetting = "en";
        }

        File file = new File(langFolder, langSetting + ".yml");
        if (!file.exists()) {
            langSetting = "en";
            file = new File(langFolder, "en.yml");
        } else if (!availableLangs.contains(langSetting)) {
            ConfigUpdater.updateLangFile(plugin, file, "en");
        }

        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        YamlConfiguration enDefaults = loadEmbeddedLang("en");
        YamlConfiguration langDefaults = langSetting.equals("en") ? enDefaults : loadEmbeddedLang(langSetting);

        if (langDefaults != null) {
            if (!langSetting.equals("en") && enDefaults != null) {
                langDefaults.setDefaults(enDefaults);
            }
            loaded.setDefaults(langDefaults);
        } else if (enDefaults != null) {
            loaded.setDefaults(enDefaults);
        }

        this.config = loaded;
    }

    private YamlConfiguration loadEmbeddedLang(String langCode) {
        try (InputStream stream = plugin.getResource("lang/" + langCode + ".yml")) {
            if (stream == null) return null;
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return YamlConfiguration.loadConfiguration(reader);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private void saveLangFile(String name) {
        File file = new File(plugin.getDataFolder(), "lang/" + name);
        if (!file.exists() && plugin.getResource("lang/" + name) != null) {
            plugin.saveResource("lang/" + name, false);
        }
    }

    private String preprocessLegacy(String text) {
        String normalized = text.replace(LegacyComponentSerializer.SECTION_CHAR, '&');
        normalized = BUNGEE_HEX_PATTERN.matcher(normalized).replaceAll("<#$1$2$3$4$5$6>");
        normalized = HEX_AMPERSAND_PATTERN.matcher(normalized).replaceAll("<#$1>");
        Matcher matcher = LEGACY_COLOR_PATTERN.matcher(normalized);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String replacement = switch (Character.toLowerCase(matcher.group(1).charAt(0))) {
                case '0' -> "<black>";
                case '1' -> "<dark_blue>";
                case '2' -> "<dark_green>";
                case '3' -> "<dark_aqua>";
                case '4' -> "<dark_red>";
                case '5' -> "<dark_purple>";
                case '6' -> "<gold>";
                case '7' -> "<gray>";
                case '8' -> "<dark_gray>";
                case '9' -> "<blue>";
                case 'a' -> "<green>";
                case 'b' -> "<aqua>";
                case 'c' -> "<red>";
                case 'd' -> "<light_purple>";
                case 'e' -> "<yellow>";
                case 'f' -> "<white>";
                case 'k' -> "<obfuscated>";
                case 'l' -> "<bold>";
                case 'm' -> "<strikethrough>";
                case 'n' -> "<underlined>";
                case 'o' -> "<italic>";
                case 'r' -> "<reset>";
                default -> matcher.group(0);
            };
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public Component colorize(String text) {
        return colorize(text, TagResolver.empty());
    }

    public Component colorize(String text, TagResolver resolver) {
        if (text == null || text.isEmpty()) return Component.empty();
        return MiniMessage.miniMessage().deserialize(preprocessLegacy(text), resolver);
    }

    public String toLegacy(Component component) {
        return LEGACY_HEX.serialize(component);
    }

    public String toLegacy(String text) {
        return toLegacy(colorize(text));
    }

    public String getRawString(String path) {
        YamlConfiguration cfg = this.config;
        if (cfg == null) return "";
        String value = cfg.getString(path, "");
        return value == null ? "" : value;
    }

    public void sendComponent(CommandSender sender, Component component) {
        BukkitAudiences adventure = plugin.getAdventure();
        if (adventure == null || component == null) return;
        Audience audience = adventure.sender(sender);
        audience.sendMessage(component);
    }

    public void sendMessage(CommandSender sender, String text, TagResolver resolver) {
        if (text == null || text.isEmpty()) return;
        sendComponent(sender, colorize(text, resolver));
    }

    public void sendConfigMessage(CommandSender sender, String path, TagResolver resolver) {
        YamlConfiguration cfg = this.config;
        if (cfg == null) return;
        String msg = cfg.getString(path, "");
        if (msg == null || msg.isEmpty()) return;
        String prefix = cfg.getString("prefix", "");
        sendMessage(sender, (prefix != null ? prefix : "") + msg, resolver);
    }

    public void sendActionBar(Player player, String path, TagResolver resolver) {
        BukkitAudiences adventure = plugin.getAdventure();
        YamlConfiguration cfg = this.config;
        if (adventure == null || cfg == null) return;
        String msg = cfg.getString(path, "");
        if (msg == null || msg.isEmpty()) return;
        Audience audience = adventure.player(player);
        audience.sendActionBar(colorize(msg, resolver));
    }

    public void sendTitle(Player player, String mainPath, String subPath, TagResolver resolver) {
        BukkitAudiences adventure = plugin.getAdventure();
        YamlConfiguration cfg = this.config;
        if (adventure == null || cfg == null) return;
        String main = cfg.getString(mainPath, "");
        String sub = cfg.getString(subPath, "");
        if ((main == null || main.isEmpty()) && (sub == null || sub.isEmpty())) return;
        Audience audience = adventure.player(player);
        audience.showTitle(Title.title(colorize(main, resolver), colorize(sub, resolver)));
    }
}