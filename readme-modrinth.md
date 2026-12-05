<div align="center">
  
[![SpigotMC](https://img.shields.io/badge/Available%20on-SpigotMC-orange?style=for-the-badge&logo=spigotmc&logoColor=white)](https://www.spigotmc.org/resources/132155/)  [![Wiki](https://img.shields.io/badge/Wiki-Documentation-blue?style=for-the-badge&logo=readme&logoColor=white)](https://wiki-x-proyects.vercel.app/)  [![Discord](https://img.shields.io/badge/Discord-Community-7289da?style=for-the-badge&logo=discord&logoColor=white)](https://discord.xproyects.qzz.io/)

<br>
</div>

**DEPENDENCY:** Requires [X-API](https://www.spigotmc.org/resources/x-api-shared-core-library-1-8-8-26-3.140963/) (automatically downloaded on startup from Modrinth/SpigotMC if not already installed).

**Manage your custom commands easily and visually.**

X-Commands v3.0 is a lightweight yet powerful plugin that lets you create, organize, edit, and run custom commands directly from an intuitive paginated GUI or via CLI commands.

## ✨ Features
- **🚀 Folia, Paper & Spigot Ready:** Built for modern high-performance servers (1.18.2 - 26.1+).
- **🗂️ GUI Sorting & Pagination:** Sort commands in `/xc -gui` by Name (A-Z), Material Type, Actions Count, Newest First, or Registration Status, with multi-page navigation across command, action, and reorder menus.
- **🎨 Modern Color Support:** Native support for **MiniMessage**, Gradients, Hex RGB (`&#RRGGBB`), HTML tags, and Legacy (`&`).
- **🖥 Visual & CLI Management:** Create, rename, and edit command attributes, world restrictions, display names, aliases, and actions visually or from the console.
- **📜 Unified Language System:** Centralized in `messages/messages_<lang>.yml` (EN, ES, PT, RU, JA, plus a custom template) with `/xc forcemessages` syncing.
- **🛠 Advanced Action System:** Sequential blocks with `[MESSAGE]`, `[TITLE]`, `[SOUND]`, `[EFFECT]` (configurable `ticks`/`seconds` unit), `[PARTICLE]` (semicolon or space syntax), `[GAMEMODE]`, `[GIVE]`, `[TELEPORT]`, `[DELAY]`, and more.
- **💰 Vault & PlaceholderAPI Integration:** Full economy rewards/checks with Vault and dynamic command/cooldown placeholders via PlaceholderAPI.
- **⏱ Timed Commands & Cooldowns:** Execute actions automatically on intervals (`seconds`) and enforce per-command cooldowns with bypass support.
- **🌐 Proxy Support:** Transfer players across Velocity or BungeeCord networks using `[VELOCITY]` (`velocity:main` + `BungeeCord` fallback), `[BUNGEE]`, and `[SEND_TO]` (`[SENT_TO]` compatible).

## 🛠 Commands
*Aliases: `/x`, `/xcommands`, `/x-commands`*

| Command | Description |
| :--- | :--- |
| `/xc help` | Shows the help menu |
| `/xc -gui` | Opens the visual editor |
| `/xc create <name>` | Creates a new custom command |
| `/xc delete <name>` | Deletes an existing command |
| `/xc list` | Lists all your custom commands |
| `/xc info <name>` | Shows details about a command |
| `/xc edit <cmd> <attr> [val]` | Modifies an attribute via CLI (`name`, `permission`, `description`, `cooldown`, `interval`, `world`, `material`, `displayname`, `register`, `alias`, `action`) |
| `/xc reload` | Reloads configuration, commands, and languages |
| `/xc locate [lang]` | Shows current language or switches active language |
| `/xc forcemessages <new\|keep> <all\|lang>` | Regenerates or syncs missing keys in language files |
| `/xc update` | Checks for updates |
| `/xc version` | Shows plugin, server, platform, and Java info |

## 🔐 Permissions
| Permission | Description |
| :--- | :--- |
| `xcommands.admin` | Full access to all admin features (Default: OP) |
| `xcommands.admin.gui` | Access to the GUI editor |
| `xcommands.admin.create` | Permission to create new commands |
| `xcommands.admin.delete` | Permission to delete commands |
| `xcommands.admin.edit` | Permission to edit existing commands and actions |
| `xcommands.admin.list` | Permission to list custom commands |
| `xcommands.admin.info` | Permission to view command details |
| `xcommands.admin.reload` | Use the reload command |
| `xcommands.admin.locate` | Use the locate command |
| `xcommands.admin.forcemessages` | Use the forcemessages command |
| `xcommands.admin.update` | Use the update command and receive join notifications |
| `xcommands.admin.version` | Use the version command |
| `xcommands.bypass.cooldown` | Bypass custom command cooldowns (Default: OP) |

## ⚡ Actions & Conditions
Actions are executed following a **sequential order** (including nested `[` ... `]` conditional blocks). If a condition is not met, the following action or block is skipped.
- **Key Actions:** Messages, Broadcast, ActionBar, Titles, Sounds, Effects, Particles, Gamemode, Give Item, Teleport, Heal/Feed/Damage, Console/Player Commands, Kick, Close Inventory, Delay, Vault Economy, Proxy Transfers.
- **Smart Conditions:** Permissions (`[IF_PERMISSION]` / `[IF_PERMISSION_NOT]`), Money, OP, Worlds, Chance.