# X-Commands - Changelogs

## SpigotMC (BBCode)

```bbcode
[CENTER][B][SIZE=6][COLOR=#00BFFF]X-Commands v3.1 - CHANGELOG[/COLOR][/SIZE][/B][/CENTER]

[SIZE=4][B][COLOR=#2ecc71]✨ Compatibility & X-API v1.5 Integration[/COLOR][/B][/SIZE]
[LIST]
[*]✨ [B]Full Cross-Version Compatibility (1.16.5 – 26.3+)[/B] — Lowered bytecode target to Java 8 and [ICODE]api-version[/ICODE] to [ICODE]1.16[/ICODE] so X-Commands runs cleanly on Java 8 through Java 25+ across Spigot, Paper, and Folia 1.16.5–26.3+.
[*]🔌 [B]Full Migration to X-API v1.5[/B] — Updated [ICODE]X-API[/ICODE] dependency to [ICODE]1.5[/ICODE] and refactored core utilities to delegate directly to X-API: [ICODE]UpdateChecker[/ICODE] (via [ICODE]XAPI.createUpdateChecker[/ICODE] with localized placeholder mapping), [ICODE]ColorUtils[/ICODE] → [ICODE]TextUtil[/ICODE], [ICODE]SoundUtils[/ICODE] → [ICODE]SoundUtil[/ICODE] (including world/location playback), [ICODE]ParticleAction[/ICODE] → [ICODE]ParticleUtil[/ICODE] (world-wide spawning + reflective default particle data), [ICODE]DebugLogger[/ICODE] → [ICODE]DebugLogger.Context[/ICODE] (isolated per-plugin debug context with cleanup on disable), and [ICODE]CompatibilityUtils[/ICODE] → [ICODE]InventoryUtil[/ICODE], [ICODE]PlayerUtil[/ICODE], [ICODE]TextUtil[/ICODE], and [ICODE]SchedulerUtil[/ICODE].
[*]⚙️ [B]ConfigManager & Comment-Preserving Persistence[/B] — Migrated [ICODE]ConfigManager[/ICODE] to delegate config loading, corruption recovery/backups, and [ICODE]code[/ICODE] migration to X-API's [ICODE]ConfigManager(plugin, "code")[/ICODE]; updated [ICODE]/xc locate[/ICODE] and console [ICODE]/xc debug[/ICODE] toggles to use [ICODE]setValuePreservingComments[/ICODE] instead of wiping [ICODE]config.yml[/ICODE] comments.
[*]🌐 [B]Unified LanguageManager Delegation[/B] — Refactored [ICODE]LanguageManager[/ICODE] to delegate to X-API's [ICODE]LanguageManager[/ICODE] with [ICODE]ConcurrentHashMap[/ICODE] lookup caches, single-pass [ICODE]{0}[/ICODE]/[ICODE]{1}[/ICODE] regex formatting (no apostrophe breakage), JAR [ICODE]en[/ICODE] fallbacks, Linux case-insensitive resolution, and [ICODE]forceKeep[/ICODE]/[ICODE]forceNew[/ICODE] synchronization while keeping legacy [ICODE]languages/[/ICODE] folder migration.
[*]🛠️ [B]CommandMap, FileUtil & Cross-Version Material Helpers[/B] — Migrated [ICODE]CommandManager[/ICODE] to [ICODE]CommandUtil.getCommandMap()[/ICODE], [ICODE]CommandUtil.unregisterCommand(...)[/ICODE], and [ICODE]FileUtil[/ICODE] ([ICODE]sanitizeYamlFileName[/ICODE], [ICODE]resolveCaseInsensitiveFile[/ICODE], [ICODE]deleteOtherCaseVariants[/ICODE]); replaced direct [ICODE]Material.matchMaterial[/ICODE] / [ICODE]Material.valueOf[/ICODE] calls with [ICODE]InventoryUtil.matchMaterial[/ICODE] across [ICODE]CommandManager[/ICODE], [ICODE]EditCommand[/ICODE], [ICODE]GiveAction[/ICODE], [ICODE]MainMenu[/ICODE], [ICODE]CommandEditMenu[/ICODE], and [ICODE]InventoryListener[/ICODE].
[*]🎨 [B]ItemBuilder & InventoryView Simplification[/B] — Migrated GUI item construction in [ICODE]BaseMenu[/ICODE], [ICODE]MainMenu[/ICODE], [ICODE]ActionsMenu[/ICODE], [ICODE]ActionTypeSelectionMenu[/ICODE], and [ICODE]GiveAction[/ICODE] to X-API's fluent [ICODE]ItemBuilder[/ICODE] and [ICODE]InventoryUtil.isAir[/ICODE], and removed redundant [ICODE]InventoryView[/ICODE] reflection in [ICODE]CompatibilityUtils[/ICODE] and [ICODE]InventoryListener[/ICODE].
[*]🛡️ [B]Unified Namespaced Command Filtering[/B] — Replaced the standalone [ICODE]CommandHideListener[/ICODE] with X-API's [ICODE]CommandFilterListener[/ICODE], keeping [ICODE]x-commands:*[/ICODE] and [ICODE]xcommands:*[/ICODE] always hidden from tab completion while dynamically syncing [ICODE]hide-namespaced-commands.hide-minecraft[/ICODE] / [ICODE]hide-plugins[/ICODE] on [ICODE]/xc reload[/ICODE] and unregistering cleanly on disable.
[*]⚡ [B]Dynamic Hot-Loading for X-API[/B] — Enhanced [ICODE]XAPIBootstrapper[/ICODE] with dynamic runtime plugin loading ([ICODE]loadPlugin[/ICODE], [ICODE]enablePlugin[/ICODE], and Paper classloader group linking), allowing X-API to be loaded and enabled immediately into memory upon automatic download or bundled fallback extraction without requiring a server restart.
[*]⚙️ [B]1.20.5 – 26.3+ Reflective API Bridges[/B] — Prevented [ICODE]IncompatibleClassChangeError[/ICODE] across 1.21+ [ICODE]InventoryView[/ICODE] and [ICODE]Sound[/ICODE] API changes, switched [ICODE]Sound[/ICODE] / [ICODE]Particle[/ICODE] lookups to [ICODE]Registry[/ICODE] + cross-version aliases, added bidirectional 1.16.5 ↔ 1.20.5+ [ICODE]PotionEffectType[/ICODE] aliases, fixed [ICODE]HealAction[/ICODE] attribute keys ([ICODE]max_health[/ICODE] / [ICODE]generic.max_health[/ICODE]), and unified [ICODE]Player.kick[/ICODE].
[*]⚙️ [B]Offline Spigot 1.16.5+ & Folia Scheduler Safety[/B] — Moved [ICODE]DependencyManager[/ICODE] initialization earlier on startup with [ICODE]XAPI.init[/ICODE] fallback, guarded [ICODE]ColorUtils[/ICODE] with Adventure/legacy/hex fallbacks when offline on Spigot (Java 8-safe [ICODE]StringBuffer[/ICODE] regex replacement), and routed global, delayed, timer, and player tasks through Folia's [ICODE]GlobalRegionScheduler[/ICODE] and [ICODE]EntityScheduler[/ICODE].
[/LIST]

[SIZE=4][B][COLOR=#e74c3c]🐛 Bug Fixes[/COLOR][/B][/SIZE]
[LIST]
[*]🐛 [B]Comment-Preserving Config Migration & Toggles[/B] — Migrated [ICODE]ConfigManager[/ICODE] to X-API's comment-preserving configuration engine so bumping [ICODE]code[/ICODE] and toggling settings via [ICODE]/xc locate[/ICODE] or [ICODE]/xc debug[/ICODE] never wipes comments inside [ICODE]config.yml[/ICODE].
[*]🐛 [B]Clean Lifecycle & Reload Synchronization[/B] — Ensured [ICODE]CommandFilterListener[/ICODE], [ICODE]Metrics[/ICODE], and [ICODE]DebugLogger[/ICODE] contexts unregister cleanly on disable and resync immediately when reloading configuration.
[/LIST]

[CENTER][B][SIZE=6][COLOR=#00BFFF]X-Commands v3.0 - CHANGELOG[/COLOR][/SIZE][/B][/CENTER]

[SIZE=4][B][COLOR=#2ecc71]✨ New Features[/COLOR][/B][/SIZE]
[LIST]
[*]✨ [B]GUI Command Sorting & Rich Metadata[/B] — Added a sort button ([ICODE]●[/ICODE]/[ICODE]○[/ICODE] indicators) in the bottom-left corner of [ICODE]/xc -gui[/ICODE] cycling through 5 modes ([ICODE]Name[/ICODE], [ICODE]Material Type[/ICODE], [ICODE]Actions Count[/ICODE], [ICODE]Newest First[/ICODE], [ICODE]Status[/ICODE]), plus live registration status, action count, permission, and cooldown info directly in command item lore.
[*]✨ [B]Full GUI Pagination[/B] — Added page navigation to the main command list, actions menu, and action reorder menu (safely preserving actions across pages when reordering or deleting).
[*]✨ [B]Gamemode Action GUI & Expanded Command Editor[/B] — Added a dedicated [ICODE]GamemodeMenu[/ICODE] for [ICODE][GAMEMODE][/ICODE] actions (mode selector + target player support), and expanded [ICODE]CommandEditMenu[/ICODE] to 54 slots with dedicated [ICODE]World[/ICODE] (slot 28) and [ICODE]Display Name[/ICODE] (slot 29) buttons.
[*]✨ [B]Configurable Effect Duration Unit[/B] — Added [ICODE]effect-duration-unit[/ICODE] in [ICODE]config.yml[/ICODE] ([ICODE]ticks[/ICODE] by default, or [ICODE]seconds[/ICODE]), dynamically reflected in [ICODE][EFFECT][/ICODE] execution and the Effect GUI menu.
[*]✨ [B]Enhanced Sound & Particle Editing[/B] — Added decimal step increments (e.g. [ICODE]0.1[/ICODE], [ICODE]0.05[/ICODE]), [ICODE]0.0–10.0[/ICODE] volume scaling, and live sound preview in [ICODE]SoundMenu[/ICODE]; added dual syntax support (semicolons and spaces), legacy-to-modern particle name resolution, default data handling, and offset visibility for [ICODE][PARTICLE][/ICODE].
[*]✨ [B]Teleport Rotation & Proxy Integration[/B] — Added [ICODE]yaw[/ICODE] and [ICODE]pitch[/ICODE] display/editing in [ICODE]TeleportMenu[/ICODE], registered the outgoing [ICODE]velocity:main[/ICODE] channel with fallback to [ICODE]BungeeCord[/ICODE], defined missing [ICODE]plugin.yml[/ICODE] permissions, and synced all 6 language files and EN/ES guides.
[*]✨ [B]Localized Chat Input Prompts & Clearable Fields[/B] — Optional chat inputs and [ICODE]/xc edit[/ICODE] now accept both [ICODE]none[/ICODE] and the configured [ICODE]gui-none[/ICODE] text to clear values, while all chat prompts dynamically display the configured [ICODE]gui-none[/ICODE] and [ICODE]chat-input-cancel[/ICODE] keywords (with [ICODE]gui-none[/ICODE] shown for empty fields in [ICODE]CommandEditMenu[/ICODE], [ICODE]TitleMenu[/ICODE], and [ICODE]GiveMenu[/ICODE]).
[*]✨ [B]Bundled X-API Fallback[/B] — Packaged [ICODE]X-API.jar[/ICODE] inside the plugin JAR so [ICODE]XAPIBootstrapper[/ICODE] can extract it automatically to [ICODE]plugins/X-API.jar[/ICODE] if remote auto-download fails.
[/LIST]

[SIZE=4][B][COLOR=#e74c3c]⚙️ Bug Fixes[/COLOR][/B][/SIZE]
[LIST]
[*]⚙️ [B]Unified Prefix & Cooldowns[/B] — Applied the configurable [ICODE]prefix[/ICODE] from [ICODE]config.yml[/ICODE] across plugin, permission, cooldown, world, GUI, and update chat messages, and consolidated [ICODE]CustomCommandExecutor[/ICODE] cooldowns into [ICODE]CooldownManager[/ICODE] for PlaceholderAPI and reload consistency.
[*]⚙️ [B]Command YAML Creation & Editing[/B] — Fixed a regex replacement bug that wrote literal [ICODE]$1display-name:[/ICODE] into newly created command YAML files, enforced [ICODE]Material[/ICODE] and [ICODE]World[/ICODE] validation in both [ICODE]/xc edit[/ICODE] and the GUI, fixed [ICODE]/xc edit <cmd> name[/ICODE] disk persistence, normalized filenames, and hid deleted/unregistered commands from [ICODE]/help[/ICODE].
[*]⚙️ [B]Reorder & Pagination Safety[/B] — Fixed identical items stacking ([ICODE]COLLECT_TO_CURSOR[/ICODE]) and losing actions across pages when dragging/deleting in [ICODE]ActionReorderMenu[/ICODE].
[*]⚙️ [B]Action Execution & GUI Fixes[/B] — Fixed [ICODE][PARTICLE][/ICODE] failing to spawn (legacy particle names, particle data types, torso-height visibility, and decimal-formatted counts like [ICODE]5001.0[/ICODE]), fixed [ICODE][FEED][/ICODE]/[ICODE][EFFECT][/ICODE]/[ICODE][GIVE][/ICODE]/[ICODE][TITLE][/ICODE] decimal parsing and full-restore behavior, fixed bottom-inventory clicks and command icon collisions, fixed [ICODE]chat-input-gamemode-player[/ICODE] [ICODE]MessageFormat[/ICODE] placeholder conflict, and fixed [ICODE][CLOSE_INVENTORY][/ICODE], [ICODE]SoundMenu[/ICODE], [ICODE]ParticleMenu[/ICODE], [ICODE]TeleportMenu[/ICODE], and [ICODE]![/ICODE] condition preservation.
[/LIST]
```

---

## Modrinth (Markdown)

```markdown
## 🚀 X-Commands v3.1 - Changelog

### ✨ Compatibility & X-API v1.5 Integration
- **Full Cross-Version Compatibility (1.16.5 – 26.3+)**: Compiled targeting Java 8 bytecode with `api-version: 1.16`, supporting Java 8 through Java 25+ across Spigot, Paper, and Folia 1.16.5–26.3+.
- **Full Migration to X-API v1.5**: Updated `X-API` dependency to `1.5` and migrated internal subsystems to delegate directly to X-API:
  - `UpdateChecker` → `XAPI.createUpdateChecker(...)` with localized `{0}`/`{1}` placeholder adapter (removed duplicate local `UpdateChecker`).
  - `ColorUtils` → `TextUtil` (MiniMessage, hex, legacy, and PAPI translation/formatting).
  - `SoundUtils` → `SoundUtil` (player and location/world sound playback + cross-version resolution).
  - `ParticleAction` → `ParticleUtil` (world-wide particle spawning + reflective default particle data).
  - `DebugLogger` → isolated per-plugin `DebugLogger.Context` via `XAPI.createDebugLogger(...)`.
  - `CompatibilityUtils` → `InventoryUtil`, `PlayerUtil`, `TextUtil`, and `SchedulerUtil` (inventories, `ItemMeta`, titles, action bars, kicks, broadcasts, and Folia tasks).
- **ConfigManager & Comment-Preserving Persistence**: Migrated `ConfigManager` to delegate loading, corruption backup/recovery, and `code` migration to X-API's `ConfigManager(plugin, "code")`; updated `/xc locate` and console `/xc debug` toggles to use `setValuePreservingComments` so YAML comments in `config.yml` are preserved.
- **Unified LanguageManager Delegation**: Migrated `LanguageManager` to X-API's `LanguageManager` facade with `ConcurrentHashMap` caching, single-pass `{0}`/`{1}` regex formatting, JAR `en` fallbacks, Linux case-insensitive resolution, and `forceKeep`/`forceNew` support while preserving legacy `languages/` folder migration.
- **CommandMap, FileUtil & Cross-Version Material Helpers**: Updated `CommandManager` to use `CommandUtil.getCommandMap()`, `CommandUtil.unregisterCommand(...)`, and `FileUtil` (`sanitizeYamlFileName`, `resolveCaseInsensitiveFile`, `deleteOtherCaseVariants`); switched material resolution to `InventoryUtil.matchMaterial` across `CommandManager`, `EditCommand`, `GiveAction`, `MainMenu`, `CommandEditMenu`, and `InventoryListener`.
- **ItemBuilder & InventoryView Simplification**: Refactored item creation in `BaseMenu`, `MainMenu`, `ActionsMenu`, `ActionTypeSelectionMenu`, and `GiveAction` to use X-API's `ItemBuilder` and `InventoryUtil.isAir`, and removed duplicate `InventoryView` reflection from `CompatibilityUtils` and `InventoryListener`.
- **Unified Namespaced Command Filtering**: Replaced `CommandHideListener` with X-API's `CommandFilterListener`, keeping `x-commands:*` / `xcommands:*` always hidden while syncing `hide-minecraft` and `hide-plugins` on `/xc reload` and unregistering cleanly on shutdown.
- **Dynamic Hot-Loading for X-API**: Enhanced `XAPIBootstrapper` with dynamic runtime plugin loading (`loadPlugin`, `enablePlugin`, and Paper classloader group linking), allowing X-API to be loaded and enabled immediately into memory upon automatic download or bundled fallback extraction without requiring a server restart.
- **1.20.5 – 26.3+ Reflective API Bridges**: Prevented `IncompatibleClassChangeError` on `InventoryView` and `Sound`, added bidirectional 1.16.5 ↔ 1.20.5+ `PotionEffectType` aliases, fixed `HealAction` attribute keys (`max_health` / `generic.max_health`), and unified `Player.kick`.
- **Offline Spigot 1.16.5+ & Folia Scheduler Safety**: Initialized `DependencyManager` before config/language loading (ensuring `XAPI.init` and safe `Throwable` handling), added Java 8-safe `StringBuffer` regex handling and Adventure offline fallbacks, and routed global/delayed/timer/entity tasks through Folia's `GlobalRegionScheduler` and `EntityScheduler`.

### 🐛 Bug Fixes
- **Comment-Preserving Config Migration & Toggles**: Migrated `ConfigManager` to X-API's comment-preserving configuration engine so updating `code` or toggling `/xc locate` and `/xc debug` never removes comments from `config.yml`.
- **Clean Shutdown & Reload Sync**: Unregistered `CommandFilterListener`, `Metrics`, and `DebugLogger` context on `onDisable()`, and synced command filter flags immediately on `/xc reload`.

---

## 🚀 X-Commands v3.0 - Changelog

### ✨ New Features
- **GUI Command Sorting & Command Metadata**: Added a sort button (`●`/`○` indicators) in the bottom-left corner of `/xc -gui` cycling through 5 modes (`Name (A-Z)`, `Material Type`, `Actions Count`, `Newest First`, `Status (Registered)`), plus registration status, action count, permission, and cooldown info in each command's tooltip.
- **Full GUI Pagination**: Added pagination to the main command menu, actions menu, and action reorder menu without losing actions on other pages when reordering or deleting.
- **Gamemode GUI & 54-Slot Command Editor**: Added a dedicated `GamemodeMenu` for `[GAMEMODE]` actions (gamemode selection + target player/placeholder), and expanded `CommandEditMenu` to 54 slots with `World` (slot 28) and `Display Name` (slot 29) buttons.
- **Configurable `[EFFECT]` Unit**: Added `effect-duration-unit` to `config.yml` (`ticks` by default, or `seconds`), automatically adapting both `EffectAction` and the Effect GUI menu labels.
- **Enhanced Sound & Particle Controls**: Added decimal increments (`0.1`, `0.05`), extended volume scaling (`0.0`–`10.0`), and live sound preview in `SoundMenu`; added dual `[PARTICLE]` syntax (`type;count;x;y;z` and `type x y z count`), legacy particle name mapping, default particle data, and offset display in `ParticleMenu`.
- **Teleport Yaw/Pitch & Proxy Integration**: Added `yaw` and `pitch` display and input support in `TeleportMenu`, registered `velocity:main` with automatic `BungeeCord` fallback, added missing `plugin.yml` permission nodes, and updated all 6 language files and EN/ES guides.
- **Localized Chat Input Prompts & Clearable Fields**: Optional chat inputs and `/xc edit` now accept both `none` and the localized `gui-none` value to clear fields, and every chat prompt dynamically displays the configured `gui-none` and `chat-input-cancel` words (with `gui-none` rendered for empty values in `CommandEditMenu`, `TitleMenu`, and `GiveMenu`).
- **Bundled X-API Fallback**: Packaged `X-API.jar` inside the plugin JAR so `XAPIBootstrapper` automatically extracts it to `plugins/X-API.jar` if online downloads fail.

### 🐛 Bug Fixes
- Unified the `prefix` from `config.yml` across commands, errors, cooldowns, GUI prompts, and update notifications, and consolidated cooldown tracking into `CooldownManager`.
- Fixed a regex escaping bug writing literal `$1display-name:` into newly created command `.yml` files, added strict `Material` and `World` validation to `/xc edit` and GUI chat inputs, fixed command renaming persistence, normalized filenames, and deactivated `/help` entries for deleted or unregistered commands.
- Fixed an `ActionReorderMenu` bug where identical items could stack (`COLLECT_TO_CURSOR`) or disappear across pages when deleting or changing pages while holding an item.
- Fixed `[PARTICLE]` spawning issues (legacy enum mapping, required `DustOptions`/`BlockData`/color data, visibility offset, and `.0` numeric count parsing), fixed decimal/zero parsing in `[FEED]`, `[HEAL]`, `[EFFECT]`, `[GIVE]`, and `[TITLE]`, prevented bottom-inventory/icon GUI collisions, fixed `chat-input-gamemode-player` `MessageFormat` placeholder conflict, and fixed `[CLOSE_INVENTORY]`, `SoundMenu`/`ParticleMenu`/`TeleportMenu` confirms, and `!` condition negation.
```
