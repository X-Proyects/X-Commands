# X-Commands - Changelogs

## SpigotMC (BBCode)

```bbcode
[CENTER][B][SIZE=6][COLOR=#00BFFF]X-Commands v3.1 - CHANGELOG[/COLOR][/SIZE][/B][/CENTER]

[SIZE=4][B][COLOR=#2ecc71]✨ New Features[/COLOR][/B][/SIZE]
[LIST]
[*]✨ [B]Cross-Version Support (1.16.5 – 26.3+)[/B] — Full compatibility across Spigot, Paper, and Folia on Java 8 through Java 25+.
[*]✨ [B]Tab-Complete Proxy Aliases[/B] — Commands forwarding to another command (e.g. [ICODE]/co[/ICODE] via [ICODE][CONSOLE] spt {args}[/ICODE]) now mirror the target command's tab-completions. Auto-detected from the forwarding action, overridable with the [ICODE]tabcomplete:[/ICODE] key ([ICODE]none[/ICODE] to opt out), and editable via [ICODE]/xc edit &lt;cmd&gt; tabcomplete[/ICODE].
[*]✨ [B]X-API v1.7 & Instant Hot-Loading[/B] — Migrated core utilities to X-API v1.7 with automatic download/extraction and instant in-memory loading without requiring a restart.
[*]✨ [B]Visual Material, Effect & World Pickers[/B] — Added paginated menus with search and manual chat input fallback for materials, potion effects, and worlds.
[*]✨ [B]Live-Preview Sound & Particle Pickers[/B] — Added paginated selectors with [ICODE]Left Click[/ICODE] to preview live in-game and [ICODE]Right Click[/ICODE] to select.
[*]✨ [B]Settings & Language Menus ([ICODE]/xc settings[/ICODE])[/B] — Added an in-game settings menu to switch language, effect duration unit ([ICODE]ticks[/ICODE]/[ICODE]seconds[/ICODE]), tab filters, update alerts, debug mode, and live reload.
[*]✨ [B]Online Player Skull Picker[/B] — Added a player head selector for [ICODE][GAMEMODE][/ICODE] with search, a one-click [ICODE]Self[/ICODE] option, and placeholder input support.
[*]✨ [B]Expanded Numeric Editor & Live Previews[/B] — Added click-based numeric editing for cooldown, interval, effect duration/amplifier, and particle count/offsets, plus live [ICODE]Preview Title[/ICODE] and [ICODE]Preview Particle[/ICODE] buttons.
[*]✨ [B]GUI Search, Clone & Quick Test[/B] — Added command search in the main menu (showing each command's YAML file in lore), plus [ICODE]Test Command[/ICODE] and [ICODE]Duplicate Command[/ICODE] buttons in the editor.
[*]✨ [B]Block Indentation & Quick [ICODE]![/ICODE] Negation[/B] — Added nested indentation for [ICODE][ ][/ICODE] conditional blocks and [ICODE]Right Click[/ICODE] negation toggling in the action editor.
[/LIST]

[SIZE=4][B][COLOR=#e74c3c]⚙️ Bug Fixes[/COLOR][/B][/SIZE]
[LIST]
[*]⚙️ [B]Comment-Preserving Config Updates[/B] — Updating [ICODE]config.yml[/ICODE] ([ICODE]code: 16[/ICODE]) or toggling settings no longer erases YAML comments.
[*]⚙️ [B]Cleaner Menus, Sounds & Chat Input[/B] — Unified chat inputs with Folia-safe timeouts, added click sounds to all Back and page buttons, changed sub-menu buttons from [ICODE]Confirm and Save[/ICODE] to [ICODE]Confirm[/ICODE], and fixed page navigation resets.
[*]⚙️ [B]1.20.5 – 26.3+ Compatibility Fixes[/B] — Fixed Paper [ICODE]VerifyError[/ICODE] in sound loading, [ICODE]/xc reload[/ICODE] command unregister errors, [ICODE]/stop[/ICODE] shutdown errors when X-API disables first, and Linux YAML filename casing.
[*]⚙️ [B]Lore Colors & Language Polish[/B] — Fixed multi-line lores turning purple, removed dark purple accents, added descriptions to all Command Editor and Settings options, and unified formatting across all 6 languages.
[*]⚙️ [B]Clean Shutdown & Reload Sync[/B] — Properly unregistered listeners and timers on shutdown and synced tab-completion filters immediately on [ICODE]/xc reload[/ICODE].
[/LIST]
```

---

## Modrinth (Markdown)

```markdown
## 🚀 X-Commands v3.1 - Changelog

### ✨ New Features
- **Cross-Version Support (1.16.5 – 26.3+)**: Full compatibility across Spigot, Paper, and Folia on Java 8 through Java 25+.
- **Tab-Complete Proxy Aliases**: Commands forwarding to another command (e.g. `/co` via `[CONSOLE] spt {args}`) now mirror the target command's tab-completions. Auto-detected from the forwarding action, overridable with the `tabcomplete:` key (`none` to opt out), and editable via `/xc edit <cmd> tabcomplete`.
- **X-API v1.7 & Instant Hot-Loading**: Migrated core utilities to X-API v1.7 with automatic download/extraction and instant in-memory loading without requiring a restart.
- **Visual Material, Effect & World Pickers**: Added paginated menus with search and manual chat input fallback for materials, potion effects, and worlds.
- **Live-Preview Sound & Particle Pickers**: Added paginated selectors with **Left Click** to preview live in-game and **Right Click** to select.
- **Settings & Language Menus (`/xc settings`)**: Added an in-game settings menu to switch language, effect duration unit (`ticks`/`seconds`), tab filters, update alerts, debug mode, and live reload.
- **Online Player Skull Picker**: Added a player head selector for `[GAMEMODE]` with search, a one-click `Self` option, and placeholder input support.
- **Expanded Numeric Editor & Live Previews**: Added click-based numeric editing for cooldown, interval, effect duration/amplifier, and particle count/offsets, plus live `Preview Title` and `Preview Particle` buttons.
- **GUI Search, Clone & Quick Test**: Added command search in the main menu (showing each command's YAML file in lore), plus `Test Command` and `Duplicate Command` buttons in the editor.
- **Block Indentation & Quick `!` Negation**: Added nested indentation for `[ ]` conditional blocks and **Right Click** negation toggling in the action editor.

### ⚙️ Bug Fixes
- **Comment-Preserving Config Updates**: Updating `config.yml` (`code: 16`) or toggling settings no longer erases YAML comments.
- **Cleaner Menus, Sounds & Chat Input**: Unified chat inputs with Folia-safe timeouts, added click sounds to all Back and page buttons, changed sub-menu buttons from `Confirm and Save` to `Confirm`, and fixed page navigation resets.
- **1.20.5 – 26.3+ Compatibility Fixes**: Fixed Paper `VerifyError` in sound loading, `/xc reload` command unregister errors, `/stop` shutdown errors when X-API disables first, and Linux YAML filename casing.
- **Lore Colors & Language Polish**: Fixed multi-line lores turning purple, removed dark purple accents, added descriptions to all Command Editor and Settings options, and unified formatting across all 6 languages.
- **Clean Shutdown & Reload Sync**: Properly unregistered listeners and timers on shutdown and synced tab-completion filters immediately on `/xc reload`.
```
