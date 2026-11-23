package me.advancedtags.utils;

import me.advancedtags.AdvancedTags;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class ConfigUpdater {
    private ConfigUpdater() {
    }

    public static void updateConfig(AdvancedTags plugin) {
        File configFile = new File(plugin.getDataFolder(), "config.yml");
        if (!configFile.exists()) return;

        YamlConfiguration defaultConfig = loadResourceYaml(plugin, "config.yml");
        if (defaultConfig == null) return;

        YamlConfiguration diskConfig = new YamlConfiguration();
        try {
            diskConfig.load(configFile);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not update config.yml: " + e.getMessage());
            return;
        }

        boolean changed = false;

        for (String path : defaultConfig.getKeys(true)) {
            if (!isManagedConfigPath(path)) continue;

            if (defaultConfig.isConfigurationSection(path)) {
                if (!diskConfig.contains(path, true) || !diskConfig.isConfigurationSection(path)) {
                    diskConfig.set(path, null);
                    diskConfig.createSection(path);
                    diskConfig.setComments(path, defaultConfig.getComments(path));
                    diskConfig.setInlineComments(path, defaultConfig.getInlineComments(path));
                    changed = true;
                }
            } else {
                if (!diskConfig.contains(path, true) || diskConfig.isConfigurationSection(path)) {
                    diskConfig.set(path, defaultConfig.get(path));
                    diskConfig.setComments(path, defaultConfig.getComments(path));
                    diskConfig.setInlineComments(path, defaultConfig.getInlineComments(path));
                    changed = true;
                }
            }
        }

        List<String> diskKeys = new ArrayList<>(diskConfig.getKeys(true));
        for (int i = diskKeys.size() - 1; i >= 0; i--) {
            String path = diskKeys.get(i);
            if (!isManagedConfigPath(path)) continue;
            if (!defaultConfig.contains(path)) {
                diskConfig.set(path, null);
                changed = true;
            }
        }

        if (!diskConfig.contains("tags", true)) {
            for (String path : defaultConfig.getKeys(true)) {
                if (!path.equals("tags") && !path.startsWith("tags.")) continue;
                if (defaultConfig.isConfigurationSection(path)) {
                    diskConfig.createSection(path);
                } else {
                    diskConfig.set(path, defaultConfig.get(path));
                }
                diskConfig.setComments(path, defaultConfig.getComments(path));
                diskConfig.setInlineComments(path, defaultConfig.getInlineComments(path));
            }
            changed = true;
        }

        if (changed) {
            try {
                diskConfig.save(configFile);
                plugin.reloadConfig();
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to save updated config.yml: " + e.getMessage());
            }
        }
    }

    public static void updateLangFile(AdvancedTags plugin, File langFile, String langCode) {
        if (!langFile.exists()) return;

        YamlConfiguration enDefaults = loadResourceYaml(plugin, "lang/en.yml");
        YamlConfiguration langDefaults = langCode.equals("en") ? enDefaults : loadResourceYaml(plugin, "lang/" + langCode + ".yml");

        YamlConfiguration schema = new YamlConfiguration();
        if (enDefaults != null) {
            for (String path : enDefaults.getKeys(true)) {
                if (!enDefaults.isConfigurationSection(path)) {
                    schema.set(path, enDefaults.get(path));
                }
            }
        }
        if (langDefaults != null && langDefaults != enDefaults) {
            for (String path : langDefaults.getKeys(true)) {
                if (!langDefaults.isConfigurationSection(path)) {
                    schema.set(path, langDefaults.get(path));
                }
            }
        }
        if (schema.getKeys(false).isEmpty()) return;

        YamlConfiguration diskLang = new YamlConfiguration();
        try {
            diskLang.load(langFile);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not update " + langFile.getName() + ": " + e.getMessage());
            return;
        }

        boolean changed = false;

        for (String path : schema.getKeys(true)) {
            if (schema.isConfigurationSection(path)) {
                if (!diskLang.contains(path, true) || !diskLang.isConfigurationSection(path)) {
                    diskLang.set(path, null);
                    diskLang.createSection(path);
                    changed = true;
                }
            } else {
                if (!diskLang.contains(path, true) || diskLang.isConfigurationSection(path)) {
                    diskLang.set(path, schema.get(path));
                    changed = true;
                }
            }
        }

        List<String> diskKeys = new ArrayList<>(diskLang.getKeys(true));
        for (int i = diskKeys.size() - 1; i >= 0; i--) {
            String path = diskKeys.get(i);
            if (!schema.contains(path)) {
                diskLang.set(path, null);
                changed = true;
            }
        }

        if (changed) {
            try {
                diskLang.save(langFile);
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to save updated " + langFile.getName() + ": " + e.getMessage());
            }
        }
    }

    private static boolean isManagedConfigPath(String path) {
        return !path.equals("tags") && !path.startsWith("tags.");
    }

    private static YamlConfiguration loadResourceYaml(AdvancedTags plugin, String resourcePath) {
        try (InputStream stream = plugin.getResource(resourcePath)) {
            if (stream == null) return null;
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return YamlConfiguration.loadConfiguration(reader);
            }
        } catch (Exception e) {
            return null;
        }
    }
}