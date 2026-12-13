# **🏷️ AdvancedTags**
A modern, **high-performance tag management system** for Minecraft servers. Built with a focus on aesthetics and performance, it offers a premium experience for both players and administrators.

## 🌐 Multi-Language Support
AdvancedTags comes with built-in support for **28 different languages**, allowing your community to interact with the plugin in their native language:

**🇺🇸 English (en) | 🇹🇷 Turkish (tr) | 🇩🇪 German (de) | 🇪🇸 Spanish (es) | 🇷🇺 Russian (ru) | 🇨🇳 Chinese (zh) | 🇯🇵 Japanese (ja) | 🇦🇿 Azerbaijani (az) | 🇫🇷 French (fr) | 🇸🇦 Arabic (ar) | 🇳🇱 Dutch (nl) | 🇮🇩 Indonesian (id) | 🇦🇲 Armenian (hy) | 🇮🇹 Italian (it) | 🏴󠁧󠁢󠁳󠁣󠁴󠁿 Scottish Gaelic (gd) | 🇸🇪 Swedish (sv) | 🇰🇬 Kyrgyz (ky) | 🇰🇷 Korean (ko) | 🇭🇺 Hungarian (hu) | 🇨🇿 Czech (cs) | 🇬🇷 Greek (el) | 🇮🇷 Persian (fa) | 🇵🇱 Polish (pl) | 🇷🇴 Romanian (ro) | 🇻🇳 Vietnamese (vi) | 🇵🇹 Portuguese (pt) | 🇹🇭 Thai (th) | 🇺🇦 Ukrainian (uk)**

The language can be easily selected from the **config file**, and all translation files are located in: `/plugins/AdvancedTags/lang`

## 🚀 Features

- **Modern Visuals (MiniMessage)**
  - Full support for **RGB colors, HEX codes (`<#RRGGBB>` / `&#RRGGBB`), Gradients, and legacy `&` codes.**
  - Create eye-catching titles like `<gradient:#FFD700:#FFA500>KING</gradient>`
- **Smart GUI System**
  - **Infinite Pagination:** Automatically divides your tags into pages.
  - **Selection Glow:** Active titles have a magical enchantment glow in the menu.
  - **Reset Button:** Players can easily clear their current tag with a dedicated button.
- **Performance & Stability**
  - **Folia Ready:** 100% compatible with multi-threaded server environments.
  - **Fully Asynchronous & Atomic Storage:** Zero impact on server TPS with safe JSON data saving.
  - **Auto Config & Lang Updater:** Automatically migrates new config and language keys on updates while keeping your custom tags and settings safe.
- **Smart Update Checker**
  - Notifies administrators in their configured language with a clickable Modrinth download link.
- **PlaceholderAPI Integration**
  - Display tags anywhere (Chat, Tab, Scoreboards) using `%advancedtags_tag%`.

## 🛠️ Configuration
The `config.yml` file allows you to customize every aspect of the plugin, from menu layouts to individual tag permissions.

### 🌍 General Settings
- **lang:** Set your preferred language (e.g., `en`, `tr`, `de`). The plugin automatically generates and updates all 28 language files in the `/lang` folder.
- **cooldown:** Defines the wait time (in seconds) between tag changes to prevent spam. Players with `advancedtags.bypass.cooldown` are unaffected.
- **update-checker:** Enables or disables automatic update notifications (`true` / `false`).

```yaml
settings:
  lang: "en"
  cooldown: 3
  update-checker: true
  sounds:
    success: ENTITY_PLAYER_LEVELUP
```

### 📦 Menu Customization
You have full control over the Tag Selection GUI:
- **size:** Define the inventory size (must be a multiple of 9: `18, 27, 36, 45, 54`).
- **title:** Full **MiniMessage** support for beautiful gradients and HEX colors.
- **fill_material:** Custom item to fill empty slots in the bottom navigation bar.
- **Buttons:** Fully customizable materials, display names, and lores for "Next Page", "Previous Page", and "Reset Tag" buttons.

```yaml
menu_settings:
  title: "<#FFD700>◆ <#FFC300>T<#FFAF00>a<#FF9A00>g <#FF8600>S<#FF7200>e<#FF5E00>l<#FF4A00>e<#FF3600>c<#FF2200>t<#FF2200>i<#FF2200>o<#FF2200>n <#FF2200>◆"
  size: 36
  fill_material: BLACK_STAINED_GLASS_PANE

  next_page_button:
    material: ARROW
    display_name: "<#FFB347>◆ Next Page ◆"
    lore:
      - "&7Click to go to the"
      - "&7next page."

  prev_page_button:
    material: ARROW
    display_name: "<#FFB347>◆ Previous Page ◆"
    lore:
      - "&7Click to return to the"
      - "&7previous page."

  no_tag_button:
    material: BARRIER
    display_name: "<#FF4A00>◆ Reset Tag ◆"
    lore:
      - "&7Removes your active tag"
      - "&7and closes the menu."
```

### 🔑 Creating Tags & Permissions
The system is dynamic. The ID you give to a tag in the config automatically determines its permission node.

```yaml
tags:
  tag1: # ID: tag1
    display_name: "<#FF7F50>[✈]"
    material: PAPER
    require-permission: false
    lore:
      - "&7For beginners."
      - "&7Everyone can select."
  vip: # ID: vip
    display_name: "<gradient:#FFD700:#FFA500>[VIP]</gradient>"
    material: GOLD_INGOT
    require-permission: true
    lore:
      - "&7Exclusive VIP tag."
```
> **Permission:** Set `require-permission: false` to let everyone select a tag without permission, or keep it `true` (default) and grant `advancedtags.tag.<id>` (e.g., `advancedtags.tag.vip`).
- **Visuals:** You can use HEX (`<#RRGGBB>` / `&#RRGGBB`), Gradients (`<gradient:color1:color2>`), and traditional color codes (`&6`).
- **Locked State:** If a player doesn't have permission, the item automatically switches to the `locked` material (default: Gray Dye) defined in your config.

```yaml
  locked:
    material: GRAY_DYE
    lore-append: "&c✘ You do not own this tag!"
```

## ⚡ Commands

| Command | Permission | Description | Aliases |
|---------|------------|-------------|---------|
| `/tags` | `advancedtags.command` | Opens the tag selection menu | `/unvan`, `/ünvan` |
| `/advancedtags reload` | `advancedtags.admin` | Reloads config and lang files | `/at reload` |

## 🛡️ Permissions

| Permission | Description |
|------------|-------------|
| `advancedtags.command` | Permission to open the menu (Available to everyone). |
| `advancedtags.admin` | Permission to use the reload command, receive update alerts, and bypass cooldowns (OP). |
| `advancedtags.bypass.cooldown` | Permission to bypass the cooldown. |
| `advancedtags.tag.<id>` | Permission to access a specific tag (e.g., `advancedtags.tag.vip`). |
| `advancedtags.tag.*` | Wildcard permission granting access to all tags. |

## ⚙️ Supported Forks

| Fork / Build | Support Status |
|--------------|----------------|
| ✅ Paper | Fully Supported |
| ✅ Purpur | Fully Supported |
| ✅ Folia | Fully Supported |
| ✅ Spigot | Fully Supported |
| ✅ Bukkit | Fully Supported |

- Optimized for **modern server software**. Fully compatible with **Spigot**, **Bukkit**, **Paper**, **Folia**, and all their forks (**Purpur**, **Pufferfish**, etc.).

## 🧩 Placeholders
Make sure that **PlaceholderAPI** is installed to use the **AdvancedTags** placeholders:
- `%advancedtags_tag%` - Returns the player's active tag (with colors).

## ⚖️ License
Licensed under **GNU GPL-3.0-only** (GNU General Public License v3.0).
You are free to use, modify, and include **AdvancedTags** in your commercial server setups or plugin packs, provided that you keep the source code open under the same license and do not resell the plugin as a standalone product.

[![Discord](https://cdn.modrinth.com/data/cached_images/4de86371cc7bcf3818924b198f31baacc304700f.png)](https://discord.com/users/868430294993219604)
