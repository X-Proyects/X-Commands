# X-Commands v3.0 - Changelogs

## SpigotMC (BBCode)

```bbcode
[CENTER][B][SIZE=6][COLOR=#00BFFF]X-Commands v3.0 - CHANGELOG[/COLOR][/SIZE][/B][/CENTER]

[SIZE=4][B][COLOR=#2ecc71]✨ New Features[/COLOR][/B][/SIZE]
[LIST]
[*]✨ [B]GUI Command Sorting[/B] — Added a sort button in the bottom-left corner of [ICODE]/xc -gui[/ICODE] (commands now default to alphabetical order instead of random). Left-click or right-click cycles through 5 modes: [ICODE]Name (A-Z)[/ICODE], [ICODE]Material Type[/ICODE], [ICODE]Actions Count[/ICODE], [ICODE]Newest First[/ICODE], and [ICODE]Status (Registered)[/ICODE].
[*]✨ [B]Full GUI Pagination[/B] — Added page navigation to the main command list, actions menu, and action reorder menu (safely preserving actions across pages when reordering or deleting).
[*]✨ [B]Configurable Effect Duration Unit[/B] — Added [ICODE]effect-duration-unit[/ICODE] in [ICODE]config.yml[/ICODE] ([ICODE]ticks[/ICODE] by default, or [ICODE]seconds[/ICODE]), dynamically reflected in [ICODE][EFFECT][/ICODE] execution and the Effect GUI menu.
[*]✨ [B]Flexible Particle Syntax[/B] — [ICODE][PARTICLE][/ICODE] and the Particle GUI now automatically support both semicolon ([ICODE]type;count;x;y;z[/ICODE]) and space-separated ([ICODE]type x y z count[/ICODE]) formats.
[*]✨ [B]Velocity Channel & Proxy Actions[/B] — Registered the outgoing [ICODE]velocity:main[/ICODE] plugin channel on startup with automatic fallback to [ICODE]BungeeCord[/ICODE], and unified [ICODE][SEND_TO][/ICODE] / [ICODE][GAMEMODE][/ICODE] in the action selector.
[*]✨ [B]Expanded Command Editor & Permissions[/B] — Added [ICODE]World[/ICODE] restriction and [ICODE]Display Name[/ICODE] buttons to the Command Edit GUI, registered missing permissions ([ICODE]xcommands.admin.list[/ICODE], [ICODE]info[/ICODE], [ICODE]locate[/ICODE], [ICODE]xcommands.bypass.cooldown[/ICODE]) in [ICODE]plugin.yml[/ICODE], and synced all 6 language files and action guides.
[/LIST]

[SIZE=4][B][COLOR=#e74c3c]⚙️ Bug Fixes[/COLOR][/B][/SIZE]
[LIST]
[*]⚙️ [B]Unified Cooldowns[/B] — Consolidated [ICODE]CustomCommandExecutor[/ICODE] cooldowns into [ICODE]CooldownManager[/ICODE] so PlaceholderAPI placeholders, player quit cleanup, and reloads stay in sync.
[*]⚙️ [B]Action Parsing & Execution[/B] — Fixed [ICODE][FEED][/ICODE] crashing on decimal values saved by the numeric menu, treated [ICODE]<= 0[/ICODE] cleanly in [ICODE][HEAL][/ICODE] / [ICODE][FEED][/ICODE], added placeholder parsing for custom item names in [ICODE][GIVE][/ICODE], and added trimmed coordinates plus null-world validation in [ICODE][TELEPORT][/ICODE].
[*]⚙️ [B]Command Lifecycle & /help Cleanup[/B] — Fixed [ICODE]/xc edit <cmd> name[/ICODE] not saving to disk, preserved custom display names on rename, respected registration state, normalized saved filenames to lowercase with legacy compatibility, and hid deleted/unregistered commands from [ICODE]/help[/ICODE].
[*]⚙️ [B]GUI Click & Input Handling[/B] — Blocked bottom-inventory clicks from triggering GUI slots, fixed custom commands with [ICODE]BOOK[/ICODE]/[ICODE]ARROW[/ICODE]/[ICODE]HOPPER[/ICODE]/[ICODE]NETHER_STAR[/ICODE] icons conflicting with menu buttons, fixed [ICODE][CLOSE_INVENTORY][/ICODE], [ICODE][GIVE][/ICODE] material input, and [ICODE]SoundMenu[/ICODE] confirmation, preserved [ICODE]![/ICODE] negation, teleport rotation, and particle offsets, and added material/world/name chat validations.
[/LIST]
```

---

## Modrinth (Markdown)

```markdown
## 🚀 X-Commands v3.0 - Changelog

### ✨ New Features
- **GUI Command Sorting**: Added a sort button in the bottom-left corner of `/xc -gui` (commands now default to alphabetical order instead of random). Click to cycle through 5 sort modes: `Name (A-Z)`, `Material Type`, `Actions Count`, `Newest First`, and `Status (Registered)`.
- **Full GUI Pagination**: Added pagination to the main command menu, actions menu, and action reorder menu without losing actions on other pages when reordering or deleting.
- **Configurable `[EFFECT]` Unit**: Added `effect-duration-unit` to `config.yml` (`ticks` by default, or `seconds`), automatically adapting both `EffectAction` and the Effect GUI menu labels.
- **Dual `[PARTICLE]` Syntax**: `ParticleAction` and `ParticleMenu` now automatically support both semicolon (`type;count;x;y;z`) and space-separated (`type x y z count`) formats.
- **Velocity Channel & Action Selector**: Registered `velocity:main` on startup with automatic fallback to `BungeeCord` in `VelocityAction`, and added `[GAMEMODE]` and canonical `[SEND_TO]` to the action type selector.
- **Command Editor, Permissions & Localization**: Added `World` and `Display Name` options to the Command Edit GUI, defined missing `plugin.yml` permission nodes (`xcommands.admin.list`, `info`, `locate`, `xcommands.bypass.cooldown`), and updated all 6 language files and EN/ES guides.

### 🐛 Bug Fixes
- Unified custom command cooldowns in `CooldownManager` so PlaceholderAPI placeholders, reloads, and player quit cleanup stay synchronized.
- Fixed `[FEED]` failing on decimal numbers from `NumericActionMenu`, improved `[HEAL]`/`[FEED]` full-restore behavior, added placeholder support to `[GIVE]` item names, and trimmed/validated worlds in `[TELEPORT]`.
- Fixed command renaming not saving to disk via `/xc edit`, preserved custom display names on rename, respected registration state, normalized command filenames, and deactivated `/help` entries for deleted or unregistered commands.
- Prevented bottom-inventory clicks from triggering GUI actions, fixed command icons (`BOOK`, `ARROW`, `HOPPER`, `NETHER_STAR`) colliding with bottom-bar controls, and fixed `[CLOSE_INVENTORY]`, `[GIVE]` material chat input, `SoundMenu` confirm button, `!` negation preservation, teleport `yaw;pitch`, particle offsets, and chat input validation.
```
