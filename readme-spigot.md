[CENTER]
[URL='https://modrinth.com/plugin/x-commands'][IMG]https://img.shields.io/badge/Available%20on-Modrinth-00AF5C?style=for-the-badge&logo=modrinth&logoColor=white[/IMG][/URL]  [URL='https://xproyects.qzz.io/wiki'][IMG]https://img.shields.io/badge/Wiki-Documentation-blue?style=for-the-badge&logo=readme&logoColor=white[/IMG][/URL]  [URL='https://discord.xproyects.qzz.io/'][IMG]https://img.shields.io/badge/Discord-Community-7289da?style=for-the-badge&logo=discord&logoColor=white[/IMG][/URL]

[SIZE=6][B][COLOR=#FF4500]X[/COLOR][COLOR=#FF6A00]-[/COLOR][COLOR=#FF8F00]C[/COLOR][COLOR=#FFB400]o[/COLOR][COLOR=#FFD700]m[/COLOR][COLOR=#FFB400]m[/COLOR][COLOR=#FF8F00]a[/COLOR][COLOR=#FF6A00]n[/COLOR][COLOR=#FF4500]d[/COLOR][COLOR=#FF2200]s[/COLOR][/B][/SIZE]
[SIZE=4][I]Manage your custom commands easily and visually[/I][/SIZE]
[/CENTER]
[SIZE=5][COLOR=#b30000][B]DEPENDENCY[/B][/COLOR][/SIZE] : Requires [URL='https://www.spigotmc.org/resources/x-api-shared-core-library-1-8-8-26-3.140963/']X-API[/URL] (automatically downloaded on startup from Modrinth/SpigotMC if missing).

[SIZE=4][B][COLOR=#f39c12] Description[/COLOR][/B][/SIZE]
X-Commands is a powerful yet lightweight solution for server owners. Create, edit, organize, and manage custom commands directly from an intuitive [B]GUI menu[/B] or via [B]CLI commands[/B]. [B]Version 3.1[/B] adds full cross-version compatibility from [B]1.16.5 to 26.3+[/B] on top of GUI command sorting and pagination, [ICODE][GAMEMODE][/ICODE] and [ICODE]velocity:main[/ICODE] support, configurable [ICODE][EFFECT][/ICODE] duration units, unified [ICODE]messages/messages_<lang>.yml[/ICODE] localization, and [B]Full Folia & Paper Support[/B].

[SIZE=4][B][COLOR=#3498db] Main Commands[/COLOR][/B][/SIZE]

[B][COLOR=#e67e22]/xc [subcommand][/COLOR][/B] [I](Aliases: /x, /xcommands, /x-commands)[/I]
[LIST]
[*][B][COLOR=#2ecc71]help[/COLOR][/B] - Shows the help menu.
[*][B][COLOR=#2ecc71]-gui[/COLOR][/B] - Opens the visual editor (with sorting & pagination).
[*][B][COLOR=#2ecc71]create <name>[/COLOR][/B] - Create a command via CLI.
[*][B][COLOR=#2ecc71]delete <name>[/COLOR][/B] - Delete a command via CLI.
[*][B][COLOR=#2ecc71]list[/COLOR][/B] - List all custom commands.
[*][B][COLOR=#2ecc71]info <name>[/COLOR][/B] - Show detailed command information.
[*][B][COLOR=#2ecc71]edit <cmd> <attr> [val][/COLOR][/B] - Modify attributes via CLI ([ICODE]name, permission, description, cooldown, interval, world, material, displayname, register, tabcomplete, alias, action[/ICODE]).
[*][B][COLOR=#2ecc71]reload[/COLOR][/B] - Reloads the configuration, commands, and languages.
[*][B][COLOR=#2ecc71]locate [lang][/COLOR][/B] - Shows current language or switches active language.
[*][B][COLOR=#2ecc71]forcemessages <new|keep> <all|lang>[/COLOR][/B] - Reset or update language files with missing keys.
[*][B][COLOR=#2ecc71]update[/COLOR][/B] - Checks for updates.
[*][B][COLOR=#2ecc71]version[/COLOR][/B] - Shows plugin, server, platform (Folia/Bukkit), and Java info.
[/LIST]

[SIZE=4][B][COLOR=#e74c3c] Permissions[/COLOR][/B][/SIZE]
[LIST]
[*][B]xcommands.admin[/B] - Grants access to all admin subcommands (Default: OP).
[*][B]xcommands.admin.gui[/B] - Access to the GUI menu.
[*][B]xcommands.admin.create[/B] - Permission to create commands.
[*][B]xcommands.admin.delete[/B] - Permission to delete commands.
[*][B]xcommands.admin.edit[/B] - Permission to edit commands and actions.
[*][B]xcommands.admin.list[/B] - Permission to list custom commands.
[*][B]xcommands.admin.info[/B] - Permission to view command details.
[*][B]xcommands.admin.locate[/B] - Access to change or inspect language.
[*][B]xcommands.admin.reload[/B] - Access to reload the plugin.
[*][B]xcommands.admin.forcemessages[/B] - Access to regenerate or sync message files.
[*][B]xcommands.admin.update[/B] - Access to check updates and receive join notifications.
[*][B]xcommands.admin.version[/B] - Access to [ICODE]/xc version[/ICODE].
[*][B]xcommands.bypass.cooldown[/B] - Allows bypassing custom command cooldowns (Default: OP).
[/LIST]

[SIZE=4][B][COLOR=#f1c40f]⚡ Features[/COLOR][/B][/SIZE]
[LIST]
[*][B]GUI Sorting & Pagination:[/B] Sort commands in [ICODE]/xc -gui[/ICODE] by Name (A-Z), Material Type, Actions Count, Newest First, or Registration Status, with full multi-page support across menus and action reordering.
[*][B]Modern Colors:[/B] Full support for MiniMessage, Gradients, Hex RGB ([ICODE]&#RRGGBB[/ICODE]), HTML tags, and Legacy ([ICODE]&[/ICODE]).
[*][B]Unified Languages:[/B] Centralized in [ICODE]messages/messages_<lang>.yml[/ICODE] (EN, ES, PT, RU, JA, plus custom template) and localized in-game guides.
[*][B]Folia, Paper & Spigot Ready:[/B] Optimized for region-based threading and full compatibility (1.16.5 - 26.3+).
[*][B]Rich Action & Condition System:[/B] Sequential blocks with [ICODE][GAMEMODE][/ICODE], [ICODE][TITLE][/ICODE], [ICODE][SOUND][/ICODE], [ICODE][EFFECT][/ICODE] (ticks/seconds configurable), [ICODE][PARTICLE][/ICODE] (semicolon or space syntax), [ICODE][DELAY][/ICODE], Vault Economy, PlaceholderAPI, and Proxy routing ([ICODE][VELOCITY][/ICODE], [ICODE][BUNGEE][/ICODE], [ICODE][SEND_TO][/ICODE]).
[*][B]Fluid GUI:[/B] Drag-and-drop action reordering, visual action editors, and mouse position persistence.
[/LIST]

[CENTER]
[SIZE=2]Having issues? Report them in the discussion section or on Discord.[/SIZE]
[/CENTER]